package cat.ruteta.watch.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "track_points",
    primaryKeys = ["activityId", "seq"],
    foreignKeys = [
        ForeignKey(entity = ActivityEntity::class, parentColumns = ["id"],
            childColumns = ["activityId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index(value = ["activityId", "elapsedRealtimeMillis"], unique = true)]
)
internal data class TrackPointEntity(
    val activityId: String,
    val seq: Int,
    val latitude: Double,
    val longitude: Double,
    val altitude: Double?,
    val accuracy: Float?,
    val time: Long,
    val segmentIndex: Int,
    val elapsedRealtimeMillis: Long,
    val activeIntervalStart: Long
)
