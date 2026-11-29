package cat.ruteta.watch.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import cat.ruteta.watch.ui.components.Action
import cat.ruteta.watch.ui.components.Heading
import cat.ruteta.watch.ui.components.WatchList

/** Mostra el resultat després que el servei confirmi el final de l'activitat. */
@Composable
internal fun CompletedActivityScreen(message: String?, onDone: () -> Unit) {
    WatchList {
        item {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.FavoriteBorder, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(10.dp))
                Heading("activitat finalitzada")
            }
        }
        message?.let { item { Heading(it) } }
        item { Action("fet", Icons.Default.Check, onClick = onDone) }
    }
}
