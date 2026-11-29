package cat.ruteta.watch

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.NavDisplay
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.navigation3.rememberSwipeDismissableSceneStrategy
import cat.ruteta.watch.ui.screens.ActivityTimeText
import cat.ruteta.watch.ui.screens.CompletedActivityScreen
import cat.ruteta.watch.ui.screens.ExercisePermissionsScreen
import cat.ruteta.watch.ui.screens.FinishActivityScreen
import cat.ruteta.watch.ui.screens.MaximumHeartRateScreen
import cat.ruteta.watch.ui.screens.PausedActivityScreen
import cat.ruteta.watch.ui.screens.RecordingScreen
import cat.ruteta.watch.ui.screens.SportSelectionScreen
import cat.ruteta.watch.ui.screens.StartActivityScreen
import kotlinx.serialization.Serializable

@Serializable
private enum class Page : NavKey { SELECT, START, RECORD, PAUSE, FINISH, DONE, HR, PERMISSIONS }

/**
 * Coordina la navegació, els permisos i les ordres al servei. Observa [ExerciseSession] per
 * actualitzar la pantalla quan canvia la fase.
 */
@Composable
fun RutetaApp(activity: MainActivity) {
    val snapshot by ExerciseSession.state.collectAsStateWithLifecycle()
    val prefs = remember { activity.getSharedPreferences("settings", 0) }
    var maxHr by rememberSaveable { mutableIntStateOf(prefs.getInt("max_hr", 0)) }
    var editHr by rememberSaveable { mutableIntStateOf(if (maxHr > 0) maxHr else 190) }
    var sport by rememberSaveable { mutableStateOf(Sport.RUNNING) }
    var page by rememberSaveable { mutableStateOf(Page.SELECT) }
    var finishRequested by rememberSaveable { mutableStateOf(false) }
    var permissionMessage by rememberSaveable { mutableStateOf<String?>(null) }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    /** Reinicia l'estat de pantalla de la sessió acabada i torna a l'inici. */
    fun returnToSelection() {
        ExerciseSession.mutable.value = SessionSnapshot()
        page = Page.SELECT
    }

    /** Demana al servei que reprengui la sessió en pausa. */
    fun resumeExercise() {
        ExerciseService.send(activity, ExerciseService.RESUME)
    }

    /** Prepara el valor que s'editarà a la pantalla de freqüència màxima. */
    fun editMaximumHeartRate() {
        editHr = maxHr.takeIf { it > 0 } ?: 190
        page = Page.HR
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
     * Demana al servei que pausi l'exercici si no hi ha una ordre en curs. Si escau, indica que s'ha
     * de mostrar la confirmació de finalització.
     */
    fun pause(finish: Boolean = false) {
        if (!snapshot.busy) {
            finishRequested = finish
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
            Page.FINISH -> { finishRequested = false; page = Page.PAUSE }
            Page.PAUSE -> Unit
            Page.START, Page.HR -> page = Page.SELECT
            Page.DONE -> returnToSelection()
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

    LaunchedEffect(snapshot.phase) {
        when (snapshot.phase) {
            SessionPhase.ACTIVE -> { sport = snapshot.sport; page = Page.RECORD; finishRequested = false }
            SessionPhase.PAUSED -> { sport = snapshot.sport; page = if (finishRequested) Page.FINISH else Page.PAUSE }
            SessionPhase.FINISHED -> page = Page.DONE
            SessionPhase.ERROR -> page = Page.START
            else -> Unit
        }
    }

    // Les pantalles reben dades i accions. Els permisos i la navegació es gestionen aquí.
    AppScaffold(timeText = {
        if (page == Page.RECORD) ActivityTimeText(snapshot, maxHr)
    }) {
        NavDisplay(
            backStack = listOf(page),
            onBack = ::back,
            sceneStrategy = rememberSwipeDismissableSceneStrategy<Page>(),
            entryProvider = { current ->
                NavEntry(current) {
                    when (current) {
                        Page.SELECT -> SportSelectionScreen(
                            onSportSelected = { selectedSport ->
                                sport = selectedSport
                                page = Page.START
                            },
                            onHeartRateSettings = ::editMaximumHeartRate
                        )
                        Page.START -> StartActivityScreen(
                            busy = snapshot.busy,
                            message = snapshot.message,
                            showLocationSettings = snapshot.phase == SessionPhase.ERROR,
                            onStart = {
                                when {
                                    maxHr == 0 -> editMaximumHeartRate()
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
                            onBack = ::back
                        )
                        Page.RECORD -> RecordingScreen(snapshot, maxHr)
                        Page.PAUSE -> PausedActivityScreen(
                            sport = sport,
                            busy = snapshot.busy,
                            message = snapshot.message,
                            onFinish = { page = Page.FINISH },
                            onResume = ::resumeExercise
                        )
                        Page.FINISH -> FinishActivityScreen(
                            sport = sport,
                            busy = snapshot.busy,
                            message = snapshot.message,
                            onReturnToPause = { page = Page.PAUSE },
                            onConfirm = { ExerciseService.send(activity, ExerciseService.END) },
                            onResume = ::resumeExercise
                        )
                        Page.DONE -> CompletedActivityScreen(
                            message = snapshot.message,
                            onDone = ::returnToSelection
                        )
                        Page.HR -> MaximumHeartRateScreen(
                            value = editHr,
                            onDecrease = { if (editHr > 80) editHr-- },
                            onIncrease = { if (editHr < 240) editHr++ },
                            onSave = {
                                maxHr = editHr
                                prefs.edit().putInt("max_hr", maxHr).apply()
                                page = Page.START
                            }
                        )
                        Page.PERMISSIONS -> ExercisePermissionsScreen(
                            message = permissionMessage,
                            onRequestPermissions = { permissions.launch(ExercisePermissions.required()) },
                            onOpenSettings = {
                                activity.startActivity(
                                    Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.parse("package:" + activity.packageName)
                                    )
                                )
                            },
                            onBack = ::back
                        )
                    }
                }
            }
        )
    }
}
