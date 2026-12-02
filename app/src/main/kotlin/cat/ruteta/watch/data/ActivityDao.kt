package cat.ruteta.watch.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert

@Dao
internal interface ActivityDao {
    /** Insereix una activitat nova a la taula activities. Room rebutja els conflictes de clau. */
    @Insert
    suspend fun insertActivity(activity: ActivityEntity)

    /** Actualitza l'activitat que té la mateixa clau primària. */
    @Update
    suspend fun updateActivity(activity: ActivityEntity)

    /** Retorna l'activitat més recent que està en preparació, en curs o en pausa. */
    @Query("SELECT * FROM activities WHERE recordingStatus IN ('PREPARING', 'RECORDING', 'PAUSED') ORDER BY updatedAt DESC LIMIT 1")
    suspend fun findUnfinishedActivity(): ActivityEntity?

    /** Consulta la lectura de pols més alta de les activitats que ja s'han tancat. */
    @Query("""
        SELECT MAX(h.bpm)
        FROM heart_rate_samples h
        JOIN activities a ON a.id = h.activityId
        WHERE a.recordingStatus IN ('COMPLETED', 'INTERRUPTED')
          AND h.bpm BETWEEN :minimum AND :maximum
    """)
    suspend fun highestRecordedHeartRate(minimum: Int, maximum: Int): Double?

    /** Retorna els identificadors d'activitats finalitzades i pendents, en ordre de finalització. */
    @Query("SELECT id FROM activities WHERE recordingStatus = 'COMPLETED' AND transferStatus = 'PENDING' ORDER BY endedAt, id")
    suspend fun findPendingActivityIds(): List<String>

    /** Retorna les dades de l'activitat indicada si està finalitzada i pendent de transferència. */
    @Query("SELECT * FROM activities WHERE id = :id AND recordingStatus = 'COMPLETED' AND transferStatus = 'PENDING'")
    suspend fun findPendingActivity(id: String): ActivityEntity?

    /**
     * Llegeix una pàgina de punts d'una activitat pendent, a partir d'una seqüència exclusiva i en
     * ordre ascendent.
     */
    @Query("""
        SELECT track_points.* FROM track_points
        INNER JOIN activities ON track_points.activityId = activities.id
        WHERE activities.id = :id
          AND activities.recordingStatus = 'COMPLETED'
          AND activities.transferStatus = 'PENDING'
          AND track_points.seq > :afterSequence
        ORDER BY track_points.seq
        LIMIT :limit
    """)
    suspend fun readPendingPoints(id: String, afterSequence: Int, limit: Int): List<TrackPointEntity>

    /** Pagina el pols per temps exportable i clau primària, sense perdre empats. */
    @Query("""
        SELECT * FROM heart_rate_samples
        WHERE activityId = :id AND
          (time > :afterTime OR (time = :afterTime AND elapsedRealtimeMillis > :afterElapsed))
        ORDER BY time, elapsedRealtimeMillis
        LIMIT :limit
    """)
    suspend fun readHeartRatePage(id: String, afterTime: Long, afterElapsed: Long, limit: Int): List<HeartRateSampleEntity>

    /** L'ACK només pot avançar una activitat finalitzada i pendent. */
    @Query("""
        UPDATE activities SET transferStatus = 'ACKNOWLEDGED', transferCleanupPending = 1, updatedAt = :now
        WHERE id = :id AND recordingStatus = 'COMPLETED' AND transferStatus = 'PENDING'
    """)
    suspend fun acknowledge(id: String, now: Long): Int

    @Query("SELECT EXISTS(SELECT 1 FROM activities WHERE id = :id AND recordingStatus = 'COMPLETED' AND transferStatus = 'ACKNOWLEDGED')")
    suspend fun isAcknowledged(id: String): Boolean

    @Query("SELECT transferCleanupPending FROM activities WHERE id = :id AND recordingStatus = 'COMPLETED' AND transferStatus = 'ACKNOWLEDGED'")
    suspend fun needsTransferCleanup(id: String): Boolean?

    @Query("UPDATE activities SET transferCleanupPending = 0 WHERE id = :id AND recordingStatus = 'COMPLETED' AND transferStatus = 'ACKNOWLEDGED'")
    suspend fun markTransferCleaned(id: String)

    @Query("""
        SELECT id FROM activities WHERE recordingStatus = 'COMPLETED'
        AND (transferStatus = 'PENDING' OR (transferStatus = 'ACKNOWLEDGED' AND transferCleanupPending = 1))
        ORDER BY endedAt, id
    """)
    suspend fun findTransferWorkIds(): List<String>

    /** Llegeix els intervals actius de l'activitat ordenats pel moment d'inici. */
    @Query("SELECT * FROM active_intervals WHERE activityId = :id ORDER BY startElapsedMillis")
    suspend fun readSegments(id: String): List<RouteSegment>

    /** Insereix intervals nous o actualitza els que ja tenen la mateixa clau. */
    @Upsert
    suspend fun upsertSegments(segments: List<RouteSegment>)

    /** Retorna el punt GPS més recent anterior al límit temporal indicat. */
    @Query("SELECT * FROM track_points WHERE activityId = :id AND elapsedRealtimeMillis < :before ORDER BY elapsedRealtimeMillis DESC LIMIT 1")
    suspend fun lastPoint(id: String, before: Long): TrackPointEntity?

    /**
     * Suprimeix els punts GPS d'aquest interval a partir del nou límit de tancament, inclòs el límit.
     */
    @Query("DELETE FROM track_points WHERE activityId = :id AND activeIntervalStart = :intervalStart AND elapsedRealtimeMillis >= :cutoff")
    suspend fun deletePointsAfter(id: String, intervalStart: Long, cutoff: Long)

    /** Insereix en bloc els punts GPS acceptats pel gravador. */
    @Insert
    suspend fun insertPoints(points: List<TrackPointEntity>)

    /** Insereix lectures de pols en bloc i ignora les que repeteixen la clau d'una mostra desada. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertHeartRateSamples(samples: List<HeartRateSampleEntity>)

    /**
     * Suprimeix les lectures de pols d'aquest interval a partir del nou límit de tancament, inclòs el
     * límit.
     */
    @Query("DELETE FROM heart_rate_samples WHERE activityId = :id AND activeIntervalStart = :intervalStart AND elapsedRealtimeMillis >= :cutoff")
    suspend fun deleteHeartRateAfter(id: String, intervalStart: Long, cutoff: Long)
}
