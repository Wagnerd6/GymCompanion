package dev.gym.companion.ui

import androidx.annotation.StringRes
import dev.gym.companion.R
import dev.gym.companion.model.Exercise
import dev.gym.companion.model.LiftSet
import dev.gym.companion.model.grams
import dev.gym.companion.model.kg
import kotlinx.serialization.Serializable

enum class Field { NONE, WEIGHT, STEP, REPS, CUSTOM }

/** Why a draft can't be saved yet. */
enum class Issue(@StringRes val message: Int) {
    NAME(R.string.issue_name),
    WEIGHT(R.string.issue_weight),
    STEP(R.string.issue_step),
    REPS(R.string.issue_reps),
}

@Serializable
data class EditorDraft(
    val name: String = "",
    val bodyweight: Boolean = false,
    val weight: String = "",
    val step: String = "",
    val reps: List<String> = emptyList(),
    val custom: List<String> = emptyList(),
    val photo: String? = null,
    val alternatingSides: Boolean = false,
    val rightReps: List<String> = emptyList(),
) {
    companion object {
        fun from(item: Exercise?) = if (item == null) {
            EditorDraft()
        } else {
            EditorDraft(
                name = item.name,
                bodyweight = item.weight == null,
                weight = item.weight?.kg().orEmpty(),
                step = item.step?.kg().orEmpty(),
                reps = item.editorSets().map { it.reps?.toString().orEmpty() },
                custom = item.editorSets().map { it.weight?.kg().orEmpty() },
                photo = item.photo,
                alternatingSides = item.alternatingSides,
                rightReps = item.rightReps?.ifEmpty { List(3) { 12 } }?.map { it?.toString().orEmpty() }.orEmpty(),
            )
        }
    }

    fun toggleSides() = copy(
        alternatingSides = !alternatingSides,
        rightReps = rightReps.ifEmpty { reps },
    )

    // Cells 0..2 are left, 3..5 right. Both rows use the same three weight overrides.
    fun nextCell(index: Int): Int? = when {
        !alternatingSides -> (index + 1).takeIf { it < 3 }
        index < 3 -> index + 3
        index < 5 -> index - 2
        else -> null
    }

    fun read(field: Field, index: Int) = when (field) {
        Field.WEIGHT -> weight
        Field.STEP -> step
        Field.REPS -> if (index < 3) reps[index] else rightReps[index - 3]
        Field.CUSTOM -> custom[index % 3]
        Field.NONE -> ""
    }

    fun change(field: Field, index: Int, value: String): EditorDraft = when (field) {
        Field.WEIGHT -> copy(weight = value)

        Field.STEP -> copy(step = value)

        Field.REPS -> if (index < 3) {
            copy(reps = reps.toMutableList().apply { set(index, value) })
        } else {
            copy(rightReps = rightReps.toMutableList().apply { set(index - 3, value) })
        }

        Field.CUSTOM -> copy(custom = custom.toMutableList().apply { set(index % 3, value) })

        Field.NONE -> this
    }

    fun issue(): Issue? = when {
        name.isBlank() -> Issue.NAME
        !bodyweight && weight.grams() == null -> Issue.WEIGHT
        !bodyweight && step.isNotEmpty() && (step.grams() ?: 0) <= 0 -> Issue.STEP
        enteredReps().any { it.isNotEmpty() && it.toIntOrNull() !in 1..999 } -> Issue.REPS
        else -> null
    }

    private fun enteredReps() = if (alternatingSides) reps + rightReps else reps

    fun exercise(original: Exercise?): Exercise {
        require(issue() == null)
        val item = original ?: Exercise(name)
        return item.copy(
            name = name.trim(),
            weight = if (bodyweight) null else weight.grams(),
            step = if (bodyweight) null else step.grams(),
            photo = photo,
            rightReps = if (alternatingSides) rightReps.map { it.toIntOrNull() } else null,
            sets = reps.mapIndexed { i, value ->
                val logged = value.isNotEmpty() || (alternatingSides && rightReps[i].isNotEmpty())
                LiftSet(value.toIntOrNull(), if (!bodyweight && logged) custom[i].grams() else null)
            },
        )
    }
}

fun keypadValue(previous: String, key: String, selected: Boolean, decimal: Boolean): String {
    val old = if (selected) "" else previous
    return when (key) {
        "erase" -> old.dropLast(1)

        "." -> if (!decimal || '.' in old) previous else old.ifEmpty { "0" } + "."

        else -> {
            val result = (if (old == "0") "" else old) + key
            val fits = if (decimal) result.grams() != null else result.length <= 3
            if (fits) result else previous
        }
    }
}
