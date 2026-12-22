package cl.horasextra.ui.screens

import androidx.activity.compose.BackHandler
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Switch
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import cl.horasextra.core.Reminders
import cl.horasextra.ui.ReminderUiState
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
    reminder: ReminderUiState,
    onReminderChange: (enabled: Boolean, delayMinutes: Int) -> Unit,
    onNotificationsDenied: () -> Unit,
) {
    var draft by remember(schedule) { mutableStateOf(schedule) }
    BackHandler(onBack = onBack)

    // Android 13+ pide permiso para mostrar notificaciones; se pregunta al activar el recordatorio.
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onReminderChange(true, reminder.delayMinutes) else onNotificationsDenied()
    }
    val context = LocalContext.current
    val enableReminder = {
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onReminderChange(true, reminder.delayMinutes)
        }
    }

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
                ReminderSection(
                    reminder = reminder,
                    onToggle = { on -> if (on) enableReminder() else onReminderChange(false, reminder.delayMinutes) },
                    onDelay = { minutes -> onReminderChange(true, minutes) },
                )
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

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun ReminderSection(
    reminder: ReminderUiState,
    onToggle: (Boolean) -> Unit,
    onDelay: (Int) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = HxColors.CreamPanel),
        border = BorderStroke(1.dp, HxColors.CreamBorder),
        modifier = Modifier.padding(top = 28.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Recordatorio de salida", fontWeight = FontWeight.SemiBold)
                    Text(
                        "Te aviso si pasó tu hora de salida y no la has marcado.",
                        color = HxColors.BrownMuted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Switch(checked = reminder.enabled, onCheckedChange = onToggle)
            }
            if (reminder.enabled) {
                Text(
                    "¿Cuándo?",
                    color = HxColors.BrownMuted,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Reminders.DELAY_OPTIONS.forEach { minutes ->
                        FilterChip(
                            selected = reminder.delayMinutes == minutes,
                            onClick = { onDelay(minutes) },
                            label = { Text(Reminders.delayLabel(minutes)) },
                        )
                    }
                }
            }
        }
    }
}
