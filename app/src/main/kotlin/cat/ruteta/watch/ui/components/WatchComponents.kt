package cat.ruteta.watch.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Hiking
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.AnchorType
import androidx.wear.compose.foundation.CurvedLayout
import androidx.wear.compose.foundation.curvedRow
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonDefaults
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.curvedText
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import cat.ruteta.watch.Sport
import cat.ruteta.watch.ui.theme.darkAccents
import cat.ruteta.watch.ui.theme.lightAccents

/** Mostra una llista de Wear OS amb els marges i l'estat de desplaçament del contenidor. */
@Composable
internal fun WatchList(content: TransformingLazyColumnScope.() -> Unit) {
    val state = rememberTransformingLazyColumnState()
    ScreenScaffold(scrollState = state) { padding ->
        TransformingLazyColumn(
            state = state, contentPadding = padding,
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content
        )
    }
}

/** Centra el títol sobre l'arc superior de les pantalles d'activitat. */
@Composable
internal fun CurvedActivityTitle(title: String) {
    CurvedLayout(
        modifier = Modifier.fillMaxSize(),
        anchor = 270f,
        anchorType = AnchorType.Center
    ) {
        curvedRow {
            curvedText(
                text = title,
                color = lightAccents,
                fontSize = 14.sp,
                maxSweepAngle = 140f,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Mostra un encapçalament centrat amb la tipografia del tema. */
@Composable
internal fun Heading(text: String) {
    Text(text, Modifier.fillMaxWidth().padding(vertical = 8.dp),
        style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
}

/** Mostra la icona de l'esport seguida del títol. */
@Composable
internal fun SportHeading(sport: Sport, title: String) {
    Column(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(if (sport == Sport.RUNNING) Icons.AutoMirrored.Filled.DirectionsRun else Icons.Default.Hiking,
            null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
        Heading(title)
    }
}

/**
 * Crea un botó de llista amb text i icona opcional. Aplica la transformació de Wear mentre es desplaça
 * i executa l'acció en tocar-lo.
 */
@Composable
internal fun TransformingLazyColumnItemScope.Action(
    text: String, icon: ImageVector? = null, enabled: Boolean = true,
    tonal: Boolean = false, onClick: () -> Unit
) {
    val transformationSpec = rememberTransformationSpec()
    Button(
        onClick = onClick, enabled = enabled,
        transformation = SurfaceTransformation(transformationSpec),
        modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec)
            .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
        colors = if (tonal) ButtonDefaults.filledTonalButtonColors() else ButtonDefaults.buttonColors(),
        icon = icon?.let { { Icon(it, null, tint = if (tonal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimary) } },
        label = { Text(text, style = MaterialTheme.typography.labelMedium) }
    )
}

/** Mostra el botó de retorn amb fletxa a la vora inferior de la pantalla. */
@Composable
internal fun ActivityBackButton(
    label: String = "enrere",
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val size = EdgeButtonSize.ExtraSmall
    EdgeButton(
        onClick = onClick,
        buttonSize = size,
        enabled = enabled,
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = darkAccents,
            contentColor = lightAccents
        )
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = label,
            modifier = Modifier.size(EdgeButtonDefaults.iconSizeFor(size))
        )
    }
}

/** Crea un botó circular amb una icona i una etiqueta accessible. */
@Composable
internal fun RoundAction(
    icon: ImageVector, label: String, enabled: Boolean = true, tonal: Boolean = false, onClick: () -> Unit
) {
    Button(onClick = onClick, enabled = enabled, modifier = Modifier.size(52.dp),
        contentPadding = PaddingValues(0.dp),
        colors = if (tonal) ButtonDefaults.filledTonalButtonColors() else ButtonDefaults.buttonColors()
    ) { Icon(icon, label, modifier = Modifier.size(26.dp)) }
}
