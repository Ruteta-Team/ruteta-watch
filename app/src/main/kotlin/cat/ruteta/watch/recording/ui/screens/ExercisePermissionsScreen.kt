package cat.ruteta.watch.recording.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import cat.ruteta.watch.ui.components.Action
import cat.ruteta.watch.ui.components.Heading
import cat.ruteta.watch.ui.components.WatchList

/** Explica els permisos necessaris i dona accés als ajustos si s'han denegat. */
@Composable
internal fun ExercisePermissionsScreen(
    message: String?,
    onRequestPermissions: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit
) {
    WatchList {
        item { Heading(message ?: "Ruteta necessita GPS i freqüència cardíaca per mostrar distància, ritme, velocitat i zones.") }
        item { Action("permetre", Icons.Default.Check, onClick = onRequestPermissions) }
        if (message != null) {
            item { Action("ajustos", Icons.Default.Settings, tonal = true, onClick = onOpenSettings) }
        }
        item { Action("enrere", Icons.AutoMirrored.Filled.ArrowBack, tonal = true, onClick = onBack) }
    }
}
