package cl.horasextra.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cl.horasextra.core.DaySchedule
import cl.horasextra.core.Formatters
import cl.horasextra.core.WorkRecord
import cl.horasextra.ui.components.TimeField
import cl.horasextra.ui.theme.Neon
import java.time.LocalDate

/** Ventana "Editar <fecha>" (o "Agregar <fecha>" para un día olvidado): entrada, salida y horas adicionales. */
@Composable
fun EditRecordDialog(
    date: LocalDate,
    record: WorkRecord,
    isNew: Boolean = false,
    daySchedule: DaySchedule? = null,
    onDismiss: () -> Unit,
    onSave: (entrada: String?, salida: String?, adicionales: Int) -> Unit,
) {
    var entrada by remember { mutableStateOf(record.entrada) }
    var salida by remember { mutableStateOf(record.salida) }
    var adicionales by remember { mutableStateOf(record.adicionales.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text((if (isNew) "Agregar " else "Editar ") + Formatters.dateLabelCapitalized(date)) },
        text = {
            Column {
                Label("Entrada")
                TimeField(entrada, { entrada = it }, Modifier.fillMaxWidth(), allowClear = true, title = "Entrada", habitual = daySchedule?.takeIf { it.enabled }?.start)
                Label("Salida")
                TimeField(salida, { salida = it }, Modifier.fillMaxWidth(), allowClear = true, title = "Salida", habitual = daySchedule?.takeIf { it.enabled }?.end)
                Label("Horas adicionales")
                OutlinedTextField(
                    value = adicionales,
                    onValueChange = { text -> adicionales = text.filter { it.isDigit() }.take(3) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(entrada, salida, adicionales.toIntOrNull() ?: 0) }) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}

@Composable
private fun Label(text: String) {
    Text(
        text,
        color = Neon.Muted,
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
    )
}
