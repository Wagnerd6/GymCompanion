package dev.gym.companion.data

import dev.gym.companion.model.Exercise
import dev.gym.companion.model.GymDay
import dev.gym.companion.model.LiftSet
import dev.gym.companion.model.Logbook
import dev.gym.companion.model.grams
import dev.gym.companion.model.kg
import dev.gym.companion.model.logJson
import dev.gym.companion.model.namedForBothSides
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
                version == 1 && namedForBothSides(name) -> reps
                else -> null
            },
            id = checkedId(id),
            name = name,
            weight = weightKg?.toGrams(),
            step = stepKg?.toGrams(),
            hidden = skipped,
            sets = reps.mapIndexed { i, n -> LiftSet(n, setWeightsKg.getOrNull(i)?.toGrams()) },
        )
    }
}

private fun checkedId(value: String) = value.also { require(UUID.fromString(it).toString() == it) }
private fun Double.toGrams(): Int = requireNotNull(toString().grams())
private val historyJson = Json { prettyPrint = true }

fun Logbook.writeHistory(output: OutputStream) {
    val days = history.map { day ->
        HistoryDay(
            day.id,
            day.date,
            day.exercises.map { e ->
                HistoryRow(
                    e.id, e.name, e.weight?.kg()?.toDouble(), e.sets.map { it.reps },
                    e.hidden, e.step?.kg()?.toDouble(),
                    if (e.sets.any { it.weight != null }) e.sets.map { it.weight?.kg()?.toDouble() } else emptyList(),
                    e.alternatingSides, e.rightReps.orEmpty(),
                )
            },
        )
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
        require(entry.id != active?.id && logJson.encodeToString(entry).toByteArray().size < MAX_ROW)
        entry
    }
    require(incoming.distinctBy { it.id }.size == incoming.size)
    // History files omit photos. Reuse the latest local photo of each machine, or none if it was removed.
    val photos = (history.asReversed().flatMap { it.exercises } + routine + active?.exercises.orEmpty())
        .associate { it.id to it.photo }
    val fresh = incoming.filterNot { it.id in existing }.map { day ->
        day.copy(exercises = day.exercises.map { it.copy(photo = photos[it.id]) })
    }
    if (fresh.isEmpty()) return this
    val combined = (history + fresh).sortedByDescending { LocalDate.parse(it.date) }
    if (combined.first().id in existing || combined.first().exercises.isEmpty()) return copy(history = combined)
    val next = combined.first().exercises.map { it.forNextDay() }
    // A user who already tapped New Gym Day can still start immediately after importing.
    val draft = if (active != null && active.exercises.isEmpty()) active.copy(exercises = next) else active
    return copy(active = draft, routine = next, history = combined)
}
