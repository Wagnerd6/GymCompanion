package dev.gym.companion.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.gym.companion.R
import dev.gym.companion.model.GymDay

@Composable
fun HistoryScreen(days: List<GymDay>, back: () -> Unit, open: (id: String) -> Unit) {
    Column {
        PageTop(stringResource(R.string.history), back = back)
        if (days.isEmpty()) {
            EmptyState(
                Symbol.History,
                stringResource(R.string.history_empty_title),
                stringResource(R.string.history_empty_text),
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(days, key = { it.id }) { day -> DayCard(day) { open(day.id) } }
            }
        }
    }
}

@Composable
private fun DayCard(day: GymDay, open: () -> Unit) {
    val logged = day.exercises.filter { it.done }
    val sets = logged.sumOf { it.setCount }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Surface)
            .clickable(onClick = open).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Glyph(Symbol.Calendar, accent, 24)
        Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            Text(day.date.displayDate("EEE, MMM d, yyyy"), fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(
                pluralStringResource(R.plurals.exercises, logged.size, logged.size) + "  ·  " +
                    pluralStringResource(R.plurals.sets, sets, sets),
                fontSize = 14.sp,
                color = Muted,
            )
        }
        Glyph(Symbol.Next, Muted, 19)
    }
}
