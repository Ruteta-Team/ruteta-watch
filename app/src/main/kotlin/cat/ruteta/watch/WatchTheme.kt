package cat.ruteta.watch

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Typography
import cat.ruteta.watch.ui.theme.darkAccents
import cat.ruteta.watch.ui.theme.darkPurple
import cat.ruteta.watch.ui.theme.lightAccents
import cat.ruteta.watch.ui.theme.lightPurple

private val WatchColors = ColorScheme(
    primary = lightPurple, onPrimary = lightAccents,
    primaryContainer = darkPurple, onPrimaryContainer = lightAccents,
    background = Color.Black, onBackground = lightAccents,
    surfaceContainer = darkAccents, onSurface = lightAccents,
    onSurfaceVariant = lightAccents
)

/** Aplica a la interfície el tema Wear Material 3 amb la paleta i la tipografia de Ruteta. */
@Composable
fun WatchTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = WatchColors,
        typography = Typography(
            bodyMedium = TextStyle(fontSize = 14.sp),
            labelMedium = TextStyle(fontSize = 14.sp),
            titleMedium = TextStyle(fontSize = 16.sp),
            displayMedium = TextStyle(fontSize = 30.sp)
        ),
        content = content
    )
}
