package cl.horasextra.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.horasextra.MainActivity
import cl.horasextra.core.ReportPeriod
import cl.horasextra.core.WorkRecord
import cl.horasextra.ui.components.NeonNavBar
import cl.horasextra.ui.components.PastDatePickerDialog
import cl.horasextra.ui.components.ReportRangePickerDialog
import cl.horasextra.ui.components.Tab
import cl.horasextra.ui.screens.EditRecordDialog
import cl.horasextra.ui.screens.HistoryScreen
import cl.horasextra.ui.screens.OnboardingScreen
import cl.horasextra.ui.screens.ReportScreen
import cl.horasextra.ui.screens.SettingsScreen
import cl.horasextra.ui.screens.TodayScreen
import cl.horasextra.ui.theme.Neon
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Raíz de la interfaz: configuración inicial o las 4 pestañas (Hoy, Historial, Reporte, Ajustes). */
@Composable
fun HorasExtraRoot(
    onShare: (Uri) -> Unit,
    vm: HorasViewModel = viewModel(factory = HorasViewModel.Factory),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val pendingConfirm by vm.confirm.collectAsStateWithLifecycle()
    val reminder by vm.reminder.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var tab by rememberSaveable { mutableStateOf(Tab.Hoy) }
    var editingDate by rememberSaveable { mutableStateOf<String?>(null) }
    var addingDay by rememberSaveable { mutableStateOf(false) }
    var editingIsNew by rememberSaveable { mutableStateOf(false) }

    // Período elegido en Historial y Reporte: 0 = este mes, 1 = mes anterior, 2 = rango de fechas.
    var segment by rememberSaveable { mutableIntStateOf(0) }
    var rangeFrom by rememberSaveable { mutableStateOf<String?>(null) }
    var rangeTo by rememberSaveable { mutableStateOf<String?>(null) }
    var pickingRange by rememberSaveable { mutableStateOf(false) }
    val period: ReportPeriod = when {
        segment == 1 -> ReportPeriod.previousMonth(state.today)
        segment == 2 && rangeFrom != null && rangeTo != null ->
            ReportPeriod.Range(LocalDate.parse(rangeFrom), LocalDate.parse(rangeTo))
        else -> ReportPeriod.currentMonth(state.today)
    }
    val onSegment: (Int) -> Unit = { i -> if (i == 2) pickingRange = true else segment = i }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refreshToday() }
    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    // Selector "Guardar como" de Android: el usuario elige la carpeta (por defecto, Descargas).
    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(MainActivity.XLSX_MIME),
    ) { uri -> if (uri != null) vm.saveReportTo(uri) }

    fun download() {
        if (vm.choosePeriod(period)) saveLauncher.launch(vm.reportFileName())
    }
    fun share() {
        if (!vm.choosePeriod(period)) return
        scope.launch {
            val uri = vm.buildReportForSharing(context)
            if (uri != null) onShare(uri) else vm.shareFailed()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Neon.Background),
    ) {
        when {
            state.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = Neon.Orange)

            !state.onboarded -> OnboardingScreen(initial = state.schedule, onFinish = { vm.finishOnboarding(it) })

            else -> {
                // Atrás desde otra pestaña vuelve a Hoy.
                BackHandler(enabled = tab != Tab.Hoy) { tab = Tab.Hoy }
                when (tab) {
                    Tab.Hoy -> TodayScreen(
                        state = state,
                        onEntrada = { vm.onEntradaClick() },
                        onSalida = { vm.onSalidaClick() },
                        onAdicional = { vm.onAdicionalClick() },
                        onAddDay = { addingDay = true },
                    )
                    Tab.Historial -> HistoryScreen(
                        state = state,
                        period = period,
                        segment = segment,
                        onSegment = onSegment,
                        onEdit = { editingIsNew = false; editingDate = it.toString() },
                        onAddDay = { addingDay = true },
                        onDownload = { download() },
                    )
                    Tab.Reporte -> ReportScreen(
                        state = state,
                        period = period,
                        segment = segment,
                        onSegment = onSegment,
                        onDownload = { download() },
                        onShare = { share() },
                    )
                    Tab.Ajustes -> SettingsScreen(
                        schedule = state.schedule,
                        onSave = { vm.saveSettings(it) },
                        onClearHistory = { vm.onClearHistoryClick() },
                        reminder = reminder,
                        onReminderChange = { enabled, delay -> vm.setReminder(enabled, delay) },
                        onNotificationsDenied = { vm.notificationsDenied() },
                    )
                }
                NeonNavBar(selected = tab, onSelect = { tab = it }, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }

        SnackbarHost(
            snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 84.dp),
        ) { data ->
            Snackbar(data, containerColor = Neon.Surface, contentColor = Neon.Text)
        }
    }

    editingDate?.let { key ->
        val date = LocalDate.parse(key)
        EditRecordDialog(
            date = date,
            record = state.records[date] ?: WorkRecord(),
            isNew = editingIsNew && state.records[date] == null,
            daySchedule = state.schedule[date.dayOfWeek],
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

    if (pickingRange) {
        ReportRangePickerDialog(
            today = state.today,
            onDismiss = { pickingRange = false },
            onPick = { from, to ->
                pickingRange = false
                rangeFrom = from.toString()
                rangeTo = to.toString()
                segment = 2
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
