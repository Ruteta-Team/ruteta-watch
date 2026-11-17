package cat.ruteta.watch

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.NavDisplay
import androidx.wear.compose.foundation.*
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.*
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.navigation3.rememberSwipeDismissableSceneStrategy
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales
import cat.ruteta.watch.ui.theme.darkAccents
import cat.ruteta.watch.ui.theme.darkPurple
import cat.ruteta.watch.ui.theme.lightAccents
import cat.ruteta.watch.ui.theme.lightPurple
import cat.ruteta.watch.ui.theme.zone1Color
import cat.ruteta.watch.ui.theme.zone2Color
import cat.ruteta.watch.ui.theme.zone3Color
import cat.ruteta.watch.ui.theme.zone4Color
import cat.ruteta.watch.ui.theme.zone5Color
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

private val WatchColors = ColorScheme(
    primary = lightPurple, onPrimary = lightAccents,
    primaryContainer = darkPurple, onPrimaryContainer = lightAccents,
    background = Color.Black, onBackground = lightAccents,
    surfaceContainer = darkAccents, onSurface = lightAccents,
    onSurfaceVariant = lightAccents
)
private val ZoneColors = listOf(
    zone1Color, zone2Color, zone3Color, zone4Color, zone5Color
)

@Composable fun WatchTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = WatchColors,
        typography = Typography(
            bodyMedium = TextStyle(fontSize = 14.sp),
            labelMedium = TextStyle(fontSize = 14.sp),
            titleMedium = TextStyle(fontSize = 16.sp),
            displayMedium = TextStyle(fontSize = 30.sp)
        ),
        content = content
    )
}

@Serializable private enum class Page : NavKey { SELECT, START, RECORD, PAUSE, FINISH, DONE, HR, PERMISSIONS }

@Composable fun RutetaApp(activity: MainActivity) {
    //Inicialització de l'estat de l'aplicació i preferències
    val snapshot by ExerciseSession.state.collectAsStateWithLifecycle()
    val prefs = remember { activity.getSharedPreferences("settings", 0) }
    var maxHr by rememberSaveable { mutableIntStateOf(prefs.getInt("max_hr", 0)) }
    var editHr by rememberSaveable { mutableIntStateOf(if (maxHr > 0) maxHr else 190) }
    var sport by rememberSaveable { mutableStateOf(Sport.RUNNING) }
    var page by rememberSaveable { mutableStateOf(Page.SELECT) }
    var finishRequested by rememberSaveable { mutableStateOf(false) }
    var permissionMessage by rememberSaveable { mutableStateOf<String?>(null) }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    //Inicia una activitat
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

    //Pausa l'activitat en curs, amb opció de finalitzar-la
    fun pause(finish: Boolean = false) {
        if (!snapshot.busy) {
            finishRequested = finish
            ExerciseService.send(activity, ExerciseService.PAUSE)
        }
    }
    
    //Handle back navigation based on the current page and session state.
    fun back() {
        if (snapshot.busy) return
        when (page) {
            Page.SELECT -> activity.finish()
            Page.RECORD -> pause()
            Page.FINISH -> { finishRequested = false; page = Page.PAUSE }
            Page.PAUSE -> Unit // Stay paused until explicitly resumed.
            Page.START, Page.HR -> page = Page.SELECT
            Page.DONE -> { ExerciseSession.mutable.value = SessionSnapshot(); page = Page.SELECT }
            Page.PERMISSIONS -> page = Page.START
        }
    }
    //Update the activity's recording back and hold actions based on the current page.
    SideEffect {
        activity.recordingBack = if (page == Page.RECORD) ({ pause() }) else null
        activity.recordingHold = if (page == Page.RECORD) ({ pause(true) }) else null
    }
    //Clean up the activity's recording back and hold actions when the composable is disposed.
    DisposableEffect(activity) {
        onDispose { activity.recordingBack = null; activity.recordingHold = null }
    }
    //Call and set the back handler to manage back navigation.    
    BackHandler { back() }

    //Update the UI based on the current session phase.
    LaunchedEffect(snapshot.phase) {
        when (snapshot.phase) {
            SessionPhase.ACTIVE -> { sport = snapshot.sport; page = Page.RECORD; finishRequested = false }
            SessionPhase.PAUSED -> { sport = snapshot.sport; page = if (finishRequested) Page.FINISH else Page.PAUSE }
            SessionPhase.FINISHED -> page = Page.DONE
            SessionPhase.ERROR -> page = Page.START
            else -> Unit
        }
    }
    
    //Render the main application scaffold with navigation and content based on the current page.
    AppScaffold(timeText = {
        if (page == Page.RECORD) ActivityTimeText(snapshot, maxHr)
    }) {
        NavDisplay(
            backStack = listOf(page),
            onBack = { back() },
            sceneStrategy = rememberSwipeDismissableSceneStrategy<Page>(),
            entryProvider = { current ->
                NavEntry(current) {
                    when (current) {
                        Page.SELECT -> WatchList {
                            item { Text("ruteta · nova activitat", Modifier.fillMaxWidth().padding(vertical = 8.dp), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center) }
                            item { Action("carrera", Icons.AutoMirrored.Filled.DirectionsRun, tonal = true) { sport = Sport.RUNNING; page = Page.START } }
                            item { Action("excursió", Icons.Default.Hiking, tonal = true) { sport = Sport.HIKING; page = Page.START } }
                            item { Action("FC màxima", Icons.Default.FavoriteBorder, tonal = true) { editHr = maxHr.takeIf { it > 0 } ?: 190; page = Page.HR } }
                        }
                        Page.START -> WatchList {
                            item { Spacer(Modifier.height(24.dp)) }
                            item {
                                Action(if (snapshot.busy) "iniciant…" else "iniciar activitat", enabled = !snapshot.busy) {
                                    if (maxHr == 0) { editHr = 190; page = Page.HR }
                                    else if (ExercisePermissions.granted(activity)) startExercise()
                                    else { permissionMessage = null; page = Page.PERMISSIONS }
                                }
                            }
                            snapshot.message?.let { item { Heading(it) } }
                            if (snapshot.phase == SessionPhase.ERROR) item {
                                Action("ubicació", Icons.Default.LocationOn, tonal = true) {
                                    activity.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                }
                            }
                            item { Action("enrere", Icons.AutoMirrored.Filled.ArrowBack, tonal = true, enabled = !snapshot.busy) { back() } }
                        }
                        Page.RECORD -> RecordingScreen(snapshot, maxHr)
                        Page.PAUSE -> WatchList {
                            item { SportHeading(sport, "activitat pausada") }
                            item { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                                RoundAction(Icons.Default.Stop, "finalitzar", !snapshot.busy, true) { page = Page.FINISH }
                                Spacer(Modifier.width(6.dp))
                                RoundAction(Icons.Default.PlayArrow, "reprendre", !snapshot.busy) { ExerciseService.send(activity, ExerciseService.RESUME) }
                            } }
                            snapshot.message?.let { item { Heading(it) } }
                        }
                        Page.FINISH -> WatchList {
                            item { SportHeading(sport, "finalitzar activitat?") }
                            item { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                                RoundAction(Icons.Default.Pause, "pausa", !snapshot.busy, true) { page = Page.PAUSE }
                                Spacer(Modifier.width(6.dp))
                                RoundAction(Icons.Default.Check, "confirmar finalització", !snapshot.busy) { ExerciseService.send(activity, ExerciseService.END) }
                            } }
                            item { Action("reprendre", Icons.Default.PlayArrow, enabled = !snapshot.busy) { ExerciseService.send(activity, ExerciseService.RESUME) } }
                            snapshot.message?.let { item { Heading(it) } }
                        }
                        Page.DONE -> WatchList {
                            item {
                                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.FavoriteBorder, null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.height(10.dp))
                                    Heading("activitat finalitzada")
                                }
                            }
                            snapshot.message?.let { item { Heading(it) } }
                            item { Action("fet", Icons.Default.Check) {
                                ExerciseSession.mutable.value = SessionSnapshot()
                                page = Page.SELECT
                            } }
                        }
                        Page.HR -> WatchList {
                            item { Heading("freqüència cardíaca màxima") }
                            item { Heading("$editHr bpm") }
                            item { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                                RoundAction(Icons.Default.Remove, "reduir màxim", editHr > 80, true) { editHr-- }
                                Spacer(Modifier.width(6.dp))
                                RoundAction(Icons.Default.Add, "augmentar màxim", editHr < 240) { editHr++ }
                            } }
                            item { Heading("Tria el teu valor. Zones: 60 · 70 · 80 · 90%.") }
                            item { Action("desar", Icons.Default.Check) {
                                maxHr = editHr
                                prefs.edit().putInt("max_hr", maxHr).apply()
                                page = Page.START
                            } }
                        }
                        Page.PERMISSIONS -> WatchList {
                            item { Heading(permissionMessage ?: "Ruteta necessita GPS i freqüència cardíaca per mostrar distància, ritme i zones.") }
                            item { Action("permetre", Icons.Default.Check) {
                                permissions.launch(ExercisePermissions.required())
                            } }
                            if (permissionMessage != null) item {
                                Action("ajustos", Icons.Default.Settings, tonal = true) {
                                    activity.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + activity.packageName)))
                                }
                            }
                            item { Action("enrere", Icons.AutoMirrored.Filled.ArrowBack, tonal = true) { back() } }
                        }
                    }
                }
            }
        )
    }
}

@Composable private fun WatchList(content: TransformingLazyColumnScope.() -> Unit) {
    val state = rememberTransformingLazyColumnState()
    ScreenScaffold(scrollState = state) { padding ->
        TransformingLazyColumn(
            state = state, contentPadding = padding,
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content
        )
    }
}

@Composable private fun Heading(text: String) {
    Text(text, Modifier.fillMaxWidth().padding(vertical = 8.dp),
        style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
}

@Composable private fun SportHeading(sport: Sport, title: String) {
    Column(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(if (sport == Sport.RUNNING) Icons.AutoMirrored.Filled.DirectionsRun else Icons.Default.Hiking,
            null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
        Heading(title)
    }
}

@Composable private fun TransformingLazyColumnItemScope.Action(
    text: String, icon: ImageVector? = null, enabled: Boolean = true,
    tonal: Boolean = false, onClick: () -> Unit
) {
    val transformationSpec = rememberTransformationSpec()
    Button(
        onClick = onClick, enabled = enabled,
        transformation = SurfaceTransformation(transformationSpec),
        modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec)
            .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
        colors = if (tonal) ButtonDefaults.filledTonalButtonColors() else ButtonDefaults.buttonColors(),
        icon = icon?.let { { Icon(it, null, tint = if (tonal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimary) } },
        label = { Text(text, style = MaterialTheme.typography.labelMedium) }
    )
}

@Composable private fun RoundAction(
    icon: ImageVector, label: String, enabled: Boolean = true, tonal: Boolean = false, onClick: () -> Unit
) {
    Button(onClick = onClick, enabled = enabled, modifier = Modifier.size(52.dp),
        contentPadding = PaddingValues(0.dp),
        colors = if (tonal) ButtonDefaults.filledTonalButtonColors() else ButtonDefaults.buttonColors()
    ) { Icon(icon, label, modifier = Modifier.size(26.dp)) }
}

@Composable fun RecordingScreen(snapshot: SessionSnapshot, maximumHeartRate: Int, previewTime: String? = null) {
    val ambientManager = LocalAmbientModeManager.current
    val ambient = ambientManager?.currentAmbientMode is AmbientMode.Ambient
    val zone = HeartRateZones.zone(snapshot.heartRate, maximumHeartRate.takeIf { it > 0 })
    val colors = MaterialTheme.colorScheme
    ScreenScaffold {
        Box(Modifier.fillMaxSize().background(colors.background), contentAlignment = Alignment.Center) {
            if (!ambient) Canvas(Modifier.fillMaxSize().padding(6.dp)) {
                val diameter = minOf(size.width, size.height)
                val inset = 4.dp.toPx()
                val arcSize = Size(diameter - inset * 2, diameter - inset * 2)
                val topLeft = Offset((size.width - diameter) / 2 + inset, (size.height - diameter) / 2 + inset)
                repeat(5) { index ->
                    drawArc(
                        color = if (zone == index + 1) ZoneColors[index] else Color(0xFF393A35),
                        startAngle = 196f - index * 43f, sweepAngle = -36f, useCenter = false,
                        topLeft = topLeft, size = arcSize, style = Stroke(6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
            Row(Modifier.padding(horizontal = 34.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Metric("ritme", MetricFormat.pace(snapshot.speed), "min/km", Modifier.weight(1f), ambient)
                Metric("distancia", MetricFormat.distance(snapshot.distance), "km", Modifier.weight(1f), ambient)
            }
            if (snapshot.busy || snapshot.message != null) Text(
                snapshot.message ?: "espera…",
                Modifier.align(Alignment.BottomCenter).padding(horizontal = 42.dp, vertical = 34.dp),
                style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center
            )
        }
    }
}

@Composable private fun ActivityTimeText(snapshot: SessionSnapshot, maximumHeartRate: Int, previewTime: String? = null) {
    val context = LocalContext.current
    val ambientManager = LocalAmbientModeManager.current
    val ambient = ambientManager?.currentAmbientMode is AmbientMode.Ambient
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    ambientManager?.AmbientTickEffect { now = System.currentTimeMillis() }
    LaunchedEffect(ambient) {
        if (!ambient) while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }

    val time = previewTime ?: android.text.format.DateFormat
        .getTimeFormat(context)
        .format(java.util.Date(now))
    val zone = HeartRateZones.zone(
        snapshot.heartRate,
        maximumHeartRate.takeIf { it > 0 }
    )

    CurvedLayout(
        modifier = Modifier.fillMaxSize(),
        anchor = 270f,
        anchorType = AnchorType.Center
    ) {
        curvedRow {
            curvedText(
                        "zona ${zone ?: "—"} · " +
                        "$time · " +
                        "${snapshot.heartRate?.toInt() ?: "—"}",
                        color = lightAccents,
                        maxSweepAngle = 140f
            )
            curvedComposable {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = "Heart rate",
                    tint = zone5Color,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable private fun Metric(label: String, value: String, unit: String, modifier: Modifier, ambient: Boolean) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = if (ambient) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelMedium)
        Text(value, style = MaterialTheme.typography.displayMedium, maxLines = 1)
        Text(unit, style = MaterialTheme.typography.bodyMedium)
    }
}