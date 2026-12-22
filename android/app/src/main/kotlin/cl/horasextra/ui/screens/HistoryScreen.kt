package cl.horasextra.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.horasextra.core.Formatters
import cl.horasextra.core.HorasCalc
import cl.horasextra.core.Report
import cl.horasextra.core.ReportPeriod
import cl.horasextra.core.WorkRecord
import cl.horasextra.ui.HorasUiState
import cl.horasextra.ui.components.NeonButton
import cl.horasextra.ui.components.NeonSegments
import cl.horasextra.ui.components.NeuPill
import cl.horasextra.ui.theme.Neon
import cl.horasextra.ui.theme.neuRaised
import java.time.LocalDate

/** Etiquetas de los segmentos de período, compartidas por Historial y Reporte. */
val PERIOD_SEGMENTS = listOf("Este mes", "Mes anterior", "Fechas…")

/** Pestaña Historial: días del período elegido, total a pagar, agregar día y descargar. */
@Composable
fun HistoryScreen(
    state: HorasUiState,
    period: ReportPeriod,
    segment: Int,
    onSegment: (Int) -> Unit,
    onEdit: (LocalDate) -> Unit,
    onAddDay: () -> Unit,
    onDownload: () -> Unit,
) {
    val days = remember(state.records, period) {
        Report.filter(state.records, period).entries.sortedByDescending { it.key }
    }
    val totals = remember(state.records, state.schedule, period) { Report.totals(state.records, state.schedule, period) }

    LazyColumn(
        Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text(ReportPeriod.label(period).replaceFirstChar { it.uppercase() }, fontSize = 13.sp, color = Neon.Muted)
                    Text("Historial", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Neon.Text)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("a pagar", fontSize = 12.sp, color = Neon.Muted)
                    Text(
                        Formatters.formatSignedDuration(totals.totalMinutes),
                        style = TextStyle(
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = Neon.forMinutes(totals.totalMinutes, Neon.Text),
                            shadow = Shadow(Neon.Orange.copy(alpha = 0.45f), blurRadius = 24f),
                        ),
                    )
                }
            }
        }
        item { NeonSegments(PERIOD_SEGMENTS, segment, onSegment, Modifier.padding(top = 4.dp)) }

        if (days.isEmpty()) {
            item {
                Text(
                    "No hay registros en este período.",
                    color = Neon.Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                )
            }
        } else {
            items(days, key = { it.key.toString() }) { entry ->
                HistoryRow(entry.key, entry.value, state, onClick = { onEdit(entry.key) })
            }
        }

        item {
            Row(
                Modifier.padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                NeuPill(onClick = onAddDay, modifier = Modifier.weight(1f)) { Text("+ Agregar día") }
                NeonButton("Descargar Excel", onDownload, Modifier.weight(1f), height = 48.dp)
            }
        }
        item { androidx.compose.foundation.layout.Spacer(Modifier.padding(bottom = 90.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryRow(date: LocalDate, record: WorkRecord, state: HorasUiState, onClick: () -> Unit) {
    val total = HorasCalc.totalDeltaMinutes(record, date, state.schedule)
    val crossedMidnight = run {
        val e = HorasCalc.timeToMinutes(record.entrada)
        val s = HorasCalc.timeToMinutes(record.salida)
        e != null && s != null && s < e
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = if (crossedMidnight) BorderStroke(1.dp, Neon.Orange.copy(alpha = 0.55f)) else null,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .neuRaised(glow = if (crossedMidnight) Neon.Orange else null),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(Formatters.dateLabelCapitalized(date), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Neon.Text)
                val detail = Formatters.historyDetail(record) + if (crossedMidnight) " · cruzó medianoche" else ""
                Text(detail, fontSize = 13.sp, color = Neon.Muted)
            }
            Text(
                Formatters.formatSignedDuration(total),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Neon.forMinutes(total),
            )
        }
    }
}
