package cat.ruteta.watch.data

import androidx.room.withTransaction
import cat.ruteta.watch.HeartRateZones
import kotlin.math.roundToInt

/** Local storage for watch recordings. ExerciseService serializes recorder operations. */
internal class ActivityRepository(private val database: RouteDatabase) {
    private val dao = database.activityDao()

    /**
     * Insereix l'activitat només si no n'hi ha cap d'inacabada. Fa la comprovació i la inserció dins
     * la mateixa transacció de Room.
     */
    suspend fun insertIfNoUnfinishedActivity(activity: ActivityEntity): Boolean =
        database.withTransaction {
            if (dao.findUnfinishedActivity() != null) return@withTransaction false
            dao.insertActivity(activity)
            true
        }

    /** Consulta al DAO si hi ha una activitat local inacabada. */
    suspend fun currentRecording(): ActivityEntity? = dao.findUnfinishedActivity()

    /** Llegeix el màxim registrat dins del rang que es pot fer servir com a referència. */
    suspend fun highestRecordedHeartRate(): Int? = dao.highestRecordedHeartRate(
        minimum = HeartRateZones.PRESET_MAXIMUM_BPM,
        maximum = HeartRateZones.MAX_REFERENCE_BPM
    )?.roundToInt()

    /** Consulta al DAO els identificadors de les activitats acabades que esperen transferència. */
    suspend fun findPendingActivityIds(): List<String> = dao.findPendingActivityIds()

    /** Consulta al DAO les dades de l'activitat acabada i pendent que correspon a l'identificador. */
    suspend fun findPendingActivity(activityId: String): ActivityEntity? =
        dao.findPendingActivity(activityId)

    /**
     * Llegeix fins a 500 punts GPS d'una activitat pendent. Per continuar, passa la seqüència de
     * l'últim punt de la pàgina anterior.
     */
    suspend fun readPendingPoints(activityId: String, afterSequence: Int = -1): List<TrackPointEntity> =
        dao.readPendingPoints(activityId, afterSequence, POINT_PAGE_SIZE)

    private companion object {
        const val POINT_PAGE_SIZE = 500
    }

    /** Consulta al DAO els intervals actius desats d'una activitat. */
    suspend fun readSegments(activityId: String): List<RouteSegment> = dao.readSegments(activityId)

    /**
     * Consulta el punt més recent estrictament anterior al límit indicat. Sense límit explícit, fa
     * servir Long.MAX_VALUE.
     */
    suspend fun lastPoint(activityId: String, before: Long?): TrackPointEntity? =
        dao.lastPoint(activityId, before ?: Long.MAX_VALUE)

    /**
     * Aplica en una mateixa transacció el retall de mostres, els canvis d'intervals, els punts GPS,
     * les lectures de pols i les dades actualitzades de l'activitat.
     */
    suspend fun save(
        activity: ActivityEntity,
        changedSegments: List<RouteSegment> = emptyList(),
        points: List<TrackPointEntity> = emptyList(),
        trimSegment: RouteSegment? = null,
        heartRateSamples: List<HeartRateSampleEntity> = emptyList()
    ) = database.withTransaction {
        if (trimSegment != null) {
            val cutoff = checkNotNull(trimSegment.endElapsedMillis)
            dao.deletePointsAfter(activity.id, trimSegment.startElapsedMillis, cutoff)
            dao.deleteHeartRateAfter(activity.id, trimSegment.startElapsedMillis, cutoff)
        }
        if (changedSegments.isNotEmpty()) dao.upsertSegments(changedSegments)
        if (points.isNotEmpty()) dao.insertPoints(points)
        if (heartRateSamples.isNotEmpty()) dao.insertHeartRateSamples(heartRateSamples)
        dao.updateActivity(activity)
    }
}
