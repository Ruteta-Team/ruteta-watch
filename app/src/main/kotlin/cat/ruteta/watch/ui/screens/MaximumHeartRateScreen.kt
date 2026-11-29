package cat.ruteta.watch.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cat.ruteta.watch.ui.components.Action
import cat.ruteta.watch.ui.components.Heading
import cat.ruteta.watch.ui.components.RoundAction
import cat.ruteta.watch.ui.components.WatchList

/** Permet ajustar la freqüència cardíaca màxima entre 80 i 240 bpm i confirmar el valor. */
@Composable
internal fun MaximumHeartRateScreen(
    value: Int,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    onSave: () -> Unit
) {
    WatchList {
        item { Heading("freqüència cardíaca màxima") }
        item { Heading("$value bpm") }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                RoundAction(
                    Icons.Default.Remove, "reduir màxim", enabled = value > 80, tonal = true, onClick = onDecrease
                )
                Spacer(Modifier.width(6.dp))
                RoundAction(
                    Icons.Default.Add, "augmentar màxim", enabled = value < 240, tonal = true, onClick = onIncrease
                )
            }
        }
        item { Heading("Tria el teu valor. Zones: 60 · 70 · 80 · 90%.") }
        item { Action("desar", Icons.Default.Check, onClick = onSave) }
    }
}
