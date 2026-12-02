package cat.ruteta.watch.recording.ui

import android.Manifest
import android.content.Intent
import android.database.sqlite.SQLiteException
import android.os.Build
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.NavDisplay
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.navigation3.rememberSwipeDismissableSceneStrategy
import cat.ruteta.watch.MainActivity
import cat.ruteta.watch.data.ActivityRepository
import cat.ruteta.watch.data.RouteDatabase
import cat.ruteta.watch.recording.ExercisePermissions
import cat.ruteta.watch.recording.ExerciseService
import cat.ruteta.watch.recording.ExerciseSession
import cat.ruteta.watch.recording.SessionPhase
import cat.ruteta.watch.recording.SessionSnapshot
import cat.ruteta.watch.recording.Sport
import cat.ruteta.watch.recording.metrics.HeartRateZones
import cat.ruteta.watch.recording.ui.screens.ActivityTimeText
import cat.ruteta.watch.recording.ui.screens.ExercisePermissionsScreen
import cat.ruteta.watch.recording.ui.screens.FinishActivityDialog
import cat.ruteta.watch.recording.ui.screens.PausedActivityScreen
import cat.ruteta.watch.recording.ui.screens.PausedTimeText
import cat.ruteta.watch.recording.ui.screens.RecordingScreen
import cat.ruteta.watch.recording.ui.screens.SelectTimeText
import cat.ruteta.watch.recording.ui.screens.SportSelectionScreen
import cat.ruteta.watch.recording.ui.screens.StartActivityScreen
import cat.ruteta.watch.recording.ui.screens.StartTimeText
import kotlinx.serialization.Serializable

// definim ses pantalles
@Serializable
private enum class Page : NavKey { SELECT, START, RECORD, PAUSE, PERMISSIONS }

/**
 * Coordina la navegació, els permisos i les ordres al servei. Observa [ExerciseSession] per
 * actualitzar la pantalla quan canvia la fase.
 */
@Composable
fun RutetaApp(activity: MainActivity) {
    val snapshot by ExerciseSession.state.collectAsStateWithLifecycle()
    val repository = remember(activity) { ActivityRepository(RouteDatabase.get(activity)) }
    var recordedMaxHr by rememberSaveable { mutableIntStateOf(0) }
    val maxHr = maxOf(HeartRateZones.PRESET_MAXIMUM_BPM, recordedMaxHr)
    var sport by rememberSaveable { mutableStateOf(Sport.RUNNING) }
    var page by rememberSaveable { mutableStateOf(Page.SELECT) }
    var showFinishDialog by rememberSaveable { mutableStateOf(false) }
    var permissionMessage by rememberSaveable { mutableStateOf<String?>(null) }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    /** si tenim un exercici en segon pla, reprèn. */
    fun resumeExercise() {
        ExerciseService.send(activity, ExerciseService.RESUME)
    }

    /**
     * Demana el permís de notificacions a partir de l'API 33 i envia al servei l'ordre d'inici amb
     * l'esport triat.
     */
    fun startExercise() {
        if (Build.VERSION.SDK_INT >= 33) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        ExerciseService.send(activity, ExerciseService.START, sport)
    }

    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (ExercisePermissions.granted(activity)) {
            page = Page.START
            startExercise()
        } else {
            permissionMessage = "Calen ubicació precisa, activitat física i freqüència cardíaca per enregistrar."
        }
    }

    /**
     * Demana al servei que aturi l'exercici si no hi ha una ordre en curs.
     */
    fun pause(finish: Boolean = false) {
        if (!snapshot.busy) {
            showFinishDialog = finish
            ExerciseService.send(activity, ExerciseService.PAUSE)
        }
    }

    /**
     * Gestiona Enrere segons la pàgina i la fase actuals. Durant una ordre en curs, no modifica la
     * navegació.
     */
    fun back() {
        if (snapshot.busy) return
        when (page) {
            Page.SELECT -> activity.finish()
            Page.RECORD -> pause()
            Page.PAUSE -> showFinishDialog = false
            Page.START -> page = Page.SELECT
            Page.PERMISSIONS -> page = Page.START
        }
    }
    // Registra les accions del botó físic només mentre es mostra l'enregistrament.
    SideEffect {
        activity.recordingBack = if (page == Page.RECORD) ({ pause() }) else null
        activity.recordingHold = if (page == Page.RECORD) ({ pause(true) }) else null
    }
    DisposableEffect(activity) {
        onDispose { activity.recordingBack = null; activity.recordingHold = null }
    }
    BackHandler { back() }

    // Consulta les activitats tancades en obrir l'app i quan s'acaba una sessió.
    LaunchedEffect(repository, snapshot.phase == SessionPhase.FINISHED) {
        try {
            recordedMaxHr = repository.highestRecordedHeartRate() ?: 0
        } catch (error: SQLiteException) {
            Log.w("RutetaApp", "No s'ha pogut llegir el màxim registrat.", error)
        }
    }

    LaunchedEffect(snapshot.phase) {
        when (snapshot.phase) {
            SessionPhase.ACTIVE -> { sport = snapshot.sport; page = Page.RECORD; showFinishDialog = false }
            SessionPhase.PAUSED -> { sport = snapshot.sport; page = Page.PAUSE }
            SessionPhase.FINISHED -> {
                showFinishDialog = false
                snapshot.message?.let { Toast.makeText(activity, it, Toast.LENGTH_LONG).show() }
                ExerciseSession.mutable.value = SessionSnapshot()
                page = Page.SELECT
            }
            SessionPhase.ERROR -> {
                showFinishDialog = false
                page = Page.START
            }
            else -> Unit
        }
    }

    // Les pantalles reben dades i accions. Els permisos i la navegació es gestionen aquí.
    AppScaffold(timeText = {
        when (page) {
            Page.SELECT -> SelectTimeText()
            Page.RECORD -> ActivityTimeText(snapshot, maxHr)
            Page.PAUSE -> PausedTimeText()
            Page.START -> StartTimeText()
            else -> Unit
        }
    }) {
        NavDisplay(
            backStack = listOf(page),
            onBack = ::back,
            sceneStrategy = rememberSwipeDismissableSceneStrategy(),
            entryProvider = { current ->
                NavEntry(current) {
                    when (current) {
                        Page.SELECT -> SportSelectionScreen { selectedSport ->
                            sport = selectedSport
                            page = Page.START
                        }
                        Page.START -> StartActivityScreen(
                            busy = snapshot.busy,
                            message = snapshot.message,
                            showLocationSettings = snapshot.phase == SessionPhase.ERROR,
                            onStart = {
                                when {
                                    ExercisePermissions.granted(activity) -> startExercise()
                                    else -> {
                                        permissionMessage = null
                                        page = Page.PERMISSIONS
                                    }
                                }
                            },
                            onLocationSettings = {
                                activity.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                            },
                            onBack = ::back,
                            sport = sport
                        )
                        Page.RECORD -> RecordingScreen(snapshot, maxHr)
                        Page.PAUSE -> PausedActivityScreen(
                            busy = snapshot.busy,
                            message = snapshot.message,
                            onFinish = { showFinishDialog = true },
                            onResume = ::resumeExercise,
                            sport = sport
                        )
                        Page.PERMISSIONS -> ExercisePermissionsScreen(
                            message = permissionMessage,
                            onRequestPermissions = { permissions.launch(ExercisePermissions.required()) },
                            onOpenSettings = {
                                activity.startActivity(
                                    Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        ("package:" + activity.packageName).toUri()
                                    )
                                )
                            },
                            onBack = ::back
                        )
                    }
                }
            }
        )

        FinishActivityDialog(
            visible = page == Page.PAUSE && showFinishDialog && !snapshot.busy,
            sport = snapshot.sport,
            onDismiss = { showFinishDialog = false },
            onConfirm = {
                if (showFinishDialog && !snapshot.busy && snapshot.phase == SessionPhase.PAUSED) {
                    showFinishDialog = false
                    ExerciseService.send(activity, ExerciseService.END)
                }
            }
        )
    }
}
