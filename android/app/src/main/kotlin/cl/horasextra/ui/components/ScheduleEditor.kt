package cl.horasextra.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.horasextra.core.DaySchedule
import cl.horasextra.core.Schedule
import cl.horasextra.core.Schedules
import cl.horasextra.ui.theme.HxColors

/** Lista de los 7 días con interruptor "trabajo este día" y horas de inicio y término. */
@Composable
fun ScheduleEditor(
    schedule: Schedule,
    onChange: (Schedule) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (day in Schedules.DAY_ORDER) {
            val entry = schedule[day] ?: DaySchedule(enabled = false)
            fun update(new: DaySchedule) = onChange(schedule + (day to new))

            Card(
                colors = CardDefaults.cardColors(containerColor = HxColors.CreamPanel),
                border = BorderStroke(1.dp, HxColors.CreamBorder),
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        Schedules.dayLabel(day),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.width(80.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Switch(checked = entry.enabled, onCheckedChange = { update(entry.copy(enabled = it)) })
                    Spacer(Modifier.weight(1f))
                    TimeField(
                        value = entry.start,
                        onValueChange = { update(entry.copy(start = it ?: DaySchedule.DEFAULT_START)) },
                        enabled = entry.enabled,
                        title = "Entrada del ${Schedules.dayLabel(day).lowercase()}",
                    )
                    Spacer(Modifier.width(6.dp))
                    TimeField(
                        value = entry.end,
                        onValueChange = { update(entry.copy(end = it ?: DaySchedule.DEFAULT_END)) },
                        enabled = entry.enabled,
                        title = "Salida del ${Schedules.dayLabel(day).lowercase()}",
                    )
                }
            }
        }
    }
}
