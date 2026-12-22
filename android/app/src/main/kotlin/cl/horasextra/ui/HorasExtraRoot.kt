package cl.horasextra.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.horasextra.MainActivity
import cl.horasextra.core.ReportPeriod
import cl.horasextra.core.WorkRecord
import cl.horasextra.ui.components.PastDatePickerDialog
import cl.horasextra.ui.components.ReportRangePickerDialog
import cl.horasextra.ui.screens.ReportPeriodDialog
import cl.horasextra.ui.screens.EditRecordDialog
import cl.horasextra.ui.screens.HomeScreen
import cl.horasextra.ui.screens.OnboardingScreen
import cl.horasextra.ui.screens.SettingsScreen
import kotlinx.coroutines.launch
import java.time.LocalDate

private enum class Screen { Home, Settings }

/** Raíz de la interfaz: decide qué pantalla mostrar (como showView() en la app web). */
@Composable
fun HorasExtraRoot(
    onShare: (Uri) -> Unit,
    vm: HorasViewModel = viewModel(factory = HorasViewModel.Factory),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val pendingConfirm by vm.confirm.collectAsStateWithLifecycle()
    val reportAction by vm.reportAction.collectAsStateWithLifecycle()
    val reminder by vm.reminder.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var screen by rememberSaveable { mutableStateOf(Screen.Home) }
    var editingDate by rememberSaveable { mutableStateOf<String?>(null) }
    var addingDay by rememberSaveable { mutableStateOf(false) }
    var editingIsNew by rememberSaveable { mutableStateOf(false) }
    var pickingRangeFor by rememberSaveable { mutableStateOf<ReportAction?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refreshToday() }

    LaunchedEffect(Unit) {
        vm.messages.collect { snackbar.showSnackbar(it) }
    }

    // Selector "Guardar como" de Android: el usuario elige la carpeta (por defecto, Descargas).
    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(MainActivity.XLSX_MIME),
    ) { uri -> if (uri != null) vm.saveReportTo(uri) }

    // Se ejecuta cuando ya se eligió el período del reporte.
    fun runReport(action: ReportAction, period: ReportPeriod) {
        if (!vm.choosePeriod(period)) return
        when (action) {
            ReportAction.Save -> saveLauncher.launch(vm.reportFileName())
            ReportAction.Share -> scope.launch {
                val uri = vm.buildReportForSharing(context)
                if (uri != null) onShare(uri) else vm.shareFailed()
            }
        }
    }

    when {
        state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }

        !state.onboarded -> OnboardingScreen(initial = state.schedule, onFinish = { vm.finishOnboarding(it) })

        screen == Screen.Settings -> SettingsScreen(
            schedule = state.schedule,
            snackbarHostState = snackbar,
            onBack = { screen = Screen.Home },
            onSave = { vm.saveSettings(it); screen = Screen.Home },
            onClearHistory = { vm.onClearHistoryClick() },
            reminder = reminder,
            onReminderChange = { enabled, delay -> vm.setReminder(enabled, delay) },
            onNotificationsDenied = { vm.notificationsDenied() },
        )

        else -> HomeScreen(
            state = state,
            snackbarHostState = snackbar,
            onEntrada = { vm.onEntradaClick() },
            onSalida = { vm.onSalidaClick() },
            onAdicional = { vm.onAdicionalClick() },
            onOpenSettings = { screen = Screen.Settings },
            onDownloadReport = { vm.requestReport(ReportAction.Save) },
            onShareReport = { vm.requestReport(ReportAction.Share) },
            onEditRecord = { editingIsNew = false; editingDate = it.toString() },
            onAddDay = { addingDay = true },
        )
    }

    editingDate?.let { key ->
        val date = LocalDate.parse(key)
        EditRecordDialog(
            date = date,
            record = state.records[date] ?: WorkRecord(),
            isNew = editingIsNew && state.records[date] == null,
            onDismiss = { editingDate = null },
            onSave = { entrada, salida, adicionales ->
                vm.saveEdit(date, entrada, salida, adicionales)
                editingDate = null
            },
        )
    }

    if (addingDay) {
        PastDatePickerDialog(
            today = state.today,
            onDismiss = { addingDay = false },
            onPick = { date ->
                addingDay = false
                editingIsNew = true
                editingDate = date.toString()
            },
        )
    }

    reportAction?.let { action ->
        ReportPeriodDialog(
            action = action,
            today = state.today,
            onDismiss = { vm.dismissReportDialog() },
            onPick = { period -> runReport(action, period) },
            onPickRange = {
                vm.dismissReportDialog()
                pickingRangeFor = action
            },
        )
    }

    pickingRangeFor?.let { action ->
        ReportRangePickerDialog(
            today = state.today,
            onDismiss = { pickingRangeFor = null },
            onPick = { from, to ->
                pickingRangeFor = null
                runReport(action, ReportPeriod.Range(from, to))
            },
        )
    }

    pendingConfirm?.let { pending ->
        val text = when (pending) {
            is PendingConfirm.ReplaceEntrada ->
                "Ya marcaste entrada a las ${pending.current}. ¿Actualizar a la hora actual?"
            is PendingConfirm.ReplaceSalida ->
                "Ya marcaste salida a las ${pending.current}. ¿Actualizar a la hora actual?"
            is PendingConfirm.SalidaAyer ->
                "Tu jornada de ayer sigue abierta (entrada ${pending.entrada}). ¿Marcar la salida ahora en esa jornada?"
            PendingConfirm.ClearHistory -> "Esto borrará todos los registros guardados. ¿Continuar?"
        }
        AlertDialog(
            onDismissRequest = vm::onDismissConfirm,
            text = { Text(text) },
            confirmButton = { TextButton(onClick = vm::onConfirm) { Text("Aceptar") } },
            dismissButton = { TextButton(onClick = vm::onDismissConfirm) { Text("Cancelar") } },
        )
    }
}
