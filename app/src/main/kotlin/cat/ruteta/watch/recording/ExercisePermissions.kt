package cat.ruteta.watch.recording

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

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
