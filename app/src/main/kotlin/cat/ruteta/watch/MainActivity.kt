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

class MainActivity : ComponentActivity() {
    var recordingBack: (() -> Unit)? = null
    var recordingHold: (() -> Unit)? = null
    private val handler = Handler(Looper.getMainLooper())
    private var held = false
    private var trackingBack = false
    private val longPress = Runnable { held = true; recordingHold?.invoke() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val ambient = rememberAmbientModeManager()
            CompositionLocalProvider(LocalAmbientModeManager provides ambient) {
                WatchTheme { RutetaApp(this) }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (getSharedPreferences("exercise", MODE_PRIVATE).getBoolean("active", false) &&
            ExercisePermissions.granted(this) && ExerciseSession.state.value.phase == SessionPhase.IDLE) {
            ExerciseService.send(this, ExerciseService.RECOVER)
        }
    }

    // Samsung may intercept the long hold for Wallet. The on-screen Stop remains available.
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

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK && trackingBack) {
            handler.removeCallbacks(longPress)
            if (!held && !event.isCanceled) recordingBack?.invoke()
            trackingBack = false
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    override fun onPause() {
        handler.removeCallbacks(longPress)
        trackingBack = false
        super.onPause()
    }
}
