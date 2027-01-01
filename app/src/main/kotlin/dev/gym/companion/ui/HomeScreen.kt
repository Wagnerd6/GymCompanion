package dev.gym.companion.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.gym.companion.R
import dev.gym.companion.model.GymDay
import java.time.LocalDate

@Composable
fun HomeScreen(active: GymDay?, start: () -> Unit, history: () -> Unit, settings: () -> Unit) {
    val date = active?.date ?: LocalDate.now().toString()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val available = maxHeight
        val compact = maxWidth < 360.dp
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = available)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Glyph(Symbol.Calendar, accent, 20)
                Spacer(Modifier.width(10.dp))
                Text(date.displayDate(), Modifier.weight(1f), fontSize = 16.sp)
                Tool(Symbol.Gear, stringResource(R.string.settings), filled = true, onClick = settings)
            }
            Column(
                Modifier.widthIn(max = 410.dp).heightIn(min = (available - 136.dp).coerceAtLeast(0.dp))
                    .padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Shiba(Modifier.size(82.dp))
                Spacer(Modifier.height(8.dp))
                Text(
                    buildAnnotatedString {
                        append("Gym")
                        withStyle(SpanStyle(color = accent)) { append("Companion") }
                    },
                    fontWeight = FontWeight.Black,
                    fontSize = if (compact) 32.sp else 37.sp,
                    letterSpacing = (-1.6).sp,
                )
                if (active != null) {
                    val logged = active.exercises.count { it.done }
                    val shown = active.exercises.count { !it.hidden }
                    Text(stringResource(R.string.exercises_logged, logged, shown), color = Muted, fontSize = 16.sp)
                }
                Spacer(Modifier.height(36.dp))
                Action(
                    stringResource(if (active == null) R.string.new_gym_day else R.string.continue_gym_day),
                    if (active == null) Symbol.Plus else Symbol.Next,
                    onClick = start,
                )
                Spacer(Modifier.height(14.dp))
                Action(stringResource(R.string.history), Symbol.History, primary = false, onClick = history)
            }
        }
    }
}

/** The mascot, wearing a headband in the current theme color. */
@Composable
internal fun Shiba(modifier: Modifier) {
    Box(modifier) {
        Image(painterResource(R.drawable.companion), null, Modifier.fillMaxSize())
        Icon(painterResource(R.drawable.headband), null, Modifier.fillMaxSize(), tint = accent)
    }
}
