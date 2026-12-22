package cl.horasextra.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** Íconos de línea del diseño (los mismos trazos del mockup). Se tiñen con el color del Icon. */
object NeonIcons {
    private fun line(name: String, vararg paths: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            paths.forEach { d ->
                addPath(
                    pathData = PathParser().parsePathString(d).toNodes(),
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 2f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()

    val Clock = line("Clock", "M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18z", "M12 7v5l3 2")
    val History = line("History", "M4 6h16", "M4 12h16", "M4 18h10")
    val Report = line("Report", "M6 3h9l4 4v14H6z", "M9 13h6", "M9 17h6")
    val Settings = line(
        "Settings",
        "M12 9a3 3 0 1 0 0 6a3 3 0 1 0 0-6z",
        "M12 2v3", "M12 19v3", "M2 12h3", "M19 12h3", "M5 5l2 2", "M17 17l2 2", "M5 19l2-2", "M17 7l2-2",
    )
    val In = line("In", "M5 12h14", "M13 6l6 6-6 6")
    val Out = line("Out", "M19 12H5", "M11 6l-6 6 6 6")
    val Check = line("Check", "M5 13l4 4 10-10")
    val Plus = line("Plus", "M12 5v14", "M5 12h14")
}
