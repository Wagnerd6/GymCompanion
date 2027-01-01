package dev.gym.companion.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.gym.companion.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

fun String.displayDate(pattern: String = "EEEE, MMMM d"): String =
    LocalDate.parse(this).format(DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH))

@Composable
fun Tool(symbol: Symbol, label: String, color: Color = Paper, filled: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape)
            .background(if (filled) Raised else Color.Transparent)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Glyph(symbol, color, label = label)
    }
}

@Composable
fun Action(label: String, symbol: Symbol? = null, primary: Boolean = true, onClick: () -> Unit) {
    val fg = if (primary) Ink else Paper
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(if (primary) accent else Raised).clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 60.dp).padding(10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (symbol != null) {
            Glyph(symbol, fg, 23)
            Spacer(Modifier.width(10.dp))
        }
        Text(label, color = fg, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    }
}

@Composable
fun PageTop(title: String, subtitle: String? = null, back: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tool(Symbol.Back, stringResource(R.string.back), onClick = back)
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
        dismissButton = { TextButton(onClick = close) { Text(stringResource(R.string.cancel), color = Paper) } },
        confirmButton = { TextButton(onClick = confirm) { Text(action) } },
    )
}

@Composable
fun EmptyState(symbol: Symbol, title: String, description: String) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 90.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(76.dp).background(accent.copy(alpha = .09f), CircleShape),
            contentAlignment = Alignment.Center,
        ) { Glyph(symbol, accent, 38) }
        Spacer(Modifier.height(18.dp))
        Text(title, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(description, color = Muted, textAlign = TextAlign.Center)
    }
}
