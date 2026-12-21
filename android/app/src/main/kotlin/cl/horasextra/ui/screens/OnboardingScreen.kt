package cl.horasextra.ui.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.horasextra.core.Schedule
import cl.horasextra.ui.components.ScheduleEditor
import cl.horasextra.ui.theme.HxColors

/** Configuración inicial: se muestra la primera vez que se abre la app. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(initial: Schedule, onFinish: (Schedule) -> Unit) {
    var draft by remember { mutableStateOf(initial) }

    Scaffold(
        containerColor = HxColors.CreamBg,
        topBar = {
            TopAppBar(
                title = { Text("Configuración inicial", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = HxColors.CreamBg),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        ) {
            item {
                Text(
                    "Indica tu horario habitual para cada día. Desmarca los días que no trabajas.",
                    color = HxColors.BrownMuted,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
            item { ScheduleEditor(schedule = draft, onChange = { draft = it }) }
            item {
                Button(
                    onClick = { onFinish(draft) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                ) { Text("Comenzar a registrar") }
            }
        }
    }
}
