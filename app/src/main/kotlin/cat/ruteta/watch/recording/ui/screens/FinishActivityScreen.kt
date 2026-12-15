package cat.ruteta.watch.recording.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.Dialog
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.TimeTextDefaults
import cat.ruteta.watch.recording.Sport
import cat.ruteta.watch.ui.components.ActivityBackButton
import cat.ruteta.watch.ui.components.ActivityPrimaryButton
import cat.ruteta.watch.ui.components.CurvedActivityTitle
import cat.ruteta.watch.ui.theme.lightAccents

/** Demana confirmació abans d'acabar l'activitat. Tancar el diàleg manté la pausa. */
@Composable
internal fun FinishActivityDialog(
    visible: Boolean,
    sport: Sport,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(visible = visible, onDismissRequest = onDismiss) {
        FinishActivityDialogContent(sport = sport, onDismiss = onDismiss, onConfirm = onConfirm)
    }
}

/** Mostra la icona de l'esport, la confirmació al centre i la cancel·lació a la vora inferior. */
@Composable
internal fun FinishActivityDialogContent(
    sport: Sport,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val sportIcon = when (sport) {
        Sport.RUNNING -> Icons.AutoMirrored.Filled.DirectionsRun
        Sport.HIKING -> Icons.AutoMirrored.Filled.DirectionsWalk
        Sport.CYCLING -> Icons.AutoMirrored.Filled.DirectionsBike
    }
    val scrollState = rememberScrollState()
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                ScreenScaffold(scrollState = scrollState) { padding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(padding)
                            .padding(horizontal = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(sportIcon, contentDescription = null, tint = lightAccents, modifier = Modifier.size(28.dp))
                        ActivityPrimaryButton(
                            icon = Icons.Default.FavoriteBorder,
                            label = "finalitza",
                            onClick = onConfirm
                        )
                    }
                }
            }
            ActivityBackButton(label = "cancel·la", onClick = onDismiss)
        }
        //es timetext va al final pq això se pinta damunt de s'altra pantalla, es overlay
        val time = TimeTextDefaults
            .rememberTimeSource(TimeTextDefaults.timeFormat())
            .currentTime()

        CurvedActivityTitle("activitat finalitzada · $time")    }
}
