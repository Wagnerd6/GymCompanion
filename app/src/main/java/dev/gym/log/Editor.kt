package dev.gym.log

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.dialog
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val draftSaver = Saver<EditorDraft, String>(
    save = { Json.encodeToString(it) }, restore = { Json.decodeFromString(it) },
)

@Composable
fun ExerciseEditor(
    original: Exercise?, initialSet: Int?, live: Boolean, close: () -> Unit,
    save: (Exercise) -> Unit, delete: () -> Unit, hide: () -> Unit,
) {
    var draft by rememberSaveable(stateSaver = draftSaver) { mutableStateOf(EditorDraft.from(original)) }
    var field by rememberSaveable { mutableStateOf(if (initialSet == null) Field.NONE else Field.REPS) }
    var index by rememberSaveable { mutableIntStateOf(initialSet ?: 0) }
    var selected by rememberSaveable { mutableStateOf(true) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val typing = field != Field.NONE
    val editingSet = field == Field.REPS || field == Field.CUSTOM
    val dismiss = { if (typing) field = Field.NONE else close() }

    // Stay inside the activity's inset-aware bounds, including on three-button navigation.
    BackHandler(onBack = dismiss)
    Box(Modifier.fillMaxSize().semantics { dialog() }) {
        Spacer(Modifier.matchParentSize().background(Color.Black.copy(alpha = .64f))
            .pointerInput(typing) { detectTapGestures { dismiss() } })
        val focus = LocalFocusManager.current
        fun select(next: Field, i: Int = index) {
            focus.clearFocus()
            error = null
            field = next
            index = i
            selected = true
        }

        BoxWithConstraints(Modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomCenter) {
            val short = maxHeight < 540.dp
            Column(Modifier.widthIn(max = 520.dp).fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(Surface).pointerInput(Unit) { detectTapGestures { } }
                .padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 16.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Tool(Symbol.Close, "Cancel", Muted, onClick = close)
                    Text(when {
                        typing -> draft.name.ifBlank { "New exercise" }
                        original == null -> "New exercise"
                        else -> "Edit exercise"
                    }, Modifier.weight(1f), fontSize = 20.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (typing) {
                        TextButton(onClick = { select(Field.NONE) }) { Text("Details") }
                    } else if (original != null) {
                        Tool(Symbol.Hide, "Hide for this day", Muted, onClick = hide)
                        Tool(Symbol.Trash, "Delete exercise", Danger) { deleting = true }
                    }
                }
                key(typing) {
                    Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (!typing) {
                            ExerciseDetails(draft, { draft = it; error = null }, { select(it) })
                        }
                        if (editingSet) {
                            Text(if (draft.bodyweight) "Bodyweight" else "Weight   ${draft.weight} kg",
                                Modifier.padding(start = 4.dp).clickable(enabled = !draft.bodyweight) {
                                    select(Field.WEIGHT)
                                }, color = Muted, fontSize = 14.sp)
                        }
                        if (original != null && (!typing || editingSet)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                repeat(3) { i ->
                                    val custom = draft.custom[i].takeIf { it.isNotEmpty() && !draft.bodyweight }
                                    ValueBox("Set ${i + 1}", draft.reps[i].ifEmpty { "–" },
                                        Modifier.weight(1f), active = editingSet && index == i,
                                        note = custom?.let { "$it kg" },
                                        selected = selected && field == Field.REPS && index == i,
                                    ) { select(Field.REPS, i) }
                                }
                            }
                        }
                        if (typing) {
                            when (field) {
                                Field.CUSTOM -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        ValueBox("Set ${index + 1} weight (kg)", draft.custom[index].ifEmpty { "–" },
                                            Modifier.weight(1f), active = true, selected = selected) {
                                            selected = true
                                        }
                                        TextButton(onClick = {
                                            draft = draft.change(Field.CUSTOM, index, "")
                                            select(Field.REPS)
                                        }) { Text("Use main weight", fontSize = 14.sp) }
                                    }
                                }
                                Field.REPS -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text("Reps", Modifier.weight(1f).padding(start = 4.dp), color = Muted)
                                    if (!draft.bodyweight) {
                                        TextButton(onClick = { select(Field.CUSTOM) }) {
                                            Text("Different weight", fontSize = 15.sp)
                                        }
                                    }
                                }
                                else -> ValueBox(if (field == Field.STEP) "Weight step (kg)" else "Weight (kg)",
                                    draft.read(field, index).ifEmpty { "–" }, Modifier.fillMaxWidth(),
                                    active = true, selected = selected) { selected = true }
                            }
                            Keypad(decimal = field != Field.REPS, compact = short, press = { key ->
                                val next = keypadValue(draft.read(field, index), key, selected, field != Field.REPS)
                                draft = draft.change(field, index, next)
                                selected = false
                                error = null
                            })
                        }
                        Spacer(Modifier.height(2.dp))
                    }
                }
                error?.let { Text(it, color = Danger, modifier = Modifier.padding(vertical = 8.dp)) }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (typing) Box(Modifier.weight(1f)) {
                        Action(if (editingSet && index < 2) "Next set" else "Done", primary = false) {
                            if (editingSet && index < 2) select(Field.REPS, index + 1)
                            else select(Field.NONE)
                        }
                    }
                    Box(Modifier.weight(1f)) {
                        Action(if (original == null && !typing) "Add exercise" else "Save") {
                            val issue = draft.error()
                            if (issue == null) save(draft.exercise(original))
                            else {
                                select(Field.NONE)
                                error = issue
                            }
                        }
                    }
                }
            }
        }
        if (deleting) {
            Confirm("Delete ${original?.name}?",
                if (live) "This removes the exercise from this gym day and future days. Past days stay unchanged."
                else "This removes the exercise from this entry only.",
                "Delete", { deleting = false }, delete)
        }
    }
}

@Composable
private fun ExerciseDetails(draft: EditorDraft, change: (EditorDraft) -> Unit, select: (Field) -> Unit) {
    val focus = LocalFocusManager.current
    Row(Modifier.fillMaxWidth().padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = draft.name,
            onValueChange = { change(draft.copy(name = it)) },
            modifier = Modifier.weight(1f),
            label = { Text("Exercise name") }, singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        )
        PhotoPicker(draft.photo) { change(draft.copy(photo = it)) }
    }
    Row(Modifier.fillMaxWidth().clickable(role = Role.Checkbox) {
        change(draft.copy(bodyweight = !draft.bodyweight))
    }, verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = draft.bodyweight, onCheckedChange = null, modifier = Modifier.padding(10.dp))
        Text("Bodyweight")
    }
    if (!draft.bodyweight) {
        val step = draft.step.grams()?.takeIf { it > 0 }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (step != null) Tool(Symbol.Minus, "Decrease weight", accent, true) {
                change(draft.copy(weight = ((draft.weight.grams() ?: 0) - step).coerceAtLeast(0).kg()))
            }
            ValueBox("Weight (kg)", draft.weight.ifEmpty { "–" }, Modifier.weight(1f)) { select(Field.WEIGHT) }
            if (step != null) Tool(Symbol.Plus, "Increase weight", accent, true) {
                val next = (draft.weight.grams() ?: 0) + step
                if (next <= MAX_GRAMS) change(draft.copy(weight = next.kg()))
            }
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { select(Field.STEP) }
            .heightIn(min = 48.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Weight step", Modifier.weight(1f))
            Text(if (step == null) "Optional" else "${step.kg()} kg", color = accent)
            Glyph(Symbol.Next, Muted, 17)
        }
    }
}

@Composable
private fun ValueBox(
    label: String, value: String, modifier: Modifier,
    active: Boolean = false, note: String? = null, selected: Boolean = false, click: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Column(modifier.clip(shape).background(if (active) accent.copy(.08f) else Raised)
        .border(1.5.dp, if (active) accent else Color.Transparent, shape)
        .clickable(role = Role.Button, onClick = click)
        .padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 14.sp, color = if (active) accent else Muted)
        Text(value, Modifier.background(if (selected) accent.copy(.23f) else Color.Transparent,
            RoundedCornerShape(6.dp)).padding(horizontal = 4.dp), fontSize = 23.sp, fontWeight = FontWeight.Bold)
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
                    if (key.isEmpty()) Spacer(mod)
                    else Box(mod.clip(RoundedCornerShape(14.dp)).background(Raised)
                        .semantics { contentDescription = if (key == "erase") "Backspace" else "Key $key" }
                        .clickable(role = Role.Button) { press(key) }, contentAlignment = Alignment.Center) {
                        if (key == "erase") Glyph(Symbol.Erase)
                        else Text(key, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
