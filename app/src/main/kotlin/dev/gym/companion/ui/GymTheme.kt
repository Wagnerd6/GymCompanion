package dev.gym.companion.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.gym.companion.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

val Ink = Color(0xFF0D0F12)
val Surface = Color(0xFF191C21)
val Raised = Color(0xFF24282E)
val Rule = Color(0xFF2C3036)
val Paper = Color(0xFFF6F7F9)
val Muted = Color(0xFFA0A8B3)
val Danger = Color(0xFFFF8985)
val accent: Color @Composable get() = MaterialTheme.colorScheme.primary

enum class Theme(val label: String, private val colorId: Int) {
    LIME("Lime", R.color.accent_lime),
    BLUE("Sky blue", R.color.accent_blue),
    VIOLET("Lavender", R.color.accent_violet),
    ORANGE("Tangerine", R.color.accent_orange),
    PINK("Rose", R.color.accent_pink),
    MINT("Mint", R.color.accent_mint);

    val tint: Color @Composable get() = colorResource(colorId)
}

val Sans = FontFamily(
    Font(R.font.dm_regular),
    Font(R.font.dm_medium, FontWeight.Medium),
    Font(R.font.dm_bold, FontWeight.Bold),
    Font(R.font.dm_black, FontWeight.Black),
)

@Composable
fun GymTheme(theme: Theme, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = theme.tint, onPrimary = Ink, background = Ink,
            surface = Surface, surfaceContainerHigh = Raised, onBackground = Paper,
            onSurface = Paper, onSurfaceVariant = Muted, error = Danger,
        ),
        typography = Typography(
            bodyLarge = TextStyle(fontFamily = Sans, fontSize = 16.sp, fontWeight = FontWeight.Medium),
            bodyMedium = TextStyle(fontFamily = Sans, fontSize = 15.sp),
            labelLarge = TextStyle(fontFamily = Sans, fontSize = 16.sp, fontWeight = FontWeight.Bold),
            titleLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 22.sp),
        ),
        content = { CompositionLocalProvider(LocalContentColor provides Paper, content = content) },
    )
}

fun String.displayDate(pattern: String = "EEEE, MMMM d"): String =
    LocalDate.parse(this).format(DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH))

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
    Gear("M10 2h4l.6 2.5 2 .9 2.3-1.1 2.8 3-1.3 2.2.7 2.1 1.4.4v2l-2.2.8-1 2 1 2-2.8 2.6-2-1.2-2.1.7L13 22h-3l-.8-2.3-2-.9-2 1-2.6-3 1.2-2-.7-2.1L1.7 12V9.7L4 9l1-2-1-2 3-2 1.5 1.1L10 3.5Z M15.5 12a3.5 3.5 0 1 1-7 0 3.5 3.5 0 0 1 7 0"),
}

@Composable
fun Glyph(symbol: Symbol, color: Color = Paper, size: Int = 22, label: String? = null) {
    val path = remember(symbol) { PathParser().parsePathString(symbol.path).toPath() }
    Canvas(Modifier.size(size.dp).semantics { if (label != null) contentDescription = label }) {
        scale(this.size.width / 24f, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            drawPath(path, color, style = Stroke(1.95f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
fun Tool(symbol: Symbol, label: String, color: Color = Paper, filled: Boolean = false, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).clip(CircleShape)
        .background(if (filled) Raised else Color.Transparent)
        .clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Glyph(symbol, color, label = label)
    }
}

@Composable
fun Action(label: String, symbol: Symbol? = null, primary: Boolean = true, onClick: () -> Unit) {
    val fg = if (primary) Ink else Paper
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
        .background(if (primary) accent else Raised).clickable(role = Role.Button, onClick = onClick)
        .heightIn(min = 60.dp).padding(10.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        if (symbol != null) {
            Glyph(symbol, fg, 23)
            Spacer(Modifier.width(10.dp))
        }
        Text(label, color = fg, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    }
}

@Composable
fun PageTop(title: String, subtitle: String? = null, back: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Tool(Symbol.Back, "Back", onClick = back)
        Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
            Text(title, fontSize = 26.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.8).sp)
            if (subtitle != null) Text(subtitle, fontSize = 14.sp, color = Muted)
        }
        trailing()
    }
}

@Composable
fun Confirm(title: String, text: String, action: String, close: () -> Unit, confirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = close,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(text) },
        dismissButton = { TextButton(onClick = close) { Text("Cancel", color = Paper) } },
        confirmButton = { TextButton(onClick = confirm) { Text(action) } },
    )
}
