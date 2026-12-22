package cl.horasextra.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.horasextra.core.Schedule
import cl.horasextra.ui.components.NeonButton
import cl.horasextra.ui.components.NeonIcons
import cl.horasextra.ui.components.ScheduleEditor
import cl.horasextra.ui.theme.Neon

/** Configuración inicial: se muestra la primera vez que se abre la app. */
@Composable
fun OnboardingScreen(initial: Schedule, onFinish: (Schedule) -> Unit) {
    var draft by remember { mutableStateOf(initial) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Configuración inicial", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Neon.Text)
        Text(
            "Indica tu horario habitual para cada día. Desmarca los días que no trabajas.",
            fontSize = 14.sp,
            color = Neon.Muted,
        )
        ScheduleEditor(schedule = draft, onChange = { draft = it })
        NeonButton(
            "Comenzar a registrar",
            onClick = { onFinish(draft) },
            icon = NeonIcons.In,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
