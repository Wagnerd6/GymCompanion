package dev.gym.companion.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import dev.gym.companion.R
import dev.gym.companion.model.Exercise
import dev.gym.companion.model.GymDay
import dev.gym.companion.model.kg

private val narrow: Boolean @Composable get() = LocalWindowInfo.current.containerDpSize.width < 360.dp
private val weightColumn: Dp @Composable get() = if (narrow) 57.dp else 69.dp
private val setColumn = 49.dp

private const val ADD = "new-exercise"

@Composable
fun DayScreen(
    day: GymDay,
    live: Boolean,
    back: () -> Unit,
    finish: () -> Unit,
    deleteDay: () -> Unit,
    save: (GymDay, onSaved: () -> Unit) -> Unit,
) {
    var edit by rememberSaveable { mutableStateOf<String?>(null) }
    var setIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var preview by rememberSaveable { mutableStateOf<String?>(null) }
    var finishing by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    val shown = day.exercises.filterNot { it.hidden }
    val hidden = day.exercises.filter { it.hidden }

    Box(Modifier.fillMaxSize().then(if (edit != null) Modifier.clearAndSetSemantics { } else Modifier)) {
        Column {
            PageTop(
                title = stringResource(if (live) R.string.gym_day else R.string.past_gym_day),
                subtitle = day.date.displayDate("EEE, MMM d, yyyy"),
                back = back,
            ) {
                if (live) {
                    Button(
                        onClick = { finishing = true },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) { Text(stringResource(R.string.finish)) }
                } else {
                    Tool(Symbol.Trash, stringResource(R.string.delete_gym_day), Danger) { deleting = true }
                }
            }
            if (day.exercises.isEmpty()) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    EmptyState(
                        Symbol.Plus,
                        stringResource(R.string.day_empty_title),
                        stringResource(R.string.day_empty_text),
                    )
                }
            } else {
                if (shown.isNotEmpty()) Headings()
                ExerciseList(
                    day = day,
                    hidden = hidden,
                    open = { item, index ->
                        setIndex = index
                        edit = item.id
                    },
                    showPhoto = { preview = it },
                    save = { save(it) {} },
                )
            }
        }
        FloatingActionButton(
            onClick = {
                setIndex = null
                edit = ADD
            },
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            containerColor = accent,
            contentColor = Ink,
            shape = RoundedCornerShape(19.dp),
        ) { Glyph(Symbol.Plus, Ink, 29, stringResource(R.string.add_exercise)) }
    }

    edit?.let { id ->
        key(id) {
            val item = day.exercises.find { it.id == id }
            val close = { edit = null }
            ExerciseEditor(
                original = item,
                initialSet = setIndex,
                live = live,
                close = close,
                save = { save(day.save(it), close) },
                delete = { if (item != null) save(day.remove(item), close) },
                hide = { if (item != null) save(day.save(item.copy(hidden = true)), close) },
            )
        }
    }
    preview?.let { PhotoView(it) { preview = null } }
    if (deleting) {
        Confirm(
            title = stringResource(R.string.delete_gym_day_title),
            text = stringResource(R.string.delete_gym_day_text, day.date.displayDate("MMMM d, yyyy")),
            action = stringResource(R.string.delete),
            close = { deleting = false },
            confirm = deleteDay,
        )
    }
    if (finishing) {
        val logged = shown.count { it.done }
        Confirm(
            title = stringResource(R.string.finish_title),
            text = stringResource(
                R.string.finish_text,
                pluralStringResource(R.plurals.exercises, logged, logged),
            ),
            action = stringResource(R.string.finish),
            close = { finishing = false },
            confirm = finish,
        )
    }
}

@Composable
private fun Headings() {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.exercise),
            Modifier.weight(1f).padding(start = 4.dp),
            color = Muted,
            fontSize = 13.sp,
        )
        ColumnHeading(stringResource(R.string.weight), weightColumn)
        repeat(3) { ColumnHeading(stringResource(R.string.set_number, it + 1), setColumn) }
    }
    HorizontalDivider(color = Rule)
}

@Composable
private fun ColumnHeading(text: String, width: Dp) =
    Text(text, Modifier.width(width), color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center)

@Composable
private fun ExerciseList(
    day: GymDay,
    hidden: List<Exercise>,
    open: (Exercise, Int?) -> Unit,
    showPhoto: (String) -> Unit,
    save: (GymDay) -> Unit,
) {
    val list = rememberLazyListState()
    val haptics = LocalHapticFeedback.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    var order by remember(day) { mutableStateOf(day) }
    var dragging by remember(day) { mutableStateOf<String?>(null) }
    var center by remember { mutableFloatStateOf(0f) }
    val currentSave by rememberUpdatedState(save)
    val visible = order.exercises.filterNot { it.hidden }
    val moveUp = stringResource(R.string.move_up)
    val moveDown = stringResource(R.string.move_down)

    fun reorder() {
        val key = dragging ?: return
        val items = list.layoutInfo.visibleItemsInfo
        val current = items.find { it.key == key } ?: return
        val target = items.find {
            it.key != key && center in it.offset.toFloat()..(it.offset + it.size).toFloat() &&
                (
                    (it.index > current.index && center >= it.offset + it.size / 2f) ||
                        (it.index < current.index && center <= it.offset + it.size / 2f)
                    )
        } ?: return
        if (target.index == list.firstVisibleItemIndex || current.index == list.firstVisibleItemIndex) {
            // A stable item key would otherwise pull the viewport along with the first row.
            list.requestScrollToItem(list.firstVisibleItemIndex, list.firstVisibleItemScrollOffset)
        }
        order = order.move(key, target.key as String)
    }

    LaunchedEffect(dragging) {
        if (dragging == null) return@LaunchedEffect
        while (true) {
            withFrameNanos { }
            val end = list.layoutInfo.viewportEndOffset
            val speed = when {
                center < 100f -> (center - 100f).coerceAtLeast(-130f)
                center > end - 100f -> (center - end + 100f).coerceAtMost(130f)
                else -> 0f
            }
            if (speed != 0f) {
                list.scrollBy(speed * .12f)
                reorder()
            }
        }
    }

    LazyColumn(
        state = list,
        contentPadding = PaddingValues(bottom = 104.dp),
        modifier = Modifier.fillMaxSize().pointerInput(day) {
            detectDragGesturesAfterLongPress(
                onDragStart = { point ->
                    list.layoutInfo.visibleItemsInfo.find {
                        it.index < visible.size && point.y >= it.offset && point.y < it.offset + it.size
                    }?.let {
                        dragging = it.key as String
                        center = it.offset + it.size / 2f
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                },
                onDrag = { change, delta ->
                    if (dragging != null) {
                        change.consume()
                        center += delta.y
                        reorder()
                    }
                },
                onDragEnd = {
                    dragging = null
                    if (order != day) currentSave(order)
                },
                onDragCancel = {
                    order = day
                    dragging = null
                },
            )
        },
    ) {
        itemsIndexed(visible, key = { _, e -> e.id }) { index, item ->
            val moving = dragging == item.id
            val drag = if (!moving) {
                Modifier
            } else {
                Modifier.zIndex(2f).graphicsLayer {
                    val row = list.layoutInfo.visibleItemsInfo.find { it.key == item.id }
                    if (row != null) translationY = center - row.offset - row.size / 2f
                    shadowElevation = 12.dp.toPx()
                }
            }
            ExerciseRow(
                item,
                drag.background(if (moving) Raised else Ink).semantics {
                    customActions = listOfNotNull(
                        visible.getOrNull(index - 1)?.let {
                            CustomAccessibilityAction(moveUp) {
                                save(day.move(item.id, it.id))
                                true
                            }
                        },
                        visible.getOrNull(index + 1)?.let {
                            CustomAccessibilityAction(moveDown) {
                                save(day.move(item.id, it.id))
                                true
                            }
                        },
                    )
                },
                { open(item, it) },
                showPhoto,
            )
        }
        if (hidden.isNotEmpty()) {
            item("hidden") {
                Row(
                    Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Glyph(Symbol.Hide, Muted, 19)
                    Text(
                        stringResource(R.string.hidden_exercises, hidden.size),
                        Modifier.padding(start = 10.dp).weight(1f),
                        color = Muted,
                    )
                    Glyph(if (expanded) Symbol.Down else Symbol.Next, Muted, 18)
                }
                if (expanded) {
                    hidden.forEach { item ->
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(item.name, Modifier.weight(1f), color = Muted)
                            TextButton(onClick = { save(day.save(item.copy(hidden = false))) }) {
                                Glyph(Symbol.Show, accent, 18)
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.restore))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseRow(item: Exercise, modifier: Modifier, open: (Int?) -> Unit, showPhoto: (String) -> Unit) {
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().clickable { open(null) }
                .heightIn(min = 74.dp).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.weight(1f).padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                item.photo?.let { file ->
                    Photo(file, Modifier.size(36.dp).clip(RoundedCornerShape(9.dp)).clickable { showPhoto(file) })
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    item.name,
                    fontSize = if (narrow) 15.sp else 16.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Column(Modifier.width(weightColumn), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    item.weight?.kg() ?: stringResource(R.string.bodyweight_short),
                    color = if (item.weight == null) Muted else Paper,
                    fontSize = if ((item.weight ?: 0).kg().length > 5) 13.sp else 16.sp,
                    fontWeight = FontWeight.Bold,
                )
                if (item.weight != null) Text(stringResource(R.string.kg), fontSize = 12.sp, color = Muted)
            }
            Column {
                repeat(if (item.alternatingSides) 2 else 1) { side ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val label = stringResource(if (side == 0) R.string.left else R.string.right)
                        if (item.alternatingSides) {
                            Text(
                                label.take(1),
                                Modifier.width(18.dp),
                                color = Muted,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        repeat(3) { column ->
                            val set = item.sets.getOrNull(column)
                            val reps = if (side == 0) set?.reps else item.rightReps?.getOrNull(column)
                            val row = if (item.alternatingSides) {
                                stringResource(R.string.exercise_side, item.name, label)
                            } else {
                                item.name
                            }
                            SetCell(reps, set?.weight, stringResource(R.string.exercise_set, row, column + 1)) {
                                open(side * 3 + column)
                            }
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = Rule, modifier = Modifier.padding(horizontal = 16.dp))
    }
}

@Composable
private fun SetCell(reps: Int?, weight: Int?, description: String, open: () -> Unit) {
    val spokenReps =
        if (reps == null) stringResource(R.string.no_reps) else pluralStringResource(R.plurals.reps, reps, reps)
    val ownWeight = weight?.let { stringResource(R.string.kilograms, it.kg()) }
    Box(
        Modifier.width(setColumn).heightIn(min = 50.dp)
            .semantics {
                contentDescription = description
                stateDescription = listOfNotNull(spokenReps, ownWeight).joinToString()
            }
            .clickable(role = Role.Button, onClick = open).padding(horizontal = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp))
                .background(if (reps == null) Surface else accent.copy(.105f))
                .heightIn(min = 42.dp).padding(vertical = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                reps?.toString() ?: "–",
                color = if (reps == null) Muted else accent,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
            )
            ownWeight?.let { Text(it, fontSize = 10.sp, color = Paper, textAlign = TextAlign.Center) }
        }
    }
}
