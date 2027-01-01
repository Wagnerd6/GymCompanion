package dev.gym.companion.ui

import dev.gym.companion.model.Exercise
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorDraftTest {
    @Test fun replaceOrClearOnFirstKey() {
        assertEquals("9", keypadValue("12", "9", true, false))
        assertEquals("", keypadValue("12", "erase", true, false))
        assertEquals("0.", keypadValue("12", ".", true, true))
        assertEquals("37.5", keypadValue("37.", "5", false, true))
        assertEquals("37.5", keypadValue("37.5", ".", false, true))
        assertEquals("37", keypadValue("37", ".", false, false))
    }

    @Test fun bodyweightDropsStepAndOverrides() {
        val exercise = Exercise("Pull-ups", 5000, 2500)
        val edited = EditorDraft.from(exercise)
            .change(Field.CUSTOM, 0, "7.5")
            .change(Field.REPS, 2, "")
            .copy(bodyweight = true)
            .exercise(exercise)
        assertNull(edited.step)
        assertNull(edited.weight)
        assertNull(edited.sets.first().weight)
        assertNull(edited.sets.last().reps)
        assertEquals(exercise.id, edited.id)
    }

    @Test fun addDoesNotLogReps() {
        val draft = EditorDraft.from(null).copy(name = "Leg press", weight = "85")
        assertTrue(draft.exercise(null).sets.isEmpty())
        assertNull(draft.exercise(null).step)
        assertEquals(Issue.STEP, draft.copy(step = "0").issue())
        assertEquals(Issue.WEIGHT, draft.copy(weight = "").issue())
    }
}
