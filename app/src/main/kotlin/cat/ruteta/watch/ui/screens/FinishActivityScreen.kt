package cat.ruteta.watch.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cat.ruteta.watch.Sport
import cat.ruteta.watch.ui.components.Action
import cat.ruteta.watch.ui.components.Heading
import cat.ruteta.watch.ui.components.RoundAction
import cat.ruteta.watch.ui.components.SportHeading
import cat.ruteta.watch.ui.components.WatchList

/** Mostra la confirmació de finalització i les alternatives per continuar en pausa o reprendre. */
@Composable
internal fun FinishActivityScreen(
    sport: Sport,
    busy: Boolean,
    message: String?,
    onReturnToPause: () -> Unit,
    onConfirm: () -> Unit,
    onResume: () -> Unit
) {
    WatchList {
        item { SportHeading(sport, "finalitzar activitat?") }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                RoundAction(Icons.Default.Pause, "pausa", enabled = !busy, tonal = true, onClick = onReturnToPause)
                Spacer(Modifier.width(6.dp))
                RoundAction(Icons.Default.Check, "confirmar finalització", enabled = !busy, onClick = onConfirm)
            }
        }
        item {
            Action("reprendre", Icons.Default.PlayArrow, enabled = !busy, onClick = onResume)
        }
        message?.let { item { Heading(it) } }
    }
}
