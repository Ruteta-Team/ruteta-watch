package cat.ruteta.watch.data

import androidx.room.Entity
import androidx.room.ForeignKey

/** One Health Services measurement per activity and monotonic timestamp. */
@Entity(
    tableName = "heart_rate_samples",
    primaryKeys = ["activityId", "elapsedRealtimeMillis"],
    foreignKeys = [
        ForeignKey(
            entity = ActivityEntity::class,
            parentColumns = ["id"],
            childColumns = ["activityId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
internal data class HeartRateSampleEntity(
    val activityId: String,
    val elapsedRealtimeMillis: Long,
    val time: Long,
    val bpm: Double,
    val activeIntervalStart: Long
)
