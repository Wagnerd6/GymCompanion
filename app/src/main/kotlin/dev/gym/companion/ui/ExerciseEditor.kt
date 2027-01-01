package dev.gym.companion.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.dialog
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.gym.companion.R
import dev.gym.companion.model.Exercise
import dev.gym.companion.model.MAX_GRAMS
import dev.gym.companion.model.grams
import dev.gym.companion.model.kg
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private const val EMPTY = "–"

private val draftSaver = Saver<EditorDraft, String>(
    save = { Json.encodeToString(it) },
    restore = { Json.decodeFromString(it) },
)

/** Adds or edits one exercise. Tapping a number opens the keypad for it, and nothing is stored before Save. */
@Composable
fun ExerciseEditor(
    original: Exercise?,
    initialSet: Int?,
    live: Boolean,
    close: () -> Unit,
    save: (Exercise) -> Unit,
    delete: () -> Unit,
    hide: () -> Unit,
) {
    var draft by rememberSaveable(stateSaver = draftSaver) { mutableStateOf(EditorDraft.from(original)) }
    var field by rememberSaveable { mutableStateOf(if (initialSet == null) Field.NONE else Field.REPS) }
    var cell by rememberSaveable { mutableIntStateOf(initialSet ?: 0) }
    var selected by rememberSaveable { mutableStateOf(true) } // The next key replaces the whole number.
    var issue by rememberSaveable { mutableStateOf<Issue?>(null) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    var merging by rememberSaveable { mutableStateOf(false) }
    val typing = field != Field.NONE
    val editingSet = field == Field.REPS || field == Field.CUSTOM
    val focus = LocalFocusManager.current

    fun change(next: EditorDraft) {
        draft = next
        issue = null
    }

    fun select(next: Field, nextCell: Int = cell) {
        focus.clearFocus()
        issue = null
        field = next
        cell = nextCell
        selected = true
    }

    fun press(key: String) {
        val decimal = field != Field.REPS
        change(draft.change(field, cell, keypadValue(draft.read(field, cell), key, selected, decimal)))
        selected = false
    }

    fun submit() {
        val problem = draft.issue()
        val dropsRightSide = original?.alternatingSides == true && !draft.alternatingSides &&
            draft.rightReps != draft.reps
        when {
            problem != null -> {
                select(Field.NONE)
                issue = problem
            }

            dropsRightSide -> merging = true

            else -> save(draft.exercise(original))
        }
    }

    val dismiss = { if (typing) field = Field.NONE else close() }
    BackHandler(onBack = dismiss)
    Sheet(dismiss) { compact ->
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Tool(Symbol.Close, stringResource(R.string.cancel), Muted, onClick = close)
            val title = stringResource(if (original == null) R.string.new_exercise else R.string.edit_exercise)
            Text(
                if (typing) draft.name.ifBlank { stringResource(R.string.new_exercise) } else title,
                Modifier.weight(1f),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (typing) {
                TextButton(onClick = { select(Field.NONE) }) { Text(stringResource(R.string.details)) }
            } else if (original != null) {
                Tool(Symbol.Hide, stringResource(R.string.hide_exercise), Muted, onClick = hide)
                Tool(Symbol.Trash, stringResource(R.string.delete_exercise), Danger) { deleting = true }
            }
        }
        key(typing) {
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (!typing) ExerciseDetails(draft, ::change) { select(it) }
                if (editingSet) MainWeight(draft) { select(Field.WEIGHT) }
                if (original != null && (!typing || editingSet)) {
                    SetCells(
                        draft,
                        active = cell.takeIf { editingSet },
                        selected = selected && field == Field.REPS,
                    ) { select(Field.REPS, it) }
                }
                when (field) {
                    Field.NONE -> {}

                    Field.REPS -> RepsHeader(draft) { select(Field.CUSTOM) }

                    Field.CUSTOM -> SetWeight(
                        draft,
                        cell,
                        selected,
                        select = { selected = true },
                        clear = {
                            draft = draft.change(Field.CUSTOM, cell, "")
                            select(Field.REPS)
                        },
                    )

                    Field.WEIGHT, Field.STEP -> ValueBox(
                        stringResource(if (field == Field.STEP) R.string.weight_step_kg else R.string.weight_kg),
                        draft.read(field, cell).ifEmpty { EMPTY },
                        Modifier.fillMaxWidth(),
                        active = true,
                        selected = selected,
                    ) { selected = true }
                }
                if (typing) Keypad(decimal = field != Field.REPS, compact = compact, press = ::press)
                Spacer(Modifier.height(2.dp))
            }
        }
        issue?.let { Text(stringResource(it.message), Modifier.padding(vertical = 8.dp), color = Danger) }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (typing) {
                val next = if (editingSet) draft.nextCell(cell) else null
                val label = when {
                    next == null -> R.string.done
                    next >= 3 -> R.string.next_side
                    else -> R.string.next_set
                }
                Box(Modifier.weight(1f)) {
                    Action(stringResource(label), primary = false) {
                        if (next == null) select(Field.NONE) else select(Field.REPS, next)
                    }
                }
            }
            Box(Modifier.weight(1f)) {
                val adding = original == null && !typing
                Action(stringResource(if (adding) R.string.add_exercise else R.string.save), onClick = ::submit)
            }
        }
    }
    if (merging) {
        Confirm(
            title = stringResource(R.string.one_side_title),
            text = stringResource(R.string.one_side_text),
            action = stringResource(R.string.one_side_confirm),
            close = { merging = false },
            confirm = { save(draft.exercise(original)) },
        )
    }
    if (deleting && original != null) {
        Confirm(
            title = stringResource(R.string.delete_exercise_title, original.name),
            text = stringResource(if (live) R.string.delete_exercise_live else R.string.delete_exercise_past),
            action = stringResource(R.string.delete),
            close = { deleting = false },
            confirm = delete,
        )
    }
}

/**
 * A bottom sheet inside the activity. A separate dialog window would not get the activity's insets,
 * which once hid the buttons behind three-button navigation.
 */
@Composable
private fun Sheet(dismiss: () -> Unit, content: @Composable ColumnScope.(compact: Boolean) -> Unit) {
    val currentDismiss by rememberUpdatedState(dismiss)
    BoxWithConstraints(Modifier.fillMaxSize().semantics { dialog() }, contentAlignment = Alignment.BottomCenter) {
        val compact = maxHeight < 540.dp
        Spacer(
            Modifier.matchParentSize().background(Color.Black.copy(alpha = .64f))
                .pointerInput(Unit) { detectTapGestures { currentDismiss() } },
        )
        Column(
            Modifier.widthIn(max = 520.dp).fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(Surface).pointerInput(Unit) { detectTapGestures { } }
                .padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 16.dp),
        ) { content(compact) }
    }
}

@Composable
private fun ExerciseDetails(draft: EditorDraft, change: (EditorDraft) -> Unit, select: (Field) -> Unit) {
    val focus = LocalFocusManager.current
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = draft.name,
            onValueChange = { change(draft.copy(name = it)) },
            modifier = Modifier.weight(1f),
            label = { Text(stringResource(R.string.exercise_name)) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        )
        PhotoPicker(draft.photo) { change(draft.copy(photo = it)) }
    }
    val step = draft.step.grams()?.takeIf { it > 0 }
    if (!draft.bodyweight) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (step != null) {
                Tool(Symbol.Minus, stringResource(R.string.decrease_weight), accent, true) {
                    change(draft.copy(weight = ((draft.weight.grams() ?: 0) - step).coerceAtLeast(0).kg()))
                }
            }
            ValueBox(
                stringResource(R.string.weight_kg),
                draft.weight.ifEmpty { EMPTY },
                Modifier.weight(1f),
            ) { select(Field.WEIGHT) }
            if (step != null) {
                Tool(Symbol.Plus, stringResource(R.string.increase_weight), accent, true) {
                    val next = (draft.weight.grams() ?: 0) + step
                    if (next <= MAX_GRAMS) change(draft.copy(weight = next.kg()))
                }
            }
        }
    }
    Column {
        ExerciseOption(stringResource(R.string.bodyweight), draft.bodyweight) { change(draft.copy(bodyweight = it)) }
        ExerciseOption(stringResource(R.string.alternating_sides), draft.alternatingSides) {
            change(draft.toggleSides())
        }
    }
    if (!draft.bodyweight) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { select(Field.STEP) }
                .heightIn(min = 48.dp).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.weight_step), Modifier.weight(1f))
            Text(
                if (step == null) stringResource(R.string.optional) else stringResource(R.string.kilograms, step.kg()),
                color = accent,
            )
            Glyph(Symbol.Next, Muted, 17)
        }
    }
}

@Composable
private fun ExerciseOption(label: String, checked: Boolean, change: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(checked, role = Role.Checkbox, onValueChange = change),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked, onCheckedChange = null, modifier = Modifier.padding(10.dp))
        Text(label)
    }
}

/** The weight used by every set without its own weight. */
@Composable
private fun MainWeight(draft: EditorDraft, edit: () -> Unit) {
    val weight = stringResource(R.string.weight) + "   " + stringResource(R.string.kilograms, draft.weight)
    Text(
        if (draft.bodyweight) stringResource(R.string.bodyweight) else weight,
        Modifier.padding(start = 4.dp).clickable(enabled = !draft.bodyweight, onClick = edit),
        color = Muted,
        fontSize = 14.sp,
    )
}

/** One row of three sets, or a left and a right row. See [EditorDraft.nextCell] for the numbering. */
@Composable
private fun SetCells(draft: EditorDraft, active: Int?, selected: Boolean, select: (Int) -> Unit) {
    repeat(if (draft.alternatingSides) 2 else 1) { side ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (draft.alternatingSides) {
                Text(
                    stringResource(if (side == 0) R.string.left else R.string.right),
                    Modifier.width(40.dp),
                    fontSize = 14.sp,
                    color = Muted,
                    fontWeight = FontWeight.Bold,
                )
            }
            repeat(3) { column ->
                val cell = side * 3 + column
                val ownWeight = draft.custom[column].takeIf { it.isNotEmpty() && !draft.bodyweight }
                ValueBox(
                    stringResource(R.string.set_number, column + 1),
                    draft.read(Field.REPS, cell).ifEmpty { EMPTY },
                    Modifier.weight(1f),
                    active = active == cell,
                    note = ownWeight?.let { stringResource(R.string.kilograms, it) },
                    selected = selected && active == cell,
                ) { select(cell) }
            }
        }
    }
}

@Composable
private fun RepsHeader(draft: EditorDraft, editWeight: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.reps_label), Modifier.weight(1f).padding(start = 4.dp), color = Muted)
        if (!draft.bodyweight) {
            TextButton(onClick = editWeight) { Text(stringResource(R.string.different_weight), fontSize = 15.sp) }
        }
    }
}

@Composable
private fun SetWeight(draft: EditorDraft, cell: Int, selected: Boolean, select: () -> Unit, clear: () -> Unit) {
    if (draft.alternatingSides) {
        Text(stringResource(R.string.weight_both_sides), color = Muted, fontSize = 14.sp)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        ValueBox(
            stringResource(R.string.set_weight_kg, cell % 3 + 1),
            draft.read(Field.CUSTOM, cell).ifEmpty { EMPTY },
            Modifier.weight(1f),
            active = true,
            selected = selected,
            click = select,
        )
        TextButton(onClick = clear) { Text(stringResource(R.string.use_main_weight), fontSize = 14.sp) }
    }
}

@Composable
private fun ValueBox(
    label: String,
    value: String,
    modifier: Modifier,
    active: Boolean = false,
    note: String? = null,
    selected: Boolean = false,
    click: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier.clip(shape).background(if (active) accent.copy(.08f) else Raised)
            .border(1.5.dp, if (active) accent else Color.Transparent, shape)
            .clickable(role = Role.Button, onClick = click)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, fontSize = 14.sp, color = if (active) accent else Muted)
        Text(
            value,
            Modifier.background(
                if (selected) accent.copy(.23f) else Color.Transparent,
                RoundedCornerShape(6.dp),
            ).padding(horizontal = 4.dp),
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold,
        )
        if (note != null) Text(note, color = accent, fontSize = 13.sp)
    }
}

@Composable
private fun Keypad(decimal: Boolean, compact: Boolean, press: (String) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", if (decimal) "." else "", "0", "erase")
        keys.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { key ->
                    val mod = Modifier.weight(1f).heightIn(min = if (compact) 46.dp else 54.dp)
                    if (key.isEmpty()) {
                        Spacer(mod)
                    } else {
                        val label = when (key) {
                            "erase" -> stringResource(R.string.key_erase)
                            else -> stringResource(R.string.key_digit, key)
                        }
                        Box(
                            mod.clip(RoundedCornerShape(14.dp)).background(Raised)
                                .semantics { contentDescription = label }
                                .clickable(role = Role.Button) { press(key) },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (key == "erase") {
                                Glyph(Symbol.Erase)
                            } else {
                                Text(key, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
