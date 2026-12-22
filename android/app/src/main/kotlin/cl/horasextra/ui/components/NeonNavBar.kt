package cl.horasextra.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.horasextra.ui.theme.Neon
import cl.horasextra.ui.theme.neuRaised

enum class Tab(val label: String, val icon: ImageVector) {
    Hoy("Hoy", NeonIcons.Clock),
    Historial("Historial", NeonIcons.History),
    Reporte("Reporte", NeonIcons.Report),
    Ajustes("Ajustes", NeonIcons.Settings),
}

/** Barra inferior flotante en relieve con las 4 pestañas. */
@Composable
fun NeonNavBar(selected: Tab, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .navigationBarsPadding()
            .padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
            .fillMaxWidth()
            .neuRaised(radius = 26.dp)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        Tab.entries.forEach { tab ->
            val on = tab == selected
            val color = if (on) Neon.OrangeSoft else Neon.Muted
            Column(
                Modifier
                    .weight(1f)
                    .height(56.dp)
                    .selectable(selected = on, onClick = { onSelect(tab) }, role = Role.Tab),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(tab.icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
                Text(tab.label, fontSize = 11.sp, color = color)
            }
        }
    }
}
