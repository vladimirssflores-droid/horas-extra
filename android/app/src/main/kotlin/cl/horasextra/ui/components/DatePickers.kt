package cl.horasextra.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

// Los selectores de fecha de Material 3 trabajan con milisegundos en UTC (medianoche del día).
private fun LocalDate.toUtcMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
private fun Long.toLocalDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

/** Solo permite elegir días hasta hoy (no tiene sentido registrar días futuros). */
@OptIn(ExperimentalMaterial3Api::class)
private class UpToToday(today: LocalDate) : SelectableDates {
    private val limit = today.toUtcMillis()
    override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= limit
    override fun isSelectableYear(year: Int) = year <= LocalDate.now().year
}

/** Elegir un día pasado (para agregar un día olvidado). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PastDatePickerDialog(
    today: LocalDate,
    onDismiss: () -> Unit,
    onPick: (LocalDate) -> Unit,
) {
    val selectable = remember(today) { UpToToday(today) }
    val state = rememberDatePickerState(
        initialSelectedDateMillis = today.minusDays(1).toUtcMillis(),
        selectableDates = selectable,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = { state.selectedDateMillis?.let { onPick(it.toLocalDate()) } },
                enabled = state.selectedDateMillis != null,
            ) { Text("Siguiente") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    ) {
        DatePicker(state = state, title = { Text("¿Qué día quieres agregar?", Modifier.fillMaxWidth()) })
    }
}

/** Elegir un rango de fechas (desde - hasta) para el reporte. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportRangePickerDialog(
    today: LocalDate,
    onDismiss: () -> Unit,
    onPick: (LocalDate, LocalDate) -> Unit,
) {
    val selectable = remember(today) { UpToToday(today) }
    val state = rememberDateRangePickerState(selectableDates = selectable)
    val start = state.selectedStartDateMillis
    val end = state.selectedEndDateMillis
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = { if (start != null) onPick(start.toLocalDate(), (end ?: start).toLocalDate()) },
                enabled = start != null,
            ) { Text("Aceptar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    ) {
        DateRangePicker(
            state = state,
            title = { Text("Elige desde y hasta qué día") },
            modifier = Modifier.height(500.dp),
        )
    }
}
