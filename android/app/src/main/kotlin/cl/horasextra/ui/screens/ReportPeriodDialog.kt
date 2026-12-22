package cl.horasextra.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import cl.horasextra.core.ReportPeriod
import cl.horasextra.ui.ReportAction
import java.time.LocalDate

/** Pregunta qué período incluir en el reporte antes de guardarlo o compartirlo. */
@Composable
fun ReportPeriodDialog(
    action: ReportAction,
    today: LocalDate,
    onDismiss: () -> Unit,
    onPick: (ReportPeriod) -> Unit,
    onPickRange: () -> Unit,
) {
    val current = ReportPeriod.currentMonth(today)
    val previous = ReportPeriod.previousMonth(today)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (action == ReportAction.Save) "¿Qué período descargas?" else "¿Qué período compartes?")
        },
        text = {
            Column(horizontalAlignment = Alignment.Start) {
                Option("Este mes (${ReportPeriod.label(current)})") { onPick(current) }
                Option("Mes anterior (${ReportPeriod.label(previous)})") { onPick(previous) }
                Option("Todo el historial") { onPick(ReportPeriod.All) }
                Option("Elegir fechas…", onPickRange)
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun Option(text: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(text, modifier = Modifier.fillMaxWidth())
    }
}
