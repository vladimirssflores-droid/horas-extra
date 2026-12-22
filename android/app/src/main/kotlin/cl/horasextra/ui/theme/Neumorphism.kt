package cl.horasextra.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * Efecto "3D simulado" (neumorfismo): cada superficie tiene una sombra oscura abajo a la derecha
 * y una clara arriba a la izquierda, como si saliera del fondo. Las sombras usan setShadowLayer,
 * que Android dibuja desde la versión 9; en 8.x las superficies se ven planas, sin romper nada.
 */

/** Superficie en relieve. Con [glow] agrega un halo de neón alrededor. */
fun Modifier.neuRaised(
    radius: Dp = 22.dp,
    elevation: Dp = 6.dp,
    glow: Color? = null,
    fill: Color = Neon.Surface,
): Modifier = drawBehind {
    val r = radius.toPx()
    val e = elevation.toPx()
    drawIntoCanvas { canvas ->
        val paint = Paint().asFrameworkPaint().apply {
            isAntiAlias = true
            color = fill.toArgb()
        }
        val native = canvas.nativeCanvas
        paint.setShadowLayer(e * 2f, e, e, Neon.ShadowDark.toArgb())
        native.drawRoundRect(0f, 0f, size.width, size.height, r, r, paint)
        paint.setShadowLayer(e * 2f, -e * 0.8f, -e * 0.8f, Neon.ShadowLight.toArgb())
        native.drawRoundRect(0f, 0f, size.width, size.height, r, r, paint)
        if (glow != null) {
            paint.setShadowLayer(e * 3f, 0f, 0f, glow.copy(alpha = 0.55f).toArgb())
            native.drawRoundRect(0f, 0f, size.width, size.height, r, r, paint)
        }
        paint.clearShadowLayer()
        native.drawRoundRect(0f, 0f, size.width, size.height, r, r, paint)
    }
}

/** Superficie hundida (los recuadros de valores y campos). */
fun Modifier.neuInset(radius: Dp = 16.dp): Modifier {
    val shape = RoundedCornerShape(radius)
    return background(Neon.Inset, shape)
        .border(1.dp, Brush.linearGradient(listOf(Neon.ShadowDark, Neon.ShadowLight)), shape)
}
