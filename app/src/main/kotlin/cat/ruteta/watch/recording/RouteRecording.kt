package cat.ruteta.watch.recording

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import androidx.health.services.client.data.DataType
import androidx.health.services.client.data.ExerciseState
import androidx.health.services.client.data.ExerciseUpdate
import androidx.health.services.client.data.LocationAccuracy
import androidx.health.services.client.data.LocationData
import androidx.health.services.client.data.SampleDataPoint
import cat.ruteta.watch.data.ActivityEntity
import cat.ruteta.watch.data.ActivityRepository
import cat.ruteta.watch.data.HeartRateSampleEntity
import cat.ruteta.watch.data.RecordingStatus
import cat.ruteta.watch.data.RouteSegment
import cat.ruteta.watch.data.TrackPointEntity
import cat.ruteta.watch.data.TransferStatus
import cat.ruteta.watch.data.toActivityType
import java.util.UUID

/** Aplica les actualitzacions de Health Services en l'ordre que estableix [ExerciseService]. */
internal class RouteRecording(context: Context, private val storage: ActivityRepository) {
    private val contentResolver = context.applicationContext.contentResolver
    private var activity: ActivityEntity? = null
    private var command: PendingCommand? = null
    private var recoveryTime: Long? = null

    /**
     * Crea l'activitat a Room abans d'iniciar Health Services. En desa l'identificador i la referència
     * de rellotge i rebutja l'operació si ja hi ha una activitat oberta.
     */
    suspend fun prepare(sport: Sport): String {
        val now = System.currentTimeMillis()
        val elapsed = SystemClock.elapsedRealtime()
        val record = ActivityEntity(
            id = UUID.randomUUID().toString(),
            activityType = sport.toActivityType(),
            startedAt = null,
            bootCount = bootCount(),
            bootEpochMillis = now - elapsed,
            lastUpdateElapsedMillis = elapsed,
            updatedAt = now
        )
        check(storage.insertIfNoUnfinishedActivity(record)) {
            "Cal recuperar la ruta anterior abans d'iniciar-ne una de nova."
        }
        activity = record
        return record.id
    }

    /**
     * Guarda en memòria l'ordre i el temps des de l'arrencada. L'ordre per si sola no canvia l'estat
     * desat de l'activitat.
     */
    fun onCommandRequested(type: RouteCommand, elapsedMillis: Long) {
        command = PendingCommand(type, elapsedMillis)
    }

    /** Esborra l'ordre pendent si coincideix amb la que ha fallat. */
    fun onCommandFailed(type: RouteCommand) {
        if (command?.type == type) command = null
    }

    /**
     * Recupera el registre local si pertany a la mateixa arrencada del rellotge. Tanca l'interval
     * anterior perquè el següent tram no travessi el buit de recuperació.
     */
    suspend fun recover(sport: Sport): ActivityEntity? {
        val saved = storage.currentRecording()
        val currentBoot = bootCount()
        if (saved != null && currentBoot >= 0 && saved.bootCount == currentBoot) {
            val open = storage.readSegments(saved.id).lastOrNull()?.takeIf { it.endElapsedMillis == null }
            val closed = open?.copy(
                endElapsedMillis = maxOf(open.startElapsedMillis, saved.lastUpdateElapsedMillis + 1)
            )
            if (closed != null) storage.save(saved, changedSegments = listOf(closed))
            activity = saved
        } else {
            markInterrupted("El rellotge s'ha reiniciat durant l'activitat.")
            prepare(sport)
        }
        recoveryTime = SystemClock.elapsedRealtime()
        return activity
    }

    /**
     * Tanca l'activitat local com a interrompuda, conserva les mostres i desa el motiu. Finalment,
     * neteja l'estat en memòria.
     */
    suspend fun markInterrupted(reason: String) {
        val saved = activity ?: storage.currentRecording() ?: return
        val open = storage.readSegments(saved.id).lastOrNull()?.takeIf { it.endElapsedMillis == null }
        val closed = open?.copy(
            endElapsedMillis = maxOf(open.startElapsedMillis, saved.lastUpdateElapsedMillis + 1)
        )
        storage.save(
            activity = saved.copy(
                recordingStatus = RecordingStatus.INTERRUPTED,
                endedAt = saved.startedAt?.let { maxOf(it, saved.bootEpochMillis + saved.lastUpdateElapsedMillis) },
                updatedAt = System.currentTimeMillis(),
                interruptionReason = reason
            ),
            changedSegments = listOfNotNull(closed)
        )
        activity = null
        command = null
        recoveryTime = null
    }

    /**
     * Aplica l'estat confirmat per Health Services, classifica les mostres de GPS i pols per interval
     * actiu i desa els canvis amb el repositori. En acabar normalment, marca l'activitat com a pendent
     * de transferència.
     */
    suspend fun onExerciseUpdate(update: ExerciseUpdate, userFinished: Boolean): String? {
        val saved = activity ?: return null
        val state = update.exerciseStateInfo.state
        val status = when {
            state.isEnded -> if (userFinished) RecordingStatus.COMPLETED else RecordingStatus.INTERRUPTED
            state.isPaused -> RecordingStatus.PAUSED
            state == ExerciseState.ACTIVE -> RecordingStatus.RECORDING
            else -> return null
        }
        val updateTime = update.elapsedMillis()
        if (updateTime < saved.lastUpdateElapsedMillis && !state.isEnded) return null

        val checkpointTime = update.transitionElapsedMillis(updateTime)
        val segments = storage.readSegments(saved.id)
        val intervalChange = changedInterval(
            saved, segments.lastOrNull(), update, status, updateTime, checkpointTime
        )
        val closedInterval = intervalChange?.takeIf { it.endElapsedMillis != null }
        val activeIntervals = when {
            closedInterval != null -> segments.dropLast(1) + closedInterval
            intervalChange != null -> segments + intervalChange
            else -> segments
        }
        val pauseOrFinishRequestTime = command?.takeIf {
            status == RecordingStatus.RECORDING && it.type != RouteCommand.RESUME
        }?.elapsedMillis
        val sampleWindow = SampleWindow(activeIntervals, updateTime, pauseOrFinishRequestTime)
        val previous = storage.lastPoint(saved.id, closedInterval?.endElapsedMillis)
        val points = routePoints(saved, sampleWindow, previous, update.latestMetrics.getData(DataType.LOCATION))
        val heartRates = heartRateSamples(
            saved, sampleWindow, update.latestMetrics.getData(DataType.HEART_RATE_BPM)
        )
        val record = updatedActivity(saved, update, status, updateTime, checkpointTime)

        storage.save(
            activity = record,
            changedSegments = listOfNotNull(intervalChange),
            points = points,
            trimSegment = closedInterval,
            heartRateSamples = heartRates
        )

        if (intervalChange != null && closedInterval == null) recoveryTime = null
        val commandConfirmed = when (command?.type) {
            RouteCommand.PAUSE -> state.isPaused
            RouteCommand.RESUME -> status == RecordingStatus.RECORDING
            RouteCommand.FINISH, null -> false
        }
        if (state.isEnded || commandConfirmed) command = null
        activity = record.takeUnless { state.isEnded }
        // El servei només encua l'enviament després que storage.save hagi confirmat el commit.
        return record.id.takeIf { status == RecordingStatus.COMPLETED }
    }

    /**
     * Calcula l'interval que cal obrir o tancar. Combina l'estat de Health Services amb
     * l'últim interval desat i les marques temporals d'ordres i recuperació.
     */
    private fun changedInterval(
        saved: ActivityEntity,
        lastInterval: RouteSegment?,
        update: ExerciseUpdate,
        status: RecordingStatus,
        updateTime: Long,
        checkpointTime: Long?
    ): RouteSegment? {
        val openInterval = lastInterval?.takeIf { it.endElapsedMillis == null }
        if (status == RecordingStatus.RECORDING) {
            if (openInterval != null) return null
            val startTime = when {
                recoveryTime != null -> maxOf(updateTime, checkNotNull(recoveryTime))
                saved.recordingStatus == RecordingStatus.PREPARING -> checkpointTime
                    ?: update.startTime?.toEpochMilli()?.minus(saved.bootEpochMillis)
                    ?: updateTime
                else -> checkpointTime ?: updateTime
            }
            val earliestStart = maxOf(
                saved.lastUpdateElapsedMillis,
                lastInterval?.endElapsedMillis ?: 0,
                command?.takeIf { it.type == RouteCommand.RESUME }?.elapsedMillis ?: 0
            )
            return RouteSegment(saved.id, maxOf(startTime, earliestStart))
        }

        if (openInterval == null) return null
        val state = update.exerciseStateInfo.state
        val closingCommand = if (state.isPaused) RouteCommand.PAUSE else RouteCommand.FINISH
        val requestedAt = command?.takeIf { it.type == closingCommand }?.elapsedMillis
        val cutoff = if (state.isEnded && saved.recordingStatus == RecordingStatus.RECORDING) {
            // En alguns dispositius el punt de control final encara correspon a la darrera pausa o represa.
            minOf(updateTime, requestedAt ?: updateTime)
        } else {
            checkpointTime
                ?: requestedAt?.coerceAtMost(updateTime)
                ?: minOf(updateTime, saved.lastUpdateElapsedMillis + 1)
        }
        return openInterval.copy(endElapsedMillis = maxOf(openInterval.startElapsedMillis, cutoff))
    }

    /**
     * Prepara les dades que es desaran de l'activitat. Actualitza les mètriques amb Health Services
     * i marca la transferència com a pendent quan l'usuari ha finalitzat l'exercici.
     */
    private fun updatedActivity(
        saved: ActivityEntity,
        update: ExerciseUpdate,
        status: RecordingStatus,
        updateTime: Long,
        checkpointTime: Long?
    ): ActivityEntity {
        val startedAt = update.startTime?.toEpochMilli() ?: saved.startedAt
        val activeDuration = update.activeDurationCheckpoint?.let { checkpoint ->
            val sinceCheckpoint = if (status == RecordingStatus.RECORDING && checkpointTime != null) {
                (updateTime - checkpointTime).coerceAtLeast(0)
            } else 0L
            checkpoint.activeDuration.toMillis() + sinceCheckpoint
        }
        val distance = update.latestMetrics.getData(DataType.DISTANCE_TOTAL)?.total
            ?.takeIf { it.isFinite() && it >= 0 }
        val stateInfo = update.exerciseStateInfo
        return saved.copy(
            startedAt = startedAt,
            endedAt = if (stateInfo.state.isEnded) {
                startedAt?.let { maxOf(it, saved.bootEpochMillis + updateTime) }
            } else null,
            activeDurationMillis = activeDuration?.let { maxOf(it, saved.activeDurationMillis ?: 0) }
                ?: saved.activeDurationMillis,
            activeDistanceMeters = distance ?: saved.activeDistanceMeters,
            lastUpdateElapsedMillis = maxOf(updateTime, saved.lastUpdateElapsedMillis),
            updatedAt = System.currentTimeMillis(),
            recordingStatus = status,
            transferStatus = if (status == RecordingStatus.COMPLETED) TransferStatus.PENDING else TransferStatus.NOT_READY,
            interruptionReason = if (status == RecordingStatus.INTERRUPTED) stateInfo.endReason.toString() else null
        )
    }

    /**
     * Converteix les lectures de pols vàlides en mostres de Room i les associa a l'interval
     * corresponent segons l'hora de la mesura.
     */
    private fun heartRateSamples(
        activity: ActivityEntity,
        window: SampleWindow,
        samples: List<SampleDataPoint<Double>>
    ): List<HeartRateSampleEntity> = samples.mapNotNull { sample ->
        val bpm = sample.value
        if (!bpm.isFinite() || bpm <= 0) return@mapNotNull null
        val elapsed = sample.timeDurationFromBoot.toMillis()
        val interval = window.intervalAt(elapsed) ?: return@mapNotNull null
        HeartRateSampleEntity(
            activityId = activity.id,
            elapsedRealtimeMillis = elapsed,
            time = activity.bootEpochMillis + elapsed,
            bpm = bpm,
            activeIntervalStart = interval.startElapsedMillis
        )
    }

    /**
     * Ordena les mostres de GPS, descarta lectures invàlides o fora d'un interval actiu i assigna la
     * seqüència i el tram de ruta. Separa els trams després d'una pausa o d'un buit superior a 30
     * segons.
     */
    private fun routePoints(
        activity: ActivityEntity,
        window: SampleWindow,
        previousPoint: TrackPointEntity?,
        samples: List<SampleDataPoint<LocationData>>
    ): List<TrackPointEntity> = buildList {
        var previous = previousPoint
        for (sample in samples.sortedBy { it.timeDurationFromBoot }) {
            val elapsed = sample.timeDurationFromBoot.toMillis()
            val old = previous
            if (old != null && elapsed <= old.elapsedRealtimeMillis) continue
            // Un interval tancat encara admet punts anteriors a la pausa si arriben en ordre.
            val segment = window.intervalAt(elapsed) ?: continue
            val location = sample.value
            if (location.latitude !in -90.0..90.0 || location.longitude !in -180.0..180.0) continue
            val error = (sample.accuracy as? LocationAccuracy)?.horizontalPositionErrorMeters
            if (error != null && error !in 0.0..MAX_HORIZONTAL_ERROR_METERS) continue
            val newSegment = old != null &&
                (old.activeIntervalStart != segment.startElapsedMillis ||
                    elapsed - old.elapsedRealtimeMillis > GPS_GAP_MILLIS)
            val point = TrackPointEntity(
                activityId = activity.id,
                seq = (old?.seq ?: -1) + 1,
                latitude = location.latitude,
                longitude = location.longitude,
                // Health Services retorna Double.MAX_VALUE quan no hi ha altitud.
                altitude = location.altitude.takeIf { it.isFinite() && it != Double.MAX_VALUE },
                accuracy = error?.toFloat(),
                time = activity.bootEpochMillis + elapsed,
                segmentIndex = (old?.segmentIndex ?: 0) + if (newSegment) 1 else 0,
                elapsedRealtimeMillis = elapsed,
                activeIntervalStart = segment.startElapsedMillis
            )
            add(point)
            previous = point
        }
    }

    /**
     * Llegeix el comptador d'arrencades dels ajustos d'Android. Retorna -1 si el dispositiu no el
     * proporciona.
     */
    private fun bootCount(): Int =
        Settings.Global.getInt(contentResolver, Settings.Global.BOOT_COUNT, -1)

    /** Límits de temps compartits per les mostres de GPS i de pols d'una actualització. */
    private class SampleWindow(
        private val intervals: List<RouteSegment>,
        private val updateTime: Long,
        private val pendingCutoff: Long?
    ) {
        /**
         * Cerca l'interval actiu de la mesura. Descarta lectures posteriors a l'actualització
         * o a partir del moment en què es va demanar una pausa o finalització pendent.
         */
        fun intervalAt(elapsed: Long): RouteSegment? {
            if (elapsed > updateTime || (pendingCutoff != null && elapsed >= pendingCutoff)) return null
            return intervals.lastOrNull { it.contains(elapsed) }
        }
    }

    private data class PendingCommand(val type: RouteCommand, val elapsedMillis: Long)

    private companion object {
        const val MAX_HORIZONTAL_ERROR_METERS = 25.0
        const val GPS_GAP_MILLIS = 30_000L
    }
}

internal enum class RouteCommand { PAUSE, RESUME, FINISH }

/**
 * Retorna el temps de l'actualització des de l'arrencada. Si Health Services no el proporciona, fa
 * servir el temps transcorregut del rellotge.
 */
internal fun ExerciseUpdate.elapsedMillis(): Long =
    try {
        getUpdateDurationFromBoot().toMillis()
    } catch (_: IllegalStateException) {
        SystemClock.elapsedRealtime()
    }

/**
 * Converteix el temps del punt de control de Health Services a mil·lisegons des de l'arrencada.
 * Retorna null si el punt és absent o queda fora dels límits de l'actualització.
 */
internal fun ExerciseUpdate.transitionElapsedMillis(updateTime: Long): Long? {
    val bootEpoch = System.currentTimeMillis() - SystemClock.elapsedRealtime()
    return activeDurationCheckpoint?.time?.toEpochMilli()?.minus(bootEpoch)?.takeIf { it in 0..updateTime }
}
