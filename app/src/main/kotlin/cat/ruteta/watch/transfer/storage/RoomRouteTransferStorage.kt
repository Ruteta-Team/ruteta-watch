package cat.ruteta.watch.transfer.storage

import android.util.JsonWriter
import cat.ruteta.watch.data.ActivityEntity
import cat.ruteta.watch.data.ActivityRepository
import cat.ruteta.watch.data.HeartRateSampleEntity
import cat.ruteta.watch.data.TrackPointEntity
import cat.ruteta.watch.transfer.InvalidRouteExportException
import cat.ruteta.watch.transfer.RoutePhoneAcknowledgment
import cat.ruteta.watch.transfer.RoutePhoneExport
import cat.ruteta.watch.transfer.RouteTransferProtocol
import cat.ruteta.watch.transfer.RouteTransferStorage
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Exporta per pàgines sense carregar una ruta sencera a la memòria del rellotge. */
internal class RoomRouteTransferStorage(
    private val repository: ActivityRepository,
    private val exportDirectory: File,
    private val maximumBytes: Long = RouteTransferProtocol.MAX_PAYLOAD_BYTES
) : RouteTransferStorage {
    override suspend fun isPending(activityId: String) = repository.findPendingActivity(activityId) != null

    override suspend fun markAcknowledged(acknowledgment: RoutePhoneAcknowledgment): Boolean {
        if (acknowledgment.schemaVersion != RouteTransferProtocol.SCHEMA_VERSION ||
            !RouteTransferProtocol.isActivityId(acknowledgment.activityId)) return false
        return repository.acknowledge(acknowledgment.activityId).also { acknowledged ->
            if (acknowledged) android.util.Log.i(
                "RutetaTransfer", "Room ACKNOWLEDGED per ${acknowledgment.activityId}; commit confirmat."
            )
        }
    }

    override suspend fun needsCleanup(activityId: String) = repository.needsTransferCleanup(activityId)
    override suspend fun markCleaned(activityId: String) = repository.markTransferCleaned(activityId)

    override suspend fun openPendingExport(activityId: String): RoutePhoneExport? {
        // La propietat es transfereix fora de withContext: si la cancel·lació descarta el resultat
        // en tornar al dispatcher original, el finally encara retira el fitxer.
        var temporary: File? = null
        try {
            val export = withContext(Dispatchers.IO) {
                require(RouteTransferProtocol.isActivityId(activityId))
                check(exportDirectory.isDirectory || exportDirectory.mkdirs())
                // El coordinador serialitza les exportacions. Recupera restes d'un procés anterior.
                exportDirectory.listFiles()?.filter { it.name.endsWith(".json.tmp") }?.forEach {
                    check(it.delete() || !it.exists()) { "No s'ha pogut netejar una exportació antiga." }
                }
                repository.withPendingSnapshot(activityId) { activity ->
                    validateActivity(activity)
                    val file = File.createTempFile("route-", ".json.tmp", exportDirectory)
                    temporary = file
                    JsonWriter(LimitedPayloadOutputStream(file.outputStream(), maximumBytes)
                        .bufferedWriter(Charsets.UTF_8)).use { json ->
                        json.beginObject()
                        json.name("schemaVersion").value(RouteTransferProtocol.SCHEMA_VERSION.toLong())
                        json.name("id").value(activity.id)
                        json.name("source").value(activity.source.name)
                        json.name("activityType").value(activity.activityType)
                        json.name("startedAt").value(checkNotNull(activity.startedAt))
                        json.name("endedAt").value(checkNotNull(activity.endedAt))
                        json.name("activeDurationMillis").value(activity.activeDurationMillis)
                        json.name("activeDistanceMeters").value(activity.activeDistanceMeters)
                        writePoints(json, activityId)
                        writeHeartRates(json, activityId)
                        json.endObject()
                    }
                    currentCoroutineContext().ensureActive()
                    RoutePhoneExport(activityId, RouteTransferProtocol.SCHEMA_VERSION, file)
                }
            }
            temporary = null // La propietat del fitxer passa al consumidor.
            return export
        } finally {
            temporary?.let { check(it.delete() || !it.exists()) }
        }
    }

    private suspend fun writePoints(json: JsonWriter, activityId: String) {
        json.name("trackPoints").beginArray()
        var after = -1
        while (true) {
            currentCoroutineContext().ensureActive()
            val page = repository.readPendingPoints(activityId, after)
            if (page.isEmpty()) break
            for (point in page) {
                validatePoint(point)
                json.beginObject()
                json.name("seq").value(point.seq.toLong())
                json.name("segmentIndex").value(point.segmentIndex.toLong())
                json.name("time").value(point.time)
                json.name("latitude").value(point.latitude)
                json.name("longitude").value(point.longitude)
                json.name("altitude").value(point.altitude)
                json.name("accuracy").value(point.accuracy)
                json.endObject()
            }
            after = page.last().seq
        }
        json.endArray()
    }

    private suspend fun writeHeartRates(json: JsonWriter, activityId: String) {
        json.name("heartRateSamples").beginArray()
        var afterTime = Long.MIN_VALUE
        var afterElapsed = Long.MIN_VALUE
        while (true) {
            currentCoroutineContext().ensureActive()
            val page = repository.readHeartRatePage(activityId, afterTime, afterElapsed)
            if (page.isEmpty()) break
            for (sample: HeartRateSampleEntity in page) {
                valid(sample.bpm.isFinite() && sample.bpm > 0, "Lectura de pols invàlida.")
                json.beginObject()
                json.name("time").value(sample.time)
                json.name("bpm").value(sample.bpm)
                json.endObject()
            }
            afterTime = page.last().time
            afterElapsed = page.last().elapsedRealtimeMillis
        }
        json.endArray()
    }

    private fun validateActivity(activity: ActivityEntity) {
        val start = activity.startedAt
        val end = activity.endedAt
        valid(start != null && end != null && end >= start, "Temps d'activitat invàlids.")
        valid(activity.activityType in setOf("CARRERA", "EXCURSION", "CICLISMO"), "Tipus d'activitat desconegut.")
        valid(activity.activeDurationMillis?.let { it >= 0 } != false, "Durada activa invàlida.")
        valid(activity.activeDistanceMeters?.let { it.isFinite() && it >= 0 } != false, "Distància activa invàlida.")
    }

    private fun validatePoint(point: TrackPointEntity) {
        valid(point.seq >= 0 && point.segmentIndex >= 0, "Seqüència o segment invàlid.")
        valid(point.latitude in -90.0..90.0 && point.longitude in -180.0..180.0, "Coordenades invàlides.")
        valid(point.altitude?.isFinite() != false, "Altitud invàlida.")
        valid(point.accuracy?.let { it.isFinite() && it >= 0 } != false, "Precisió invàlida.")
    }

    private fun valid(condition: Boolean, message: String) {
        if (!condition) throw InvalidRouteExportException(message)
    }
}
