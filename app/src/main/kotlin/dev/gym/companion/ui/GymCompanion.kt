package dev.gym.companion.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.gym.companion.BuildConfig
import dev.gym.companion.GymViewModel
import dev.gym.companion.R
import dev.gym.companion.model.GymDay
import dev.gym.companion.model.Logbook
import java.time.LocalDate

private const val HOME = "home"
private const val TODAY = "active"
private const val HISTORY = "history"
private const val SETTINGS = "settings"

@Composable
internal fun GymCompanion(vm: GymViewModel, book: Logbook, theme: Theme, changeTheme: (Theme) -> Unit) {
    var page by rememberSaveable { mutableStateOf(HOME) }
    val back = {
        page = if (page in listOf(TODAY, HISTORY, SETTINGS)) HOME else HISTORY
    }
    BackHandler(enabled = page != HOME, onBack = back)
    Box(Modifier.widthIn(max = 680.dp).fillMaxSize()) {
        when (page) {
            HOME -> Home(book.active,
                start = {
                    if (book.active == null) vm.commit(book.start()) { page = TODAY }
                    else page = TODAY
                },
                history = { page = HISTORY }, settings = { page = SETTINGS })
            SETTINGS -> Settings(theme, changeTheme, back, vm)
            HISTORY -> History(book.history, back) { page = it }
            else -> {
                val live = page == TODAY
                val day = if (live) book.active else book.history.find { it.id == page }
                if (day == null) LaunchedEffect(Unit) { page = HOME }
                else key(day.id) {
                    DayScreen(day, live, back,
                        finish = { vm.commit(book.finish()) { page = HOME } },
                        deleteDay = { vm.commit(book.deletePastDay(day.id)) { page = HISTORY } },
                        save = { updated, done -> vm.commit(book.update(updated), done) })
                }
            }
        }
    }
}

@Composable
internal fun Shiba(modifier: Modifier) {
    Box(modifier) {
        Image(painterResource(R.drawable.companion), null, Modifier.fillMaxSize())
        Icon(painterResource(R.drawable.headband), null, Modifier.fillMaxSize(), tint = accent)
    }
}

@Composable
fun Home(active: GymDay?, start: () -> Unit, history: () -> Unit, settings: () -> Unit) {
    val date = active?.date ?: LocalDate.now().toString()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val available = maxHeight
        val compact = maxWidth < 360.dp
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = available)
            .padding(horizontal = 24.dp, vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Glyph(Symbol.Calendar, accent, 20)
                Spacer(Modifier.width(10.dp))
                Text(date.displayDate(), Modifier.weight(1f), fontSize = 16.sp)
                Tool(Symbol.Gear, "Settings", filled = true, onClick = settings)
            }
            Column(Modifier.widthIn(max = 410.dp).heightIn(min = (available - 136.dp).coerceAtLeast(0.dp))
                .padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                Shiba(Modifier.size(82.dp))
                Spacer(Modifier.height(8.dp))
                Text(buildAnnotatedString {
                    append("Gym")
                    withStyle(SpanStyle(color = accent)) { append("Companion") }
                }, fontWeight = FontWeight.Black, fontSize = if (compact) 32.sp else 37.sp,
                    letterSpacing = (-1.6).sp)
                if (active != null) {
                    Text("${active.exercises.count { it.done }} of ${active.exercises.count { !it.hidden }} exercises logged",
                        color = Muted, fontSize = 16.sp)
                }
                Spacer(Modifier.height(36.dp))
                Action(if (active != null) "Continue Gym Day" else "New Gym Day",
                    if (active != null) Symbol.Next else Symbol.Plus, onClick = start)
                Spacer(Modifier.height(14.dp))
                Action("History", Symbol.History, primary = false, onClick = history)
            }
        }
    }
}

@Composable
private fun History(days: List<GymDay>, back: () -> Unit, select: (String) -> Unit) {
    Column {
        PageTop("History", back = back)
        if (days.isEmpty()) EmptyState(Symbol.History, "No gym days yet", "Finish a gym day to see it here.")
        else LazyColumn(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(days, key = { it.id }) { day ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Surface)
                    .clickable { select(day.id) }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Glyph(Symbol.Calendar, accent, 24)
                    Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                        Text(day.date.displayDate("EEE, MMM d, yyyy"), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        val count = day.exercises.count { it.done }
                        val sets = day.exercises.filter { it.done }.sumOf { it.setCount }
                        Text("${countLabel(count, "exercise")}  ·  ${countLabel(sets, "set")}",
                            fontSize = 14.sp, color = Muted)
                    }
                    Glyph(Symbol.Next, Muted, 19)
                }
            }
        }
    }
}

fun countLabel(n: Int, label: String) = if (n == 1) "1 $label" else "$n ${label}s"

@Composable
fun EmptyState(symbol: Symbol, title: String, description: String) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 90.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(76.dp).background(accent.copy(alpha = .09f), CircleShape),
            contentAlignment = Alignment.Center) { Glyph(symbol, accent, 38) }
        Spacer(Modifier.height(18.dp))
        Text(title, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(description, color = Muted, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
private fun Settings(theme: Theme, pick: (Theme) -> Unit, back: () -> Unit, vm: GymViewModel) {
    Column(Modifier.verticalScroll(rememberScrollState())) {
        PageTop("Settings", back = back)
        Column(Modifier.padding(20.dp)) {
            Text("Color theme", fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Spacer(Modifier.height(14.dp))
            Column(Modifier.clip(RoundedCornerShape(18.dp)).background(Surface)) {
                Theme.entries.forEach { option ->
                    Row(Modifier.fillMaxWidth().clickable(role = Role.RadioButton) { pick(option) }
                        .padding(18.dp, 15.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(28.dp).background(option.tint, CircleShape))
                        Text(option.label, Modifier.padding(start = 16.dp).weight(1f), fontSize = 17.sp)
                        if (theme == option) Glyph(Symbol.Check, accent, label = "Selected")
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
            Text("Workout history", fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Spacer(Modifier.height(8.dp))
            Text("Transfer finished gym days as JSON. The latest day supplies your next routine.",
                fontSize = 15.sp, lineHeight = 22.sp, color = Muted)
            HistoryActions(vm)
            Spacer(Modifier.height(22.dp))
            Text("Full backup", fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Spacer(Modifier.height(8.dp))
            Text("A ZIP backup also includes your current gym day and photos. Save one before uninstalling GymCompanion.",
                fontSize = 15.sp, lineHeight = 22.sp, color = Muted)
            BackupActions(vm)
            Spacer(Modifier.height(20.dp))
            HorizontalDivider(color = Rule)
            Row(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
                Text("Current version", Modifier.weight(1f), color = Muted)
                Text(BuildConfig.VERSION_NAME, fontWeight = FontWeight.Bold)
            }
        }
    }
}
