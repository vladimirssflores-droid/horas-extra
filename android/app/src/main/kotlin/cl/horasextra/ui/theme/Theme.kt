package cl.horasextra.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Paleta tomada de css/styles.css de la app web. */
object HxColors {
    val CreamBg = Color(0xFFFBF3E3)
    val CreamPanel = Color(0xFFFFFDF8)
    val CreamBorder = Color(0xFFE8DBC0)
    val BrownText = Color(0xFF4A3F30)
    val BrownMuted = Color(0xFF8A7B63)
    val Tan = Color(0xFFB98A54)
    val TanDark = Color(0xFF9C7343)
    val Sage = Color(0xFF93A87E)
    val SageDark = Color(0xFF728362)
    val Terracotta = Color(0xFFC3785A)
    val TerracottaDark = Color(0xFFA45F44)
    val Mustard = Color(0xFFD6A94A)
    val MustardDark = Color(0xFFB78B31)
    val Danger = Color(0xFFB85C4A)

    /** Verde si es positivo, terracota si es negativo, color normal si es cero. */
    fun forMinutes(minutes: Int?, neutral: Color = BrownText): Color = when {
        minutes == null || minutes == 0 -> neutral
        minutes > 0 -> SageDark
        else -> TerracottaDark
    }
}

private val LightColors = lightColorScheme(
    primary = HxColors.Tan,
    onPrimary = Color.White,
    primaryContainer = HxColors.CreamBorder,
    onPrimaryContainer = HxColors.BrownText,
    secondary = HxColors.Sage,
    onSecondary = Color.White,
    tertiary = HxColors.Mustard,
    background = HxColors.CreamBg,
    onBackground = HxColors.BrownText,
    surface = HxColors.CreamPanel,
    onSurface = HxColors.BrownText,
    surfaceVariant = HxColors.CreamBg,
    onSurfaceVariant = HxColors.BrownMuted,
    surfaceContainer = HxColors.CreamPanel,
    surfaceContainerHigh = HxColors.CreamPanel,
    surfaceContainerHighest = HxColors.CreamBorder,
    outline = HxColors.CreamBorder,
    outlineVariant = HxColors.CreamBorder,
    error = HxColors.Danger,
    onError = Color.White,
)

private val HxShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(16.dp),
)

@Composable
fun HorasExtraTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LightColors, shapes = HxShapes, content = content)
}
