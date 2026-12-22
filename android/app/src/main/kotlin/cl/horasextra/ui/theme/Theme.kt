package cl.horasextra.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Paleta del diseño "A · Anillo de jornada" en estilo 3D oscuro con neón suave
 * (ver el mockup, página "Diseño elegido · A neón").
 */
object Neon {
    val Background = Color(0xFF1C1D21)
    val Surface = Color(0xFF232428)
    val Inset = Color(0xFF1E1F23)
    val ShadowDark = Color(0xFF111214)
    val ShadowLight = Color(0xFF2E3036)
    val Track = Color(0xFF2A2C31)

    val Text = Color(0xFFECEAE6)
    val TextBright = Color(0xFFFFFFFF)
    val Muted = Color(0xFF9A9EA6)
    val Disabled = Color(0xFF6F737B)

    /** Naranja neón: acción principal, anillo, valores positivos. */
    val Orange = Color(0xFFFF7A45)
    val OrangeSoft = Color(0xFFFF8A5B)
    val OrangeLight = Color(0xFFFFB347)
    val OrangeDeep = Color(0xFFFF5A36)
    val ButtonFill = Color(0xFF26221F)

    /** Dorado: horas adicionales. */
    val Gold = Color(0xFFF2C66D)

    /** Azul suave: diferencia negativa (saliste antes). */
    val Negative = Color(0xFF8FB8FF)
    val Danger = Color(0xFFF08A7C)

    fun forMinutes(minutes: Int?, neutral: Color = Text): Color = when {
        minutes == null || minutes == 0 -> neutral
        minutes > 0 -> OrangeSoft
        else -> Negative
    }
}

private val NeonColors = darkColorScheme(
    primary = Neon.Orange,
    onPrimary = Neon.ShadowDark,
    primaryContainer = Neon.ButtonFill,
    onPrimaryContainer = Neon.TextBright,
    secondary = Neon.Gold,
    onSecondary = Neon.ShadowDark,
    tertiary = Neon.OrangeLight,
    background = Neon.Background,
    onBackground = Neon.Text,
    surface = Neon.Surface,
    onSurface = Neon.Text,
    surfaceVariant = Neon.Inset,
    onSurfaceVariant = Neon.Muted,
    surfaceContainerLowest = Neon.Inset,
    surfaceContainerLow = Neon.Surface,
    surfaceContainer = Neon.Surface,
    surfaceContainerHigh = Neon.Surface,
    surfaceContainerHighest = Neon.Track,
    inverseSurface = Neon.Text,
    inverseOnSurface = Neon.Background,
    outline = Neon.Disabled,
    outlineVariant = Neon.Track,
    error = Neon.Danger,
    onError = Neon.ShadowDark,
)

private val NeonShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun HorasExtraTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = NeonColors, shapes = NeonShapes, content = content)
}
