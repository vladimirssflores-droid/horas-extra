package cl.horasextra.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.horasextra.core.Formatters
import cl.horasextra.core.Report
import cl.horasextra.core.ReportPeriod
import cl.horasextra.ui.HorasUiState
import cl.horasextra.ui.components.NeonButton
import cl.horasextra.ui.components.NeonIcons
import cl.horasextra.ui.components.NeonSegments
import cl.horasextra.ui.components.NeuPill
import cl.horasextra.ui.components.StatBox
import cl.horasextra.ui.theme.Neon
import cl.horasextra.ui.theme.neuRaised
import java.time.LocalDate

/** Pestaña Reporte: elegir período, ver el total a pagar y descargar o compartir el Excel. */
@Composable
fun ReportScreen(
    state: HorasUiState,
    period: ReportPeriod,
    segment: Int,
    onSegment: (Int) -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit,
) {
    val totals = remember(state.records, state.schedule, period) { Report.totals(state.records, state.schedule, period) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Reporte", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Neon.Text)
        NeonSegments(PERIOD_SEGMENTS, segment, onSegment)

        Column(
            Modifier
                .fillMaxWidth()
                .neuRaised(radius = 26.dp, elevation = 8.dp)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Total a pagar · ${ReportPeriod.label(period)}", fontSize = 13.sp, color = Neon.Muted)
            Text(
                Formatters.formatSignedDuration(totals.totalMinutes),
                style = TextStyle(
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold,
                    color = Neon.TextBright,
                    shadow = Shadow(Neon.Orange.copy(alpha = 0.45f), blurRadius = 30f),
                ),
            )
            Row(
                Modifier.padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatBox("Diferencia", Formatters.formatSignedDuration(totals.diffMinutes), Neon.forMinutes(totals.diffMinutes), Modifier.weight(1f))
                StatBox("Adicionales", Formatters.formatSignedDuration(totals.additionalMinutes), Neon.Gold, Modifier.weight(1f))
                StatBox("Días", totals.days.toString(), Neon.Text, Modifier.weight(1f))
            }
        }

        Text(
            "El archivo se llamará ${Report.fileName(LocalDate.now(), period)}",
            fontSize = 13.sp,
            color = Neon.Muted,
        )
        NeonButton("Descargar Excel", onDownload, Modifier.fillMaxWidth(), icon = NeonIcons.Report)
        NeuPill(onClick = onShare, modifier = Modifier.fillMaxWidth()) { Text("Compartir por correo, WhatsApp o Drive") }
        androidx.compose.foundation.layout.Spacer(Modifier.padding(bottom = 80.dp))
    }
}
