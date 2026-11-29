package cat.ruteta.watch.data

import androidx.room.Entity
import androidx.room.ForeignKey

/** Confirmed active interval. Points at the end boundary belong outside this interval. */
@Entity(
    tableName = "active_intervals",
    primaryKeys = ["activityId", "startElapsedMillis"],
    foreignKeys = [
        ForeignKey(entity = ActivityEntity::class, parentColumns = ["id"],
            childColumns = ["activityId"], onDelete = ForeignKey.CASCADE)
    ]
)
internal data class RouteSegment(
    val activityId: String,
    val startElapsedMillis: Long,
    val endElapsedMillis: Long? = null
) {
    /**
     * Comprova si el temps des de l'arrencada pertany a l'interval. L'inici hi està inclòs i, si hi ha
     * un final, queda exclòs.
     */
    fun contains(time: Long): Boolean =
        time >= startElapsedMillis && (endElapsedMillis == null || time < endElapsedMillis)
}
