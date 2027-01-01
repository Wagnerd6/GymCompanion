package dev.gym.companion.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Line icons on a 24 × 24 grid, stored as SVG path data. */
enum class Symbol(val path: String) {
    Plus("M5 12h14 M12 5v14"),
    Minus("M5 12h14"),
    Back("M20 12H4 M11 5l-7 7 7 7"),
    Next("M9 5l7 7-7 7"),
    Down("M6 9l6 6 6-6"),
    Close("M6 6l12 12 M18 6L6 18"),
    History("M3 5v5h5 M3.4 10A9 9 0 1 1 4 16 M12 7v5l3 2"),
    Calendar("M5 5h14q2 0 2 2v12q0 2-2 2H5q-2 0-2-2V7q0-2 2-2 M7 3v4 M17 3v4 M3 10h18"),
    Check("M4 12l5 5L20 6"),
    Return("M4 12l6-6 M4 12l6 6 M4 12h13q3 0 3-3V5"),
    Erase("M2 12l6-8h12q2 0 2 2v12q0 2-2 2H8z M11 9l6 6 M17 9l-6 6"),
    Camera("M4 6h3l2-3h6l2 3h3q2 0 2 2v10q0 2-2 2H4q-2 0-2-2V8q0-2 2-2 M16 13a4 4 0 1 1-8 0 4 4 0 0 1 8 0"),
    Trash("M3 6h18 M9 6V3h6v3 M5 6l1 13q0 2 2 2h8q2 0 2-2l1-13 M10 10v7 M14 10v7"),
    Show("M2 12Q12 -4 22 12Q12 28 2 12 M15 12a3 3 0 1 1-6 0 3 3 0 0 1 6 0"),
    Hide("M3 3l18 18 M9 5Q17 3 22 12l-2 3 M6 6Q3 8 2 12Q8 22 17 18 M9 9a4 4 0 0 0 6 6"),
    Gear(
        "M10 2h4l.6 2.5 2 .9 2.3-1.1 2.8 3-1.3 2.2.7 2.1 1.4.4v2l-2.2.8-1 2 1 2-2.8 2.6-2-1.2-2.1.7L13 22h-3" +
            "l-.8-2.3-2-.9-2 1-2.6-3 1.2-2-.7-2.1L1.7 12V9.7L4 9l1-2-1-2 3-2 1.5 1.1L10 3.5Z " +
            "M15.5 12a3.5 3.5 0 1 1-7 0 3.5 3.5 0 0 1 7 0",
    ),
}

@Composable
fun Glyph(symbol: Symbol, color: Color = Paper, size: Int = 22, label: String? = null) {
    val path = remember(symbol) { PathParser().parsePathString(symbol.path).toPath() }
    Canvas(Modifier.size(size.dp).semantics { if (label != null) contentDescription = label }) {
        scale(this.size.width / 24f, pivot = Offset.Zero) {
            drawPath(path, color, style = Stroke(1.95f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
