package cl.horasextra.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.horasextra.core.Formatters
import cl.horasextra.core.HorasCalc
import cl.horasextra.core.Schedule
import cl.horasextra.core.WorkRecord
import cl.horasextra.ui.HorasUiState
import cl.horasextra.ui.theme.HxColors
import java.time.LocalDate

/** Pantalla principal: estado de hoy, botones de marcaje, historial y descarga del reporte. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: HorasUiState,
    snackbarHostState: SnackbarHostState,
    onEntrada: () -> Unit,
    onSalida: () -> Unit,
    onAdicional: () -> Unit,
    onOpenSettings: () -> Unit,
    onDownloadReport: () -> Unit,
    onShareReport: () -> Unit,
    onEditRecord: (LocalDate) -> Unit,
    onAddDay: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = HxColors.CreamBg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Horas Extra", fontWeight = FontWeight.Bold)
                        Text(
                            Formatters.dateLabelCapitalized(state.today),
                            style = MaterialTheme.typography.bodySmall,
                            color = HxColors.BrownMuted,
                        )
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Filled.Menu, contentDescription = "Menú")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("Configurar horario") },
                                onClick = { menuOpen = false; onOpenSettings() },
                            )
                            DropdownMenuItem(
                                text = { Text("Descargar reporte (Excel)") },
                                onClick = { menuOpen = false; onDownloadReport() },
                            )
                            DropdownMenuItem(
                                text = { Text("Compartir reporte (Excel)") },
                                onClick = { menuOpen = false; onShareReport() },
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = HxColors.CreamBg),
            )
        },
    ) { padding ->
        val history = remember(state.records) { state.records.entries.sortedByDescending { it.key } }

        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { StatusCard(state.todayRecord, state.openYesterday, state.today, state.schedule) }
            item { ActionButtons(onEntrada, onSalida, onAdicional) }
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                ) {
                    Text(
                        "Historial",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onAddDay) { Text("+ Agregar día") }
                }
            }
            if (history.isEmpty()) {
                item {
                    Text(
                        "Todavía no hay registros.",
                        color = HxColors.BrownMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                    )
                }
            } else {
                items(history, key = { it.key.toString() }) { entry ->
                    HistoryItem(entry.key, entry.value, state.schedule, onClick = { onEditRecord(entry.key) })
                }
            }
            item {
                OutlinedButton(
                    onClick = onDownloadReport,
                    border = BorderStroke(1.dp, HxColors.CreamBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = HxColors.CreamPanel,
                        contentColor = HxColors.BrownText,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 20.dp),
                ) { Text("Descargar reporte (Excel)") }
            }
        }
    }
}

@Composable
private fun StatusCard(record: WorkRecord?, openYesterday: WorkRecord?, today: LocalDate, schedule: Schedule) {
    val diff = HorasCalc.diffMinutes(record, today, schedule)
    val total = HorasCalc.totalDeltaMinutes(record, today, schedule)
    val adicionales = HorasCalc.additionalMinutes(record)

    Card(
        colors = CardDefaults.cardColors(containerColor = HxColors.CreamPanel),
        border = BorderStroke(1.dp, HxColors.CreamBorder),
        modifier = Modifier.padding(top = 4.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Estado de hoy", color = HxColors.BrownMuted, style = MaterialTheme.typography.bodySmall)
            Text(
                Formatters.statusText(record, openYesterday),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TotalTile("Diferencia", Formatters.formatSignedDuration(diff), HxColors.forMinutes(diff), Modifier.weight(1f))
                TotalTile("Adicionales", Formatters.formatSignedDuration(adicionales), HxColors.BrownText, Modifier.weight(1f))
                TotalTile(
                    "Total hoy",
                    Formatters.formatSignedDuration(total),
                    Color.White,
                    Modifier.weight(1f),
                    background = HxColors.Tan,
                    labelColor = Color.White,
                )
            }
        }
    }
}

@Composable
private fun TotalTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
    background: Color = HxColors.CreamBg,
    labelColor: Color = HxColors.BrownMuted,
) {
    Column(
        modifier
            .background(background, RoundedCornerShape(12.dp))
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, color = valueColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text(label, color = labelColor, fontSize = 11.sp)
    }
}

@Composable
private fun ActionButtons(onEntrada: () -> Unit, onSalida: () -> Unit, onAdicional: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActionButton("→", "Entrada", HxColors.Sage, onEntrada, Modifier.weight(1f))
            ActionButton("←", "Salida", HxColors.Terracotta, onSalida, Modifier.weight(1f))
        }
        ActionButton("+1h", "Hora adicional", HxColors.Mustard, onAdicional, Modifier.fillMaxWidth(), horizontal = true)
    }
}

@Composable
private fun ActionButton(
    icon: String,
    label: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    horizontal: Boolean = false,
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.height(if (horizontal) 64.dp else 96.dp),
    ) {
        if (horizontal) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(icon, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(icon, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text(label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun HistoryItem(date: LocalDate, record: WorkRecord, schedule: Schedule, onClick: () -> Unit) {
    val total = HorasCalc.totalDeltaMinutes(record, date, schedule)
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = HxColors.CreamPanel),
        border = BorderStroke(1.dp, HxColors.CreamBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(Formatters.dateLabelCapitalized(date), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(Formatters.historyDetail(record), color = HxColors.BrownMuted, fontSize = 13.sp)
            }
            Text(
                Formatters.formatSignedDuration(total),
                color = HxColors.forMinutes(total),
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
