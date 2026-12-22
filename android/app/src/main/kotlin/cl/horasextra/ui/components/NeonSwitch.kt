package cl.horasextra.ui.components

import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import cl.horasextra.ui.theme.Neon

/** Interruptor con el naranja neón cuando está activo. */
@Composable
fun NeonSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Neon.Text,
            checkedTrackColor = Neon.Orange,
            checkedBorderColor = Neon.Orange,
            uncheckedThumbColor = Neon.Muted,
            uncheckedTrackColor = Neon.Track,
            uncheckedBorderColor = Neon.Track,
        ),
        modifier = modifier.semantics { contentDescription = label },
    )
}
