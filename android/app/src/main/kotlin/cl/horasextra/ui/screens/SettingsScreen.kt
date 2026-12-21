package cl.horasextra.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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

/** Pantalla "Configuración": editar horario y borrar historial. Volver sin guardar descarta los cambios. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    schedule: Schedule,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onSave: (Schedule) -> Unit,
    onClearHistory: () -> Unit,
) {
    var draft by remember(schedule) { mutableStateOf(schedule) }
    BackHandler(onBack = onBack)

    Scaffold(
        containerColor = HxColors.CreamBg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Configuración", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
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
                    "Horario laboral por día",
                    color = HxColors.BrownMuted,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
            item { ScheduleEditor(schedule = draft, onChange = { draft = it }) }
            item {
                Button(
                    onClick = { onSave(draft) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp),
                ) { Text("Guardar cambios") }
            }
            item {
                OutlinedButton(
                    onClick = onClearHistory,
                    border = BorderStroke(1.dp, HxColors.Danger),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = HxColors.Danger),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 32.dp, bottom = 20.dp),
                ) { Text("Borrar historial de registros") }
            }
        }
    }
}
