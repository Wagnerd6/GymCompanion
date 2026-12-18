package dev.gym.log

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import java.io.InputStream
import java.io.OutputStream
import java.time.LocalDate
import java.util.UUID
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

// Keep the portable workout format independent of the database and local photo paths.
@Serializable
private data class HistoryFile(val version: Int, val days: List<HistoryDay>)

@Serializable
private data class HistoryDay(val id: String, val date: String, val exercises: List<HistoryRow>)

@Serializable
private data class HistoryRow(
    val id: String,
    val name: String,
    val weightKg: Double?,
    val reps: List<Int?>,
    val skipped: Boolean = false,
    val stepKg: Double? = null,
    val setWeightsKg: List<Double?> = emptyList(),
    val alternatingSides: Boolean = false,
    val rightReps: List<Int?> = emptyList(),
) {
    fun exercise(version: Int): Exercise {
        require(reps.isEmpty() || reps.size == 3)
        require(setWeightsKg.isEmpty() || setWeightsKg.size == reps.size)
        require(alternatingSides || rightReps.isEmpty())
        return Exercise(
            rightReps = when {
                alternatingSides -> rightReps
                version == 1 && legacyAlternating(name) -> reps
                else -> null
            },
            id = checkedId(id), name = name, weight = weightKg?.toGrams(), step = stepKg?.toGrams(),
            hidden = skipped, sets = reps.mapIndexed { i, n -> LiftSet(n, setWeightsKg.getOrNull(i)?.toGrams()) },
        )
    }
}

private fun checkedId(value: String) = value.also { require(UUID.fromString(it).toString() == it) }
private fun Double.toGrams(): Int = requireNotNull(toString().grams())
private val historyJson = Json { prettyPrint = true }

fun Logbook.writeHistory(output: OutputStream) {
    val days = history.map { day ->
        HistoryDay(day.id, day.date, day.exercises.map { e ->
            HistoryRow(e.id, e.name, e.weight?.kg()?.toDouble(), e.sets.map { it.reps },
                e.hidden, e.step?.kg()?.toDouble(),
                if (e.sets.any { it.weight != null }) e.sets.map { it.weight?.kg()?.toDouble() } else emptyList(),
                e.alternatingSides, e.rightReps.orEmpty())
        })
    }
    val bytes = historyJson.encodeToString(HistoryFile(2, days)).toByteArray()
    require(bytes.size <= MAX_LOG)
    output.write(bytes)
}

fun Logbook.withHistory(input: InputStream): Logbook {
    val file = historyJson.decodeFromString<HistoryFile>(input.readLimited(MAX_LOG).decodeToString())
    require(file.version in 1..2)
    val existing = history.mapTo(mutableSetOf()) { it.id }
    val incoming = file.days.map { day ->
        val entry = GymDay(day.exercises.map { it.exercise(file.version) }, day.date, checkedId(day.id))
        require(entry.id != active?.id && logJson.encodeToString(entry).toByteArray().size < 1_000_000)
        entry
    }
    require(incoming.distinctBy { it.id }.size == incoming.size)
    val fresh = incoming.filterNot { it.id in existing }
    if (fresh.isEmpty()) return this
    val combined = (history + fresh).sortedByDescending { LocalDate.parse(it.date) }
    if (combined.first().id in existing) return copy(history = combined)
    val next = combined.first().exercises.map { it.forNextDay() }
    // A user who already tapped New Gym Day can still start immediately after importing.
    val draft = if (active != null && active.exercises.isEmpty()) active.copy(exercises = next) else active
    return copy(active = draft, routine = next, history = combined)
}

@Composable
fun HistoryActions(vm: GymModel) {
    val ctx = LocalContext.current
    var pending by remember { mutableStateOf<Uri?>(null) }
    fun notify(message: String) = Toast.makeText(ctx, message, Toast.LENGTH_LONG).show()
    val export = rememberLauncherForActivityResult(CreateDocument("application/json")) { file ->
        if (file != null) vm.exportHistory(file) { notify("History exported") }
    }
    val import = rememberLauncherForActivityResult(OpenDocument()) { pending = it }
    Row(Modifier.fillMaxWidth()) {
        TextButton(enabled = !vm.busy, modifier = Modifier.weight(1f),
            onClick = { import.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }) {
            Text("Import history")
        }
        TextButton(enabled = !vm.busy, modifier = Modifier.weight(1f),
            onClick = { export.launch("GymCompanion-History-${LocalDate.now()}.json") }) {
            Text("Export history")
        }
    }
    pending?.let { uri ->
        Confirm("Import history?", "Add new days from this file. Existing entries and any exercises in your current workout will be kept.",
            "Import", { pending = null }) {
            pending = null
            vm.importHistory(uri) { count ->
                notify(if (count == 0) "No new gym days" else "Imported ${countLabel(count, "gym day")}")
            }
        }
    }
}
