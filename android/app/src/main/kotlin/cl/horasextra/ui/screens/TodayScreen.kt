package cl.horasextra.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.horasextra.core.Formatters
import cl.horasextra.core.HorasCalc
import cl.horasextra.core.TodayProgress
import cl.horasextra.ui.HorasUiState
import cl.horasextra.ui.components.NeonButton
import cl.horasextra.ui.components.NeonIcons
import cl.horasextra.ui.components.NeuPill
import cl.horasextra.ui.components.StatBox
import cl.horasextra.ui.components.WorkdayRing
import cl.horasextra.ui.theme.Neon
import cl.horasextra.ui.theme.neuRaised
import kotlinx.coroutines.delay
import java.time.LocalTime

/** Pestaña Hoy: anillo de la jornada, un botón principal que cambia solo y accesos rápidos. */
@Composable
fun TodayScreen(
    state: HorasUiState,
    onEntrada: () -> Unit,
    onSalida: () -> Unit,
    onAdicional: () -> Unit,
    onAddDay: () -> Unit,
) {
    // Hora actual, actualizada cada 30 segundos para que el anillo avance solo.
    var nowMinutes by remember { mutableIntStateOf(LocalTime.now().let { it.hour * 60 + it.minute }) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            nowMinutes = LocalTime.now().let { it.hour * 60 + it.minute }
        }
    }

    val record = state.todayRecord
    val yesterday = state.openYesterday
    // Turno abierto desde ayer: el anillo muestra esa jornada (la hora actual es "del día siguiente").
    val progress = if (record?.entrada == null && yesterday != null) {
        TodayProgress.of(yesterday, state.today.minusDays(1), state.schedule, nowMinutes + HorasCalc.MINUTES_PER_DAY)
    } else {
        TodayProgress.of(record, state.today, state.schedule, nowMinutes)
    }
    val diff = HorasCalc.diffMinutes(record, state.today, state.schedule)
    val total = HorasCalc.totalDeltaMinutes(record, state.today, state.schedule)
    val adicional = HorasCalc.additionalMinutes(record)
    val day = state.schedule[state.today.dayOfWeek]
    val scheduleText = if (day?.enabled == true) "${day.start}–${day.end}" else "día libre"
    val worked = "${progress.workedMinutes / 60}:${(progress.workedMinutes % 60).toString().padStart(2, '0')}"

    val (top, bottom) = when {
        record?.entrada == null && yesterday != null ->
            "Desde ayer ${yesterday.entrada}" to "tu jornada de ayer sigue abierta"
        progress.state == TodayProgress.State.NotStarted -> "Sin marcar entrada" to "toca Marcar entrada"
        progress.state == TodayProgress.State.Done -> "${record?.entrada} – ${record?.salida}" to "jornada completada"
        progress.state == TodayProgress.State.Overtime ->
            "Desde ${record?.entrada}" to "llevas ${Formatters.formatSignedDuration(progress.overtimeMinutes)} extra"
        else -> "Desde ${record?.entrada}" to "faltan ${progress.minutesToEnd} min para tu salida"
    }

    val marksEntrada = record?.entrada == null && yesterday == null
    val mainLabel = when {
        marksEntrada -> "Marcar entrada"
        record?.entrada == null -> "Cerrar jornada de ayer"
        record?.salida != null -> "Salida marcada"
        else -> "Marcar salida"
    }
    val mainIcon = when {
        marksEntrada -> NeonIcons.In
        record?.salida != null -> NeonIcons.Check
        else -> NeonIcons.Out
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(46.dp)
                    .neuRaised(radius = 14.dp, elevation = 5.dp),
                contentAlignment = Alignment.Center,
            ) { Icon(NeonIcons.Clock, contentDescription = null, tint = Neon.Orange, modifier = Modifier.size(24.dp)) }
            Column(Modifier.padding(start = 12.dp)) {
                Text("TU JORNADA", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Neon.Text, letterSpacing = 0.5.sp)
                Text(
                    "${Formatters.dateLabelCapitalized(state.today)} · $scheduleText",
                    fontSize = 13.sp,
                    color = Neon.Muted,
                )
            }
        }

        Spacer(Modifier.height(26.dp))
        WorkdayRing(
            fraction = progress.fraction,
            description = "Jornada: $worked trabajadas. $bottom",
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(top, fontSize = 13.sp, color = Neon.Muted)
                Text(
                    worked,
                    style = TextStyle(
                        fontSize = 54.sp,
                        fontWeight = FontWeight.Bold,
                        color = Neon.TextBright,
                        shadow = Shadow(Neon.Orange.copy(alpha = 0.35f), blurRadius = 28f),
                    ),
                )
                Text(bottom, fontSize = 13.sp, color = Neon.Muted)
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 26.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatBox("Diferencia", Formatters.formatSignedDuration(diff), Neon.forMinutes(diff), Modifier.weight(1f))
            StatBox("Adicionales", Formatters.formatSignedDuration(adicional), Neon.Gold, Modifier.weight(1f))
            StatBox("Hoy", Formatters.formatSignedDuration(total), Neon.forMinutes(total, Neon.OrangeSoft), Modifier.weight(1f))
        }

        NeonButton(
            text = mainLabel,
            icon = mainIcon,
            onClick = if (marksEntrada) onEntrada else onSalida,
            modifier = Modifier
                .padding(top = 24.dp)
                .fillMaxWidth(),
        )

        Row(
            Modifier.padding(top = 16.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            NeuPill(onClick = onAdicional, glow = Neon.Gold) {
                Text("+1h ", color = Neon.Gold, fontWeight = FontWeight.Bold)
                Text("adicional")
            }
            NeuPill(onClick = onAddDay) { Text("Agregar día") }
        }
    }
}
