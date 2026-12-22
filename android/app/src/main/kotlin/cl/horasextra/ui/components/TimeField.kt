package cl.horasextra.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.horasextra.core.Formatters
import cl.horasextra.core.HorasCalc
import cl.horasextra.core.TimeWheel
import cl.horasextra.ui.theme.Neon
import cl.horasextra.ui.theme.neuInset
import cl.horasextra.ui.theme.neuRaised
import java.time.LocalTime
import kotlin.math.abs
import kotlinx.coroutines.launch

/**
 * Campo de hora: un botón que muestra "HH:mm" (o "--:--") y abre una hoja desde abajo con dos
 * ruedas, una de horas y otra de minutos (ver el mockup, página "Selector de hora · 2 opciones").
 *
 * @param habitual hora del atajo "Habitual" (por ejemplo, la entrada del horario). Sin ella no hay atajo.
 * @param hint texto opcional bajo el título que se recalcula al girar las ruedas (recibe los minutos elegidos).
 */
@Composable
fun TimeField(
    value: String?,
    onValueChange: (String?) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    allowClear: Boolean = false,
    title: String = "Elige la hora",
    habitual: String? = null,
    hint: ((Int) -> String)? = null,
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
        TimeWheelSheet(
            title = title,
            initialMinutes = initial,
            habitualMinutes = HorasCalc.timeToMinutes(habitual),
            allowClear = allowClear,
            hint = hint,
            onDismiss = { open = false },
            onConfirm = { minutes ->
                onValueChange(Formatters.minutesToHHMM(minutes))
                open = false
            },
            onClear = {
                onValueChange(null)
                open = false
            },
        )
    }
}

private val RowHeight = 52.dp
private const val VisibleRows = 5
private const val Laps = 1000

/** Estado de una rueda: una lista que repite [count] valores muchas veces, para girar sin topes. */
private class WheelState(val count: Int, val list: LazyListState, private val rowPx: Float) {
    /** Fila que está en la banda del medio. */
    val centerIndex: Int by derivedStateOf {
        list.firstVisibleItemIndex + VisibleRows / 2 + if (list.firstVisibleItemScrollOffset > rowPx / 2) 1 else 0
    }

    /** Valor elegido (0 a count−1). */
    val value: Int get() = centerIndex % count

    suspend fun animateToRow(index: Int) = list.animateScrollToItem(index - VisibleRows / 2)

    suspend fun animateToValue(target: Int) = animateToRow(TimeWheel.nearestIndex(centerIndex, count, target))
}

@Composable
private fun rememberWheelState(count: Int, initialValue: Int): WheelState {
    val rowPx = with(LocalDensity.current) { RowHeight.toPx() }
    val start = count * (Laps / 2) + initialValue - VisibleRows / 2
    val list = rememberLazyListState(initialFirstVisibleItemIndex = start)
    return remember(count, list, rowPx) { WheelState(count, list, rowPx) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeWheelSheet(
    title: String,
    initialMinutes: Int,
    habitualMinutes: Int?,
    allowClear: Boolean,
    hint: ((Int) -> String)?,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
    onClear: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    // De 5 en 5, salvo que la hora guardada no calce (p. ej. 08:47): ahí de 1 en 1 para no cambiarla sin aviso.
    val step = remember { TimeWheel.minuteStep(initialMinutes, habitualMinutes) }
    val hours = rememberWheelState(count = 24, initialValue = initialMinutes / 60)
    val minutes = rememberWheelState(count = 60 / step, initialValue = (initialMinutes % 60) / step)
    val total = hours.value * 60 + minutes.value * step

    fun moveTo(target: Int) {
        val t = TimeWheel.wrap(target)
        scope.launch { hours.animateToValue(t / 60) }
        scope.launch { minutes.animateToValue((t % 60) / step) }
    }

    fun closeThen(action: () -> Unit) {
        scope.launch { sheetState.hide() }.invokeOnCompletion { action() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        containerColor = Color(0xFF202125),
        contentColor = Neon.Text,
        scrimColor = Color(0x8C0A0A0C),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 12.dp, bottom = 16.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .background(Color(0xFF3A3C42), RoundedCornerShape(2.dp)),
            )
        },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 22.dp, end = 22.dp, bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (allowClear) {
                    TextButton(onClick = { closeThen(onClear) }) { Text("Quitar hora", color = Neon.Muted) }
                }
            }
            if (hint != null) {
                Text(hint(total), fontSize = 13.sp, color = Neon.Muted, modifier = Modifier.padding(top = 2.dp))
            }

            // Las dos ruedas, con la banda de neón que marca la hora elegida.
            Box(
                Modifier
                    .padding(top = 18.dp)
                    .fillMaxWidth()
                    .neuInset(24.dp)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .height(RowHeight)
                        .neuRaised(radius = 16.dp, elevation = 3.dp, glow = Neon.Orange, fill = Color(0xFF241F1C))
                        .border(1.5.dp, Neon.Orange, RoundedCornerShape(16.dp)),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Wheel(hours, label = "Hora", format = { pad2(it) }, modifier = Modifier.weight(1f))
                    Text(
                        ":",
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        color = Neon.TextBright,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(24.dp),
                    )
                    Wheel(minutes, label = "Minutos", format = { pad2(it * step) }, modifier = Modifier.weight(1f))
                }
            }
            Text(
                "Desliza o toca una fila para moverte",
                fontSize = 12.sp,
                color = Neon.Muted,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            )

            // Atajos.
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 16.dp),
            ) {
                if (habitualMinutes != null) {
                    Shortcut("Habitual ${Formatters.minutesToHHMM(habitualMinutes)}", Modifier.weight(1f)) {
                        moveTo(habitualMinutes)
                    }
                }
                Shortcut("−15 min", Modifier.weight(1f)) { moveTo(total - 15) }
                Shortcut("+15 min", Modifier.weight(1f)) { moveTo(total + 15) }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(top = 18.dp),
            ) {
                Button(
                    onClick = { closeThen(onDismiss) },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Neon.Surface, contentColor = Neon.Text),
                    elevation = null,
                    modifier = Modifier
                        .width(120.dp)
                        .heightIn(min = 56.dp)
                        .neuRaised(radius = 20.dp),
                ) { Text("Cancelar", fontSize = 16.sp) }
                NeonButton(
                    text = "Aceptar · ${Formatters.minutesToHHMM(total)}",
                    onClick = {
                        val chosen = total
                        closeThen { onConfirm(chosen) }
                    },
                    height = 56.dp,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** Una rueda: 5 filas visibles; la del medio es la elegida. Se gira deslizando o tocando una fila. */
@Composable
private fun Wheel(state: WheelState, label: String, format: (Int) -> String, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val fling = rememberSnapFlingBehavior(lazyListState = state.list)
    LazyColumn(
        state = state.list,
        flingBehavior = fling,
        modifier = modifier
            .height(RowHeight * VisibleRows)
            .semantics { contentDescription = "$label: ${format(state.value)}" },
    ) {
        items(state.count * Laps) { index ->
            val distance = abs(index - state.centerIndex)
            val style = when (distance) {
                0 -> TextStyle(
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = Neon.TextBright,
                    shadow = Shadow(Neon.Orange.copy(alpha = 0.5f), blurRadius = 28f),
                )
                1 -> TextStyle(fontSize = 24.sp, color = Neon.Muted)
                else -> TextStyle(fontSize = 18.sp, color = Color(0xFF55585F))
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(RowHeight)
                    .clickable { scope.launch { state.animateToRow(index) } },
                contentAlignment = Alignment.Center,
            ) {
                Text(format(index % state.count), style = style)
            }
        }
    }
}

/** Atajo en relieve ("Habitual", "−15 min", "+15 min"). */
@Composable
private fun Shortcut(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Neon.Surface, contentColor = Neon.Text),
        elevation = null,
        contentPadding = PaddingValues(horizontal = 6.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .neuRaised(radius = 14.dp, elevation = 5.dp),
    ) {
        Text(text, fontSize = 14.sp, maxLines = 1)
    }
}

private fun pad2(n: Int): String = n.toString().padStart(2, '0')
