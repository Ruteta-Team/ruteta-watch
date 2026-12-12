package cat.ruteta.watch.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import cat.ruteta.watch.recording.Sport

internal enum class ActivitySource { WEAR }
internal enum class RecordingStatus { PREPARING, RECORDING, PAUSED, COMPLETED, INTERRUPTED }
internal enum class TransferStatus { NOT_READY, PENDING, ACKNOWLEDGED }

@Entity(tableName = "activities", indices = [Index("recordingStatus"), Index("transferStatus")])
internal data class ActivityEntity(
    @PrimaryKey val id: String,
    val source: ActivitySource = ActivitySource.WEAR,
    val activityType: String,
    val startedAt: Long?,
    val endedAt: Long? = null,
    val activeDurationMillis: Long? = null,
    val activeDistanceMeters: Double? = null,
    val recordingStatus: RecordingStatus = RecordingStatus.PREPARING,
    val transferStatus: TransferStatus = TransferStatus.NOT_READY,
    val bootCount: Int,
    val bootEpochMillis: Long,
    val lastUpdateElapsedMillis: Long,
    val updatedAt: Long,
    val interruptionReason: String? = null,
    // Permet reprendre la retirada del DataItem si el procés s'atura després de desar l'ACK.
    @ColumnInfo(defaultValue = "0") val transferCleanupPending: Boolean = false
)

/** Converteix l'esport de l'aplicació al codi d'activitat que es desa a Room. */
internal fun Sport.toActivityType(): String = when (this) {
    Sport.RUNNING -> "CARRERA"
    Sport.HIKING -> "EXCURSION"
    Sport.CYCLING -> "CICLISMO"
}

/** Recupera l'esport desat; els codis desconeguts mantenen el valor històric de córrer. */
internal fun ActivityEntity.toSport(): Sport = when (activityType) {
    "EXCURSION" -> Sport.HIKING
    "CICLISMO" -> Sport.CYCLING
    else -> Sport.RUNNING
}
