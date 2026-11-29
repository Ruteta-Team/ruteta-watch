package cat.ruteta.watch.ui.theme

import androidx.compose.runtime.Composable
import cat.ruteta.watch.WatchTheme

/**
 * Delega en [WatchTheme] perquè els components que utilitzen aquesta entrada comparteixin el tema del
 * rellotge.
 */
@Composable
fun RutetaTheme(content: @Composable () -> Unit) = WatchTheme(content)
