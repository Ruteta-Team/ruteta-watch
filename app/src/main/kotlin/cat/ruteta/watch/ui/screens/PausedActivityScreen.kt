package cat.ruteta.watch.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cat.ruteta.watch.Sport
import cat.ruteta.watch.ui.components.Heading
import cat.ruteta.watch.ui.components.RoundAction
import cat.ruteta.watch.ui.components.SportHeading
import cat.ruteta.watch.ui.components.WatchList

/** Mostra les opcions de reprendre l'exercici o obrir la confirmació de finalització. */
@Composable
internal fun PausedActivityScreen(
    sport: Sport,
    busy: Boolean,
    message: String?,
    onFinish: () -> Unit,
    onResume: () -> Unit
) {
    WatchList {
        item { SportHeading(sport, "activitat pausada") }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                RoundAction(Icons.Default.Stop, "finalitzar", enabled = !busy, tonal = true, onClick = onFinish)
                Spacer(Modifier.width(6.dp))
                RoundAction(Icons.Default.PlayArrow, "reprendre", enabled = !busy, onClick = onResume)
            }
        }
        message?.let { item { Heading(it) } }
    }
}
