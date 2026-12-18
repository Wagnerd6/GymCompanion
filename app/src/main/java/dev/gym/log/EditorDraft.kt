package dev.gym.log

import kotlinx.serialization.Serializable

enum class Field { NONE, WEIGHT, STEP, REPS, CUSTOM }

@Serializable
data class EditorDraft(
    val name: String = "",
    val bodyweight: Boolean = false,
    val weight: String = "",
    val step: String = "",
    val reps: List<String> = emptyList(),
    val custom: List<String> = emptyList(),
    val photo: String? = null,
) {
    companion object {
        fun from(item: Exercise?) = if (item == null) EditorDraft() else EditorDraft(
            name = item.name,
            bodyweight = item.weight == null,
            weight = item.weight?.kg().orEmpty(),
            step = item.step?.kg().orEmpty(),
            reps = item.editorSets().map { it.reps?.toString().orEmpty() },
            custom = item.editorSets().map { it.weight?.kg().orEmpty() },
            photo = item.photo,
        )
    }

    fun read(field: Field, index: Int) = when (field) {
        Field.WEIGHT -> weight
        Field.STEP -> step
        Field.REPS -> reps[index]
        Field.CUSTOM -> custom[index]
        Field.NONE -> ""
    }

    fun change(field: Field, index: Int, value: String): EditorDraft = when (field) {
        Field.WEIGHT -> copy(weight = value)
        Field.STEP -> copy(step = value)
        Field.REPS -> copy(reps = reps.toMutableList().apply { set(index, value) })
        Field.CUSTOM -> copy(custom = custom.toMutableList().apply { set(index, value) })
        Field.NONE -> this
    }

    fun error(): String? = when {
        name.isBlank() -> "Enter an exercise name."
        !bodyweight && weight.grams() == null -> "Enter a weight or select Bodyweight."
        !bodyweight && step.isNotEmpty() && (step.grams() ?: 0) <= 0 -> "Enter a positive step or clear it."
        reps.any { it.isNotEmpty() && it.toIntOrNull() !in 1..999 } -> "Enter 1–999 reps or clear the field."
        else -> null
    }

    fun exercise(original: Exercise?): Exercise {
        require(error() == null)
        val item = original ?: Exercise(name)
        return item.copy(
            name = name.trim(),
            weight = if (bodyweight) null else weight.grams(),
            step = if (bodyweight) null else step.grams(),
            photo = photo,
            sets = reps.mapIndexed { i, value ->
                LiftSet(value.toIntOrNull(), if (bodyweight || value.isEmpty()) null else custom[i].grams())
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
            if (decimal && result.grams() != null || !decimal && result.length <= 3) result else previous
        }
    }
}
