package cat.ruteta.watch.recording.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Hiking
import androidx.compose.runtime.Composable
import androidx.wear.compose.material3.TimeTextDefaults
import cat.ruteta.watch.recording.Sport
import cat.ruteta.watch.ui.components.Action
import cat.ruteta.watch.ui.components.CurvedActivityTitle
import cat.ruteta.watch.ui.components.WatchList

@Composable
internal fun SelectTimeText(title: String = "ruteta") {
    val time = TimeTextDefaults
        .rememberTimeSource(TimeTextDefaults.timeFormat())
        .currentTime()

    CurvedActivityTitle("$title · $time")
}

/** Mostra els esports disponibles per iniciar una activitat. */
@Composable
internal fun SportSelectionScreen(onSportSelected: (Sport) -> Unit) {
    WatchList {
        item {
            Action("córrer", Icons.AutoMirrored.Filled.DirectionsRun, tonal = true) {
                onSportSelected(Sport.RUNNING)
            }
        }
        item {
            Action("caminar", Icons.AutoMirrored.Filled.DirectionsWalk, tonal = true) {
                onSportSelected(Sport.HIKING)
            }
        }
        item {
            Action("ciclisme", Icons.AutoMirrored.Filled.DirectionsBike, tonal = true) {
                onSportSelected(Sport.CYCLING)
            }
        }
    }
}
