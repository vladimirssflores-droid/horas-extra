package cl.horasextra.ui

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.horasextra.HorasExtraApp
import cl.horasextra.core.Formatters
import cl.horasextra.core.Report
import cl.horasextra.core.ReportPeriod
import cl.horasextra.core.Reminders
import cl.horasextra.core.Schedule
import cl.horasextra.core.Schedules
import cl.horasextra.core.WorkRecord
import cl.horasextra.core.XlsxWriter
import cl.horasextra.reminder.ReminderSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

data class HorasUiState(
    val loading: Boolean = true,
    /** null mientras no se haya hecho la configuración inicial. */
    val savedSchedule: Schedule? = null,
    val records: Map<LocalDate, WorkRecord> = emptyMap(),
    val today: LocalDate = LocalDate.now(),
) {
    val onboarded: Boolean get() = savedSchedule != null
    val schedule: Schedule get() = savedSchedule ?: Schedules.default()
    val todayRecord: WorkRecord? get() = records[today]

    /** Jornada de ayer con entrada y sin salida (por ejemplo, un turno que cruza la medianoche). */
    val openYesterday: WorkRecord?
        get() = records[today.minusDays(1)]?.takeIf { Reminders.shouldNotify(it) }
}

data class ReminderUiState(val enabled: Boolean, val delayMinutes: Int)

/** Pregunta de confirmación que la pantalla debe mostrar antes de actuar. */
sealed interface PendingConfirm {
    data class ReplaceEntrada(val current: String) : PendingConfirm
    data class ReplaceSalida(val current: String) : PendingConfirm
    data class SalidaAyer(val entrada: String) : PendingConfirm
    data object ClearHistory : PendingConfirm
}

/** Qué hacer con el reporte una vez elegido el período. */
enum class ReportAction { Save, Share }

class HorasViewModel(private val app: HorasExtraApp) : ViewModel() {

    private val repo = app.repository
    private val reminderSettings = ReminderSettings(app)
    private val today = MutableStateFlow(LocalDate.now())

    val state: StateFlow<HorasUiState> =
        combine(repo.schedule, repo.records, today) { schedule, records, day ->
            HorasUiState(loading = false, savedSchedule = schedule, records = records, today = day)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HorasUiState())

    private val _reminder = MutableStateFlow(ReminderUiState(reminderSettings.enabled, reminderSettings.delayMinutes))
    val reminder: StateFlow<ReminderUiState> = _reminder.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    /** Mensajes cortos para mostrar abajo (equivalente a los "toast" de la web). */
    val messages = _messages.receiveAsFlow()

    val confirm = MutableStateFlow<PendingConfirm?>(null)

    /** Acción de reporte esperando que se elija el período (muestra el diálogo de período). */
    val reportAction = MutableStateFlow<ReportAction?>(null)

    /** Período elegido mientras el usuario escoge dónde guardar el archivo. */
    private var pendingPeriod: ReportPeriod = ReportPeriod.All

    private fun message(text: String) {
        _messages.trySend(text)
    }

    /** Se llama al volver a la app, por si cambió el día. */
    fun refreshToday() {
        today.value = LocalDate.now()
    }

    // --- Entrada / salida / hora adicional ---

    fun onEntradaClick() = viewModelScope.launch {
        refreshToday()
        val current = repo.getRecord(today.value)?.entrada
        if (current != null) {
            confirm.value = PendingConfirm.ReplaceEntrada(current)
        } else {
            markEntrada()
        }
    }

    fun onSalidaClick() = viewModelScope.launch {
        refreshToday()
        val record = repo.getRecord(today.value)
        val salida = record?.salida
        val yesterday = repo.getRecord(today.value.minusDays(1))
        val yesterdayEntrada = yesterday?.entrada
        when {
            // Mejora 2: turno que empezó ayer y termina pasada la medianoche.
            record?.entrada == null && yesterdayEntrada != null && yesterday?.salida == null -> {
                confirm.value = PendingConfirm.SalidaAyer(yesterdayEntrada)
            }
            record?.entrada == null -> {
                message("Primero marca tu entrada")
            }
            salida != null -> {
                confirm.value = PendingConfirm.ReplaceSalida(salida)
            }
            else -> {
                markSalida(today.value)
            }
        }
    }

    fun onAdicionalClick() = viewModelScope.launch {
        refreshToday()
        val updated = repo.updateRecord(today.value) { it.copy(adicionales = it.adicionales + 1) }
        message("Hora adicional agregada (van ${updated.adicionales} hoy)")
    }

    fun onClearHistoryClick() {
        confirm.value = PendingConfirm.ClearHistory
    }

    fun onConfirm() {
        val pending = confirm.value ?: return
        confirm.value = null
        viewModelScope.launch {
            when (pending) {
                is PendingConfirm.ReplaceEntrada -> markEntrada()
                is PendingConfirm.ReplaceSalida -> markSalida(today.value)
                is PendingConfirm.SalidaAyer -> markSalida(today.value.minusDays(1), deAyer = true)
                PendingConfirm.ClearHistory -> {
                    repo.clearRecords()
                    message("Historial borrado")
                }
            }
        }
    }

    fun onDismissConfirm() {
        confirm.value = null
    }

    private suspend fun markEntrada() {
        val now = Formatters.nowHHMM()
        repo.updateRecord(today.value) { it.copy(entrada = now) }
        app.rescheduleReminder()
        message("Entrada registrada: $now")
    }

    private suspend fun markSalida(date: LocalDate, deAyer: Boolean = false) {
        val now = Formatters.nowHHMM()
        repo.updateRecord(date) { it.copy(salida = now) }
        message(if (deAyer) "Salida registrada: $now (jornada de ayer)" else "Salida registrada: $now")
    }

    // --- Edición manual y días olvidados ---

    fun saveEdit(date: LocalDate, entrada: String?, salida: String?, adicionales: Int) = viewModelScope.launch {
        val record = WorkRecord(entrada, salida, adicionales.coerceAtLeast(0))
        val existed = repo.getRecord(date) != null
        if (!existed && record == WorkRecord()) {
            message("No se agregó: el día quedó vacío")
            return@launch
        }
        repo.saveRecord(date, record)
        message(if (existed) "Registro actualizado" else "Día agregado: ${Formatters.dateLabel(date)}")
    }

    // --- Horario ---

    fun finishOnboarding(schedule: Schedule) = viewModelScope.launch {
        repo.saveSchedule(schedule)
        app.rescheduleReminder()
    }

    fun saveSettings(schedule: Schedule) = viewModelScope.launch {
        repo.saveSchedule(schedule)
        app.rescheduleReminder()
        message("Configuración guardada")
    }

    // --- Recordatorio de salida (mejora 6) ---

    fun setReminder(enabled: Boolean, delayMinutes: Int = _reminder.value.delayMinutes) {
        reminderSettings.enabled = enabled
        reminderSettings.delayMinutes = delayMinutes
        _reminder.value = ReminderUiState(enabled, delayMinutes)
        app.rescheduleReminder()
    }

    fun notificationsDenied() =
        message("Sin permiso de notificaciones no puedo avisarte. Puedes activarlo en los ajustes del teléfono.")

    // --- Reporte Excel (mejora 4: por período) ---

    fun requestReport(action: ReportAction) {
        if (state.value.records.isEmpty()) {
            message("Todavía no hay registros para descargar")
        } else {
            reportAction.value = action
        }
    }

    fun dismissReportDialog() {
        reportAction.value = null
    }

    /**
     * Se eligió el período. Devuelve true si hay registros en él; si no, avisa y devuelve false.
     * Para "Guardar", la pantalla abre luego el selector de archivo con [reportFileName].
     */
    fun choosePeriod(period: ReportPeriod): Boolean {
        reportAction.value = null
        if (Report.filter(state.value.records, period).isEmpty()) {
            message("No hay registros en ${ReportPeriod.label(period).lowercase()}")
            return false
        }
        pendingPeriod = period
        return true
    }

    fun reportFileName(): String = Report.fileName(LocalDate.now(), pendingPeriod)

    private suspend fun buildRows(): List<List<String>> =
        Report.buildRows(repo.getAllRecords(), repo.getSchedule(), pendingPeriod)

    /** Guarda el Excel en la ubicación que eligió el usuario (selector "Guardar como" de Android). */
    fun saveReportTo(uri: Uri) = viewModelScope.launch {
        val name = reportFileName()
        val ok = withContext(Dispatchers.IO) {
            runCatching {
                val rows = buildRows()
                app.contentResolver.openOutputStream(uri)?.use { out ->
                    XlsxWriter.write(out, Report.SHEET_NAME, rows, Report.COLUMN_WIDTHS)
                } ?: error("No se pudo abrir el archivo")
            }.isSuccess
        }
        message(if (ok) "Excel descargado: $name" else "No se pudo guardar el Excel")
    }

    /** Crea el Excel en la caché y devuelve un Uri para compartirlo con otra app. */
    suspend fun buildReportForSharing(context: Context): Uri? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "reportes").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val file = File(dir, reportFileName())
            val rows = buildRows()
            file.outputStream().use { XlsxWriter.write(it, Report.SHEET_NAME, rows, Report.COLUMN_WIDTHS) }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull()
    }

    fun shareFailed() = message("No se pudo preparar el Excel")

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as HorasExtraApp
                HorasViewModel(app)
            }
        }
    }
}
