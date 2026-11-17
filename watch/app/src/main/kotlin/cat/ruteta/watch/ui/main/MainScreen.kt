package cat.ruteta.watch.ui.main

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.activity.compose.LocalActivity
import androidx.navigation3.runtime.NavKey
import androidx.wear.compose.material3.Text
import cat.ruteta.watch.MainActivity
import cat.ruteta.watch.RutetaApp

/** Entry retained for the generated navigation host; the activity uses RutetaApp directly. */
@Composable
fun MainScreen(onItemClick: (NavKey) -> Unit, modifier: Modifier = Modifier) {
    RutetaApp(LocalActivity.current as MainActivity)
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text("Hello $name !", modifier = modifier)
}
