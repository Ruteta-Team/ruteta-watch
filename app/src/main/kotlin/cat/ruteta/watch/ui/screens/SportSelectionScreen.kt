package cat.ruteta.watch.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Hiking
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import cat.ruteta.watch.Sport
import cat.ruteta.watch.ui.components.Action
import cat.ruteta.watch.ui.components.WatchList

/** Mostra els esports disponibles i l'accés als ajustos de freqüència cardíaca. */
@Composable
internal fun SportSelectionScreen(onSportSelected: (Sport) -> Unit, onHeartRateSettings: () -> Unit) {
    WatchList {
        item {
            Text(
                text = "nova activitat",
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }
        item {
            Action("córrer", Icons.AutoMirrored.Filled.DirectionsRun, tonal = true) {
                onSportSelected(Sport.RUNNING)
            }
        }
        item {
            Action("excursió", Icons.Default.Hiking, tonal = true) {
                onSportSelected(Sport.HIKING)
            }
        }
        item {
            Action("configuració FC", Icons.Default.FavoriteBorder, tonal = true, onClick = onHeartRateSettings)
        }
    }
}
