package dev.gym.companion.model

import dev.gym.companion.data.withHistory
import dev.gym.companion.data.writeHistory
import dev.gym.companion.ui.EditorDraft
import dev.gym.companion.ui.Field
import java.io.ByteArrayOutputStream
import java.util.UUID
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class AlternatingTest {
    @Test fun alternatingDraftUsesIndependentRepsAndSharedOverrides() {
        val added = EditorDraft(name = "Press", weight = "35", step = "2.5").toggleSides().exercise(null)
        assertTrue(added.alternatingSides)
        assertTrue(added.sets.isEmpty())
        assertFalse(added.done)
        val first = EditorDraft.from(added)
        assertEquals(List(3) { "12" }, first.reps)
        assertEquals(first.reps, first.rightReps)
        assertEquals(listOf(0, 3, 1, 4, 2, 5), generateSequence(0, first::nextCell).toList())
        val edit = first.change(Field.REPS, 3, "8").change(Field.REPS, 2, "")
            .change(Field.CUSTOM, 5, "37.5")
        assertEquals("37.5", edit.read(Field.CUSTOM, 2))
        val saved = edit.exercise(added)
        assertEquals(listOf(12, 12, null), saved.sets.map { it.reps })
        assertEquals(listOf(8, 12, 12), saved.rightReps)
        assertEquals(5, saved.setCount)
        assertEquals(37500, saved.forNextDay().weight)
        assertEquals(2500, saved.forNextDay().step)
        assertTrue(saved.forNextDay().alternatingSides)
        assertFalse(saved.forNextDay().done)
        assertEquals(edit, EditorDraft.from(saved))
        assertEquals(edit, edit.toggleSides().toggleSides())
        assertNull(edit.toggleSides().exercise(saved).rightReps)
        assertNull(edit.copy(bodyweight = true).exercise(saved).sets.last().weight)
    }

    @Test fun rightOnlyAndBlankBodyweightRowsSurviveReopening() {
        val day = Exercise("Lunge", rightReps = emptyList())
        val blank = (0..5).fold(EditorDraft.from(day)) { d, i -> d.change(Field.REPS, i, "") }
        assertFalse(blank.exercise(day).done)
        assertEquals(blank, EditorDraft.from(blank.exercise(day)))
        val one = blank.change(Field.REPS, 4, "7").exercise(day)
        assertTrue(one.done)
        assertEquals(1, one.setCount)
        assertNull(one.forNextDay().weight)
        assertEquals(listOf(null, 7, null), one.rightReps)
    }

    @Test fun oldDataNamesTheSidesWhileNewDataStatesThem() {
        val old = """{"name":"Cable row LR","weight":35000,"sets":[{"reps":12},{"reps":15},{"reps":15}]}"""
        val migrated = logJson.decodeFromString<Exercise>(old)
        assertEquals(listOf(12, 15, 15), migrated.rightReps)
        assertEquals(35000, migrated.weight)
        assertFalse(logJson.decodeFromString<Exercise>("""{"name":"Cable row"}""").alternatingSides)
        val single = migrated.copy(rightReps = null)
        assertFalse(logJson.decodeFromString<Exercise>(logJson.encodeToString(single)).alternatingSides)
    }

    @Test fun historyKeepsBothRowsAndLoadsOldFiles() {
        val legacy = """{"version":1,"days":[{"id":"${UUID.randomUUID()}","date":"2026-12-12",
            "exercises":[{"id":"${UUID.randomUUID()}","name":"Side plank LR","weightKg":null,"reps":[15,15,15]}]}]}"""
        val log = Logbook().withHistory(legacy.byteInputStream())
        val day = log.history.single()
        val exercise = day.exercises.single()
        assertEquals(listOf(15, 15, 15), exercise.rightReps)
        assertTrue(log.start().active!!.exercises.single().alternatingSides)
        val corrected = log.update(day.save(exercise.copy(rightReps = listOf(14, null, 9))))
        val out = ByteArrayOutputStream()
        corrected.writeHistory(out)
        assertEquals(corrected, Logbook().withHistory(out.toByteArray().inputStream()))
        assertThrows(IllegalArgumentException::class.java) { exercise.copy(rightReps = listOf(12)) }
    }
}
