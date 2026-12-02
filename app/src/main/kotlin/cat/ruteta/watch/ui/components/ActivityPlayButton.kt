package cat.ruteta.watch.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.FilledIconButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButtonDefaults

/** Mostra el botó de reproducció compartit per iniciar o reprendre una activitat. */
@Composable
internal fun ActivityPlayButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    ActivityPrimaryButton(Icons.Default.PlayArrow, label, enabled, onClick)
}

/** Mostra l'acció principal de la pantalla amb una icona i la forma expressiva de Material. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ActivityPrimaryButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    FilledIconButton(
        onClick = onClick,
        modifier = Modifier.size(88.dp),
        enabled = enabled,
        shapes = IconButtonDefaults.shapes(shape = MaterialShapes.Cookie7Sided.toShape())
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(40.dp)
        )
    }
}
