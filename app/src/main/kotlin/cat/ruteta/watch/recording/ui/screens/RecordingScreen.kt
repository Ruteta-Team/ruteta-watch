package cat.ruteta.watch.recording.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.AmbientMode
import androidx.wear.compose.foundation.AmbientTickEffect
import androidx.wear.compose.foundation.AnchorType
import androidx.wear.compose.foundation.CurvedLayout
import androidx.wear.compose.foundation.LocalAmbientModeManager
import androidx.wear.compose.foundation.curvedComposable
import androidx.wear.compose.foundation.curvedRow
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.curvedText
import cat.ruteta.watch.recording.SessionSnapshot
import cat.ruteta.watch.recording.Sport
import cat.ruteta.watch.recording.metrics.HeartRateZones
import cat.ruteta.watch.recording.metrics.MetricFormat
import cat.ruteta.watch.ui.theme.lightAccents
import cat.ruteta.watch.ui.theme.zone1Color
import cat.ruteta.watch.ui.theme.zone2Color
import cat.ruteta.watch.ui.theme.zone3Color
import cat.ruteta.watch.ui.theme.zone4Color
import cat.ruteta.watch.ui.theme.zone5Color
import kotlinx.coroutines.delay

private val ZoneColors = listOf(
    zone1Color, zone2Color, zone3Color, zone4Color, zone5Color
)

/**
 * Mostra el ritme o la velocitat, la distància i dibuixa l'anell de zones.
 */
@Composable
internal fun RecordingScreen(snapshot: SessionSnapshot, maximumHeartRate: Int) {
    val ambientManager = LocalAmbientModeManager.current
    val ambient = ambientManager?.currentAmbientMode is AmbientMode.Ambient
    val zone = HeartRateZones.zone(snapshot.heartRate, maximumHeartRate.takeIf { it > 0 })
    val colors = MaterialTheme.colorScheme
    ScreenScaffold {
        Box(Modifier.fillMaxSize().background(colors.background), contentAlignment = Alignment.Center) {
            if (!ambient) Canvas(Modifier.fillMaxSize().padding(6.dp)) {
                val diameter = minOf(size.width, size.height)
                val inset = 4.dp.toPx()
                val arcSize = Size(diameter - inset * 2, diameter - inset * 2)
                val topLeft = Offset((size.width - diameter) / 2 + inset, (size.height - diameter) / 2 + inset)
                repeat(5) { index ->
                    drawArc(
                        color = if (zone == index + 1) ZoneColors[index] else Color(0xFF393A35),
                        startAngle = 196f - index * 43f, sweepAngle = -36f, useCenter = false,
                        topLeft = topLeft, size = arcSize, style = Stroke(6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
            Row(Modifier.padding(horizontal = 34.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                if (snapshot.sport == Sport.CYCLING) {
                    Metric("velocitat", MetricFormat.speed(snapshot.speed), "km/h", Modifier.weight(1f), ambient)
                } else {
                    Metric("ritme", MetricFormat.pace(snapshot.speed), "min/km", Modifier.weight(1f), ambient)
                }
                Metric("distancia", MetricFormat.distance(snapshot.distance), "km", Modifier.weight(1f), ambient)
            }
            if (snapshot.busy || snapshot.message != null) Text(
                snapshot.message ?: "espera…",
                Modifier.align(Alignment.BottomCenter).padding(horizontal = 42.dp, vertical = 34.dp),
                style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Dibuixa la capçalera corba amb l'hora, la zona i les pulsacions. Actualitza l'hora cada segon en
 * mode interactiu i amb els avisos del mode ambient.
 */
@Composable
internal fun ActivityTimeText(snapshot: SessionSnapshot, maximumHeartRate: Int, previewTime: String? = null) {
    val context = LocalContext.current
    val ambientManager = LocalAmbientModeManager.current
    val ambient = ambientManager?.currentAmbientMode is AmbientMode.Ambient
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    ambientManager?.AmbientTickEffect { now = System.currentTimeMillis() }
    LaunchedEffect(ambient, previewTime) {
        if (!ambient && previewTime == null) while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }

    val time = previewTime ?: android.text.format.DateFormat
        .getTimeFormat(context)
        .format(java.util.Date(now))
    val zone = HeartRateZones.zone(
        snapshot.heartRate,
        maximumHeartRate.takeIf { it > 0 }
    )

    CurvedLayout(
        modifier = Modifier.fillMaxSize(),
        anchor = 270f,
        anchorType = AnchorType.Center
    ) {
        curvedRow {
            curvedText(
                "zona ${zone ?: "—"} · $time · ${snapshot.heartRate?.toInt() ?: "—"}",
                color = lightAccents,
                maxSweepAngle = 140f
            )
            curvedComposable {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = "Heart rate",
                    tint = zone5Color,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

/**
 * Mostra l'etiqueta, el valor i la unitat d'una mètrica.
 */
@Composable
private fun Metric(label: String, value: String, unit: String, modifier: Modifier, ambient: Boolean) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = if (ambient) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelMedium)
        Text(value, style = MaterialTheme.typography.displayMedium, maxLines = 1)
        Text(unit, style = MaterialTheme.typography.bodyMedium)
    }
}
