package cat.ruteta.watch.recording

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class Sport { RUNNING, HIKING, CYCLING }
enum class SessionPhase { IDLE, STARTING, ACTIVE, PAUSED, FINISHED, ERROR }
data class SessionSnapshot(
    val phase: SessionPhase = SessionPhase.IDLE,
    val sport: Sport = Sport.RUNNING,
    val heartRate: Double? = null,
    val speed: Double? = null,
    val distance: Double? = null,
    val busy: Boolean = false,
    val message: String? = null
)

/** In-process observation of the foreground service; Health Services owns exercise state. */
object ExerciseSession {
    internal val mutable = MutableStateFlow(SessionSnapshot())
    val state = mutable.asStateFlow()
}
