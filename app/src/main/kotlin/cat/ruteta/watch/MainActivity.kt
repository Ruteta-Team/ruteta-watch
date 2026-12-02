package cat.ruteta.watch

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.wear.compose.foundation.LocalAmbientModeManager
import androidx.wear.compose.foundation.rememberAmbientModeManager
import cat.ruteta.watch.recording.ExercisePermissions
import cat.ruteta.watch.recording.ExerciseService
import cat.ruteta.watch.recording.ExerciseSession
import cat.ruteta.watch.recording.SessionPhase
import cat.ruteta.watch.recording.ui.RutetaApp
import cat.ruteta.watch.ui.theme.WatchTheme

class MainActivity : ComponentActivity() {
    var recordingBack: (() -> Unit)? = null
    var recordingHold: (() -> Unit)? = null
    private val handler = Handler(Looper.getMainLooper())
    private var held = false
    private var trackingBack = false
    private val longPress = Runnable { held = true; recordingHold?.invoke() }

    /**
     * Obre la interfície de Compose amb el tema de Ruteta i hi proporciona el gestor del mode ambient
     * de Wear OS.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val ambient = rememberAmbientModeManager()
            CompositionLocalProvider(LocalAmbientModeManager provides ambient) {
                WatchTheme { RutetaApp(this) }
            }
        }
    }

    /**
     * Quan l'activitat torna al primer pla, demana al servei que recuperi l'exercici si les
     * preferències indiquen que n'hi havia un i els permisos continuen concedits.
     */
    override fun onStart() {
        super.onStart()
        if (getSharedPreferences("exercise", MODE_PRIVATE).getBoolean("active", false) &&
            ExercisePermissions.granted(this) && ExerciseSession.state.value.phase == SessionPhase.IDLE) {
            ExerciseService.send(this, ExerciseService.RECOVER)
        }
    }

    // Samsung may intercept the long hold for Wallet. The on-screen Stop remains available.
    /**
     * Durant l'enregistrament, inicia un temporitzador de cinc segons en prémer Enrere. Consumeix les
     * repeticions de la tecla.
     */
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK && recordingBack != null) {
            if (event.repeatCount == 0) {
                held = false
                trackingBack = true
                handler.postDelayed(longPress, 5_000)
            }
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    /**
     * Cancel·la el temporitzador d'Enrere i executa l'acció curta si la pulsació no s'ha cancel·lat ni
     * s'ha convertit en llarga.
     */
    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK && trackingBack) {
            handler.removeCallbacks(longPress)
            if (!held && !event.isCanceled) recordingBack?.invoke()
            trackingBack = false
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    /**
     * Cancel·la la pulsació llarga pendent i reinicia el seguiment de la tecla quan l'activitat perd
     * el primer pla.
     */
    override fun onPause() {
        handler.removeCallbacks(longPress)
        trackingBack = false
        super.onPause()
    }
}
