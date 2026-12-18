package dev.gym.log

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.util.UUID

// The date and IDs are computed defaults. Persist them even when a day starts today.
val logJson = Json { encodeDefaults = true }

// Fixed point keeps decimal machine steps exact, including increments such as 1.25 kg.
const val MAX_GRAMS = 9_999_999
fun Int.kg(): String = toBigDecimal().movePointLeft(3).stripTrailingZeros().toPlainString()

fun String.grams(): Int? = toBigDecimalOrNull()
    ?.takeIf { it.scale() in 0..3 && it.signum() >= 0 }
    ?.movePointRight(3)?.takeIf { it <= MAX_GRAMS.toBigDecimal() }?.toInt()

@Serializable
data class LiftSet(val reps: Int? = null, val weight: Int? = null) {
    init {
        require(reps == null || reps in 1..999)
        require(weight == null || (weight in 0..MAX_GRAMS && reps != null))
    }
}

@Serializable
data class Exercise(
    val name: String,
    val weight: Int? = null, // null is bodyweight
    val step: Int? = null,
    val photo: String? = null,
    val id: String = UUID.randomUUID().toString(),
    val hidden: Boolean = false,
    val sets: List<LiftSet> = emptyList(),
) {
    init {
        require(name.isNotBlank())
        require(weight == null || weight in 0..MAX_GRAMS)
        require(step == null || (weight != null && step in 1..MAX_GRAMS))
        require(photo == null || photo.matches(Regex("[0-9a-f-]{36}[.]jpg")))
        require(sets.isEmpty() || sets.size == 3)
        require(weight != null || sets.all { it.weight == null })
    }

    val done get() = !hidden && sets.any { it.reps != null }

    // An untouched row has no sets. An explicitly saved blank row has three empty sets.
    fun editorSets() = sets.ifEmpty { List(3) { LiftSet(12) } }

    fun forNextDay(): Exercise {
        val last = if (hidden) null else sets.lastOrNull { it.reps != null }
        return copy(weight = last?.weight ?: weight, hidden = false, sets = emptyList())
    }
}

@Serializable
data class GymDay(
    val exercises: List<Exercise> = emptyList(),
    val date: String = LocalDate.now().toString(),
    val id: String = UUID.randomUUID().toString(),
) {
    init {
        LocalDate.parse(date)
        require(exercises.distinctBy { it.id }.size == exercises.size)
    }

    fun save(item: Exercise): GymDay {
        val index = exercises.indexOfFirst { it.id == item.id }
        return copy(exercises = exercises.toMutableList().apply {
            if (index < 0) add(item) else set(index, item)
        })
    }

    fun remove(item: Exercise) = copy(exercises = exercises.filterNot { it.id == item.id })

    fun move(id: String, target: String): GymDay {
        val from = exercises.indexOfFirst { it.id == id }
        val to = exercises.indexOfFirst { it.id == target }
        if (from < 0 || to < 0 || from == to) return this
        return copy(exercises = exercises.toMutableList().apply { add(to, removeAt(from)) })
    }
}

@Serializable
data class Logbook(
    val active: GymDay? = null,
    val routine: List<Exercise> = emptyList(),
    val history: List<GymDay> = emptyList(),
) {
    fun start() = if (active == null) copy(active = GymDay(routine)) else this

    fun update(day: GymDay): Logbook = if (day.id == active?.id) copy(active = day)
        else copy(history = history.map { if (it.id == day.id) day else it })

    fun deletePastDay(id: String): Logbook {
        val index = history.indexOfFirst { it.id == id }
        if (index < 0) return this
        val remaining = history.toMutableList().apply { removeAt(index) }
        // History is newest first, including when two workouts share a date.
        val next = if (index == 0) remaining.firstOrNull()?.exercises.orEmpty().map { it.forNextDay() }
            else routine
        return copy(history = remaining, routine = next)
    }

    // Freeze the next routine separately so corrections never rewrite its defaults.
    fun finish(): Logbook {
        val day = requireNotNull(active)
        return Logbook(
            routine = day.exercises.map { it.forNextDay() },
            history = listOf(day) + history,
        )
    }
}
