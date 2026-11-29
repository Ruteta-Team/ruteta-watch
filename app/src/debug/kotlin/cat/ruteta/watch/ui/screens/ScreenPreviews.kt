package cat.ruteta.watch.ui.screens

import androidx.compose.runtime.Composable
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import cat.ruteta.watch.SessionPhase
import cat.ruteta.watch.SessionSnapshot
import cat.ruteta.watch.Sport
import cat.ruteta.watch.WatchTheme

/** Aplica el tema i la bastida de l'aplicació a una previsualització sense cap sessió en curs. */
@Composable
private fun ScreenPreview(content: @Composable () -> Unit) {
    WatchTheme {
        AppScaffold(timeText = {}) { content() }
    }
}

/** Previsualitza el selector d'esport amb accions de mostra. */
@WearPreviewDevices
@Composable
private fun SportSelectionPreview() = ScreenPreview {
    SportSelectionScreen(onSportSelected = {}, onHeartRateSettings = {})
}

/** Previsualitza el botó d'inici quan el rellotge està preparat. */
@WearPreviewDevices
@Composable
private fun StartActivityPreview() = ScreenPreview {
    StartActivityScreen(false, null, false, onStart = {}, onLocationSettings = {}, onBack = {})
}

/** Previsualitza les mètriques i la capçalera amb dades fictícies. */
@WearPreviewDevices
@Composable
private fun RecordingPreview() {
    val session = SessionSnapshot(
        phase = SessionPhase.ACTIVE,
        heartRate = 145.0,
        speed = 2.9,
        distance = 1800.0
    )
    WatchTheme {
        AppScaffold(timeText = { ActivityTimeText(session, 190, previewTime = "10:09") }) {
            RecordingScreen(session, 190)
        }
    }
}

/** Previsualitza les accions disponibles quan l'exercici és en pausa. */
@WearPreviewDevices
@Composable
private fun PausedActivityPreview() = ScreenPreview {
    PausedActivityScreen(Sport.RUNNING, false, null, onFinish = {}, onResume = {})
}

/** Previsualitza la pantalla de confirmació de finalització. */
@WearPreviewDevices
@Composable
private fun FinishActivityPreview() = ScreenPreview {
    FinishActivityScreen(Sport.RUNNING, false, null, onReturnToPause = {}, onConfirm = {}, onResume = {})
}

/** Previsualitza el missatge de finalització. */
@WearPreviewDevices
@Composable
private fun CompletedActivityPreview() = ScreenPreview {
    CompletedActivityScreen(message = null, onDone = {})
}

/** Previsualitza l'ajust de la freqüència màxima amb un valor de mostra. */
@WearPreviewDevices
@Composable
private fun MaximumHeartRatePreview() = ScreenPreview {
    MaximumHeartRateScreen(190, onDecrease = {}, onIncrease = {}, onSave = {})
}

/** Previsualitza la pantalla abans de demanar els permisos. */
@WearPreviewDevices
@Composable
private fun ExercisePermissionsPreview() = ScreenPreview {
    ExercisePermissionsScreen(message = null, onRequestPermissions = {}, onOpenSettings = {}, onBack = {})
}
