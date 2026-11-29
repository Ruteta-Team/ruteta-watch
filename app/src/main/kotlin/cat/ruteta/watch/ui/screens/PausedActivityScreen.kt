package cat.ruteta.watch.ui.screens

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
import androidx.compose.material.icons.filled.Hiking
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.AnchorType
import androidx.wear.compose.foundation.CurvedLayout
import androidx.wear.compose.foundation.curvedRow
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.curvedText
import cat.ruteta.watch.Sport
import cat.ruteta.watch.ui.components.ActivityPlayButton
import cat.ruteta.watch.ui.components.Heading
import cat.ruteta.watch.ui.theme.darkAccents
import cat.ruteta.watch.ui.theme.lightAccents

/** Mostra el títol de pausa a la capçalera corba. */
@Composable
internal fun PausedTimeText(title: String = "activitat pausada") {
    CurvedLayout(
        modifier = Modifier.fillMaxSize(),
        anchor = 270f,
        anchorType = AnchorType.Center
    ) {
        curvedRow {
            curvedText(title, color = lightAccents, maxSweepAngle = 140f)
        }
    }
}

/** Mostra el botó per reprendre l'activitat i l'accés a la confirmació de finalització. */
@Composable
internal fun PausedActivityScreen(
    busy: Boolean,
    message: String?,
    onFinish: () -> Unit,
    onResume: () -> Unit,
    sport: Sport
) {
    val sportIcon = when (sport) {
        Sport.RUNNING -> Icons.AutoMirrored.Filled.DirectionsRun
        Sport.HIKING -> Icons.Default.Hiking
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
                    ActivityPlayButton(label = "reprendre", enabled = !busy, onClick = onResume)
                    message?.let { Heading(it) }
                }
            }
        }

        val size = EdgeButtonSize.ExtraSmall
        EdgeButton(
            onClick = onFinish,
            buttonSize = size,
            enabled = !busy,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = darkAccents,
                contentColor = lightAccents
            )
        ) {
            Text("finalitza")
        }
    }
}
