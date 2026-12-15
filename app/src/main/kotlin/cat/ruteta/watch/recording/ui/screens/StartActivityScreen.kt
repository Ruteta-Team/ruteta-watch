package cat.ruteta.watch.recording.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TimeTextDefaults
import cat.ruteta.watch.recording.Sport
import cat.ruteta.watch.ui.components.ActivityBackButton
import cat.ruteta.watch.ui.components.ActivityPlayButton
import cat.ruteta.watch.ui.components.CurvedActivityTitle
import cat.ruteta.watch.ui.components.Heading
import cat.ruteta.watch.ui.theme.lightAccents

/** Mostra el títol de preparació a la capçalera corba. */
@Composable
internal fun StartTimeText(title: String = "nova activitat") {
    val time = TimeTextDefaults
        .rememberTimeSource(TimeTextDefaults.timeFormat())
        .currentTime()

    CurvedActivityTitle("$title · $time")
}

/** Mostra l'opció d'iniciar l'exercici i l'accés a la ubicació quan hi ha un error. */
@Composable
internal fun StartActivityScreen(
    busy: Boolean,
    message: String?,
    showLocationSettings: Boolean,
    onStart: () -> Unit,
    onLocationSettings: () -> Unit,
    onBack: () -> Unit,
    sport: Sport
) {
    val sportIcon = when (sport) {
        Sport.RUNNING -> Icons.AutoMirrored.Filled.DirectionsRun
        Sport.HIKING -> Icons.AutoMirrored.Filled.DirectionsWalk
        Sport.CYCLING -> Icons.AutoMirrored.Filled.DirectionsBike
    }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
            val scrollState = rememberScrollState()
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
                    ActivityPlayButton(
                        label = if (busy) "iniciant…" else "inicia ara",
                        enabled = !busy,
                        onClick = onStart
                    )
                    message?.let { Heading(it) }
                    if (showLocationSettings) {
                        Button(
                            onClick = onLocationSettings,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.filledTonalButtonColors(),
                            icon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                            label = { Text("ubicació", style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
            }
        }

        ActivityBackButton(enabled = !busy, onClick = onBack)
    }
}
