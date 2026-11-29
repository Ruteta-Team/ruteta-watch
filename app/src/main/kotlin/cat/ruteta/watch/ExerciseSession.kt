package cat.ruteta.watch

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class Sport { RUNNING, HIKING }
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

object ExercisePermissions {
    /**
     * Retorna els permisos d'ubicació, activitat física i pols que cal demanar segons la versió
     * d'Android.
     */
    fun required(): Array<String> = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION,
        Manifest.permission.ACTIVITY_RECOGNITION,
        if (Build.VERSION.SDK_INT >= 36) "android.permission.health.READ_HEART_RATE"
        else Manifest.permission.BODY_SENSORS
    )
    /** Comprova amb ContextCompat que tots els permisos de [required] estan concedits. */
    fun granted(context: Context) = required().all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }
}

object MetricFormat {
    /**
     * Converteix una velocitat en m/s a minuts i segons per quilòmetre. Mostra un guió per a lectures
     * absents, no finites o massa baixes.
     */
    fun pace(speed: Double?): String {
        if (speed == null || !speed.isFinite() || speed <= 0.1) return "—"
        val seconds = (1000 / speed).toInt()
        return "%d:%02d".format(java.util.Locale.ROOT, seconds / 60, seconds % 60)
    }
    /**
     * Converteix metres a quilòmetres amb un decimal i format català. Mostra un guió si la distància
     * és absent o invàlida.
     */
    fun distance(meters: Double?): String =
        if (meters == null || !meters.isFinite() || meters < 0) "—"
        else "%.1f".format(java.util.Locale.forLanguageTag("ca"), meters / 1000)
}
