package cl.horasextra.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.horasextra.core.DaySchedule
import cl.horasextra.core.HorasCalc
import cl.horasextra.core.Schedule
import cl.horasextra.core.Schedules
import cl.horasextra.core.TimeWheel
import cl.horasextra.ui.theme.Neon
import cl.horasextra.ui.theme.neuRaised

/** Los 7 días en una superficie en relieve: interruptor "trabajo este día" y horas de inicio y término. */
@Composable
fun ScheduleEditor(
    schedule: Schedule,
    onChange: (Schedule) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .neuRaised()
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Text("Horario por día", fontSize = 13.sp, color = Neon.Muted, modifier = Modifier.padding(bottom = 4.dp))
        for (day in Schedules.DAY_ORDER) {
            val entry = schedule[day] ?: DaySchedule(enabled = false)
            fun update(new: DaySchedule) = onChange(schedule + (day to new))
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    Schedules.dayLabel(day).take(3),
                    fontWeight = FontWeight.SemiBold,
                    color = if (entry.enabled) Neon.Text else Neon.Disabled,
                    modifier = Modifier.width(44.dp),
                )
                NeonSwitch(
                    checked = entry.enabled,
                    onCheckedChange = { update(entry.copy(enabled = it)) },
                    label = "Trabajo el ${Schedules.dayLabel(day).lowercase()}",
                )
                Spacer(Modifier.weight(1f))
                TimeField(
                    value = entry.start,
                    onValueChange = { update(entry.copy(start = it ?: DaySchedule.DEFAULT_START)) },
                    enabled = entry.enabled,
                    title = "Entrada del ${Schedules.dayLabel(day).lowercase()}",
                    habitual = DaySchedule.DEFAULT_START,
                    hint = { start -> workdayHint("hasta ${entry.end}", start, HorasCalc.timeToMinutes(entry.end)) },
                )
                Spacer(Modifier.width(6.dp))
                TimeField(
                    value = entry.end,
                    onValueChange = { update(entry.copy(end = it ?: DaySchedule.DEFAULT_END)) },
                    enabled = entry.enabled,
                    title = "Salida del ${Schedules.dayLabel(day).lowercase()}",
                    habitual = DaySchedule.DEFAULT_END,
                    hint = { end -> workdayHint("desde ${entry.start}", HorasCalc.timeToMinutes(entry.start), end) },
                )
            }
        }
    }
}

/** "Jornada hasta 18:00: 9h 00m" bajo el título de la hoja de hora; se recalcula al girar las ruedas. */
private fun workdayHint(other: String, start: Int?, end: Int?): String =
    if (start == null || end == null) "" else "Jornada $other: ${TimeWheel.lengthLabel(TimeWheel.lengthBetween(start, end))}"
