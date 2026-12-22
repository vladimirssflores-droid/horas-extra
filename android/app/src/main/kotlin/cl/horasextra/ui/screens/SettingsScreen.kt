package cl.horasextra.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import cl.horasextra.core.Reminders
import cl.horasextra.core.Schedule
import cl.horasextra.ui.ReminderUiState
import cl.horasextra.ui.components.NeonButton
import cl.horasextra.ui.components.NeonSwitch
import cl.horasextra.ui.components.NeuPill
import cl.horasextra.ui.components.ScheduleEditor
import cl.horasextra.ui.theme.Neon
import cl.horasextra.ui.theme.neuRaised

/** Pestaña Ajustes: horario por día, recordatorio de salida y borrar historial. */
@Composable
fun SettingsScreen(
    schedule: Schedule,
    onSave: (Schedule) -> Unit,
    onClearHistory: () -> Unit,
    reminder: ReminderUiState,
    onReminderChange: (enabled: Boolean, delayMinutes: Int) -> Unit,
    onNotificationsDenied: () -> Unit,
) {
    var draft by remember(schedule) { mutableStateOf(schedule) }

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

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Ajustes", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Neon.Text, modifier = Modifier.padding(start = 4.dp))
        ScheduleEditor(schedule = draft, onChange = { draft = it })
        NeonButton(
            "Guardar horario",
            onClick = { onSave(draft) },
            modifier = Modifier.fillMaxWidth(),
            height = 52.dp,
        )
        ReminderSection(
            reminder = reminder,
            onToggle = { on -> if (on) enableReminder() else onReminderChange(false, reminder.delayMinutes) },
            onDelay = { minutes -> onReminderChange(true, minutes) },
        )
        OutlinedButton(
            onClick = onClearHistory,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Neon.Danger),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Neon.Danger),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) { Text("Borrar historial de registros") }
        Spacer(Modifier.height(90.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderSection(
    reminder: ReminderUiState,
    onToggle: (Boolean) -> Unit,
    onDelay: (Int) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .neuRaised()
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Recordatorio de salida", fontWeight = FontWeight.Bold, color = Neon.Text)
                Text("Si pasó tu hora y no marcaste", fontSize = 12.sp, color = Neon.Muted)
            }
            NeonSwitch(checked = reminder.enabled, onCheckedChange = onToggle, label = "Recordatorio de salida")
        }
        if (reminder.enabled) {
            FlowRow(
                Modifier.padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Reminders.DELAY_OPTIONS.forEach { minutes ->
                    val on = reminder.delayMinutes == minutes
                    NeuPill(
                        onClick = { onDelay(minutes) },
                        glow = if (on) Neon.Orange else null,
                    ) {
                        Text(
                            Reminders.delayLabel(minutes),
                            fontSize = 13.sp,
                            color = if (on) Neon.TextBright else Neon.Text,
                            fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }
            }
        }
    }
}
