package cl.horasextra.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.horasextra.core.Formatters
import cl.horasextra.core.HorasCalc
import cl.horasextra.ui.theme.Neon
import cl.horasextra.ui.theme.neuInset
import java.time.LocalTime

/**
 * Campo de hora: un botón que muestra "HH:mm" (o "--:--") y abre un reloj de 24 horas.
 * Equivale a <input type="time"> de la versión web.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeField(
    value: String?,
    onValueChange: (String?) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    allowClear: Boolean = false,
    title: String = "Elige la hora",
) {
    var open by remember { mutableStateOf(false) }

    OutlinedButton(
        onClick = { open = true },
        enabled = enabled,
        modifier = modifier.neuInset(12.dp),
        shape = RoundedCornerShape(12.dp),
        border = null,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Neon.Text, disabledContentColor = Neon.Disabled),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(value ?: "--:--")
    }

    if (open) {
        val initial = HorasCalc.timeToMinutes(value) ?: LocalTime.now().let { it.hour * 60 + it.minute }
        val pickerState = rememberTimePickerState(
            initialHour = initial / 60 % 24,
            initialMinute = initial % 60,
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(title) },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                TextButton(onClick = {
                    onValueChange(Formatters.minutesToHHMM(pickerState.hour * 60 + pickerState.minute))
                    open = false
                }) { Text("Aceptar") }
            },
            dismissButton = {
                Row {
                    if (allowClear) {
                        TextButton(onClick = { onValueChange(null); open = false }) { Text("Quitar") }
                    }
                    TextButton(onClick = { open = false }) { Text("Cancelar") }
                }
            },
        )
    }
}
