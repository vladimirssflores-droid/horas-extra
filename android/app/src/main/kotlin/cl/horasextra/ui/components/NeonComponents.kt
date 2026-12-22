package cl.horasextra.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.horasextra.ui.theme.Neon
import cl.horasextra.ui.theme.neuInset
import cl.horasextra.ui.theme.neuRaised

/** Anillo de la jornada: disco en relieve, canal hundido y arco de neón con brillo. */
@Composable
fun WorkdayRing(
    fraction: Float,
    description: String,
    modifier: Modifier = Modifier,
    size: Dp = 280.dp,
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            .size(size)
            .neuRaised(radius = size / 2, elevation = 8.dp)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(size - 40.dp)
                .neuInset(radius = (size - 40.dp) / 2),
        )
        Canvas(Modifier.fillMaxSize().padding(20.dp).rotate(-90f)) {
            val stroke = 12.dp.toPx()
            val inset = stroke / 2 + 4.dp.toPx()
            val arcSize = Size(this.size.width - inset * 2, this.size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            drawArc(Neon.Track, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
            val sweep = 360f * fraction.coerceIn(0f, 1f)
            if (sweep > 0f) {
                // Brillo: el mismo arco varias veces, más ancho y transparente.
                for (i in 3 downTo 1) {
                    drawArc(
                        Neon.Orange.copy(alpha = 0.10f), 0f, sweep, false, topLeft, arcSize,
                        style = Stroke(stroke + i * 7.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
                drawArc(
                    Brush.sweepGradient(listOf(Neon.OrangeLight, Neon.OrangeDeep, Neon.OrangeLight)),
                    0f, sweep, false, topLeft, arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
        }
        content()
    }
}

/** Botón principal con borde y halo de neón. */
@Composable
fun NeonButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp = 64.dp,
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.5.dp, Neon.Orange),
        colors = ButtonDefaults.buttonColors(containerColor = Neon.ButtonFill, contentColor = Neon.TextBright),
        elevation = null,
        modifier = modifier
            .height(height)
            .neuRaised(radius = 22.dp, glow = Neon.Orange, fill = Neon.ButtonFill),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = Neon.OrangeSoft, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

/** Botón secundario en relieve (pastilla). */
@Composable
fun NeuPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    glow: Color? = null,
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        border = glow?.let { BorderStroke(1.dp, it.copy(alpha = 0.55f)) },
        colors = ButtonDefaults.buttonColors(containerColor = Neon.Surface, contentColor = Neon.Text),
        elevation = null,
        modifier = modifier
            .height(48.dp)
            .neuRaised(radius = 16.dp, elevation = 5.dp, glow = glow),
        content = content,
    )
}

/** Recuadro hundido con una etiqueta y un valor. */
@Composable
fun StatBox(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    Column(
        modifier
            .neuInset()
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, fontSize = 11.sp, color = Neon.Muted)
        Text(value, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = valueColor)
    }
}

/** Segmentos para elegir el período (Este mes / Mes anterior / Fechas…). */
@Composable
fun NeonSegments(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .neuInset(14.dp)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Button(
                onClick = { onSelect(i) },
                shape = RoundedCornerShape(12.dp),
                border = if (on) BorderStroke(1.dp, Neon.Orange.copy(alpha = 0.7f)) else null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (on) Neon.ButtonFill else Color.Transparent,
                    contentColor = if (on) Neon.TextBright else Neon.Muted,
                ),
                elevation = null,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp),
            ) { Text(label, fontSize = 14.sp, maxLines = 1) }
        }
    }
}
