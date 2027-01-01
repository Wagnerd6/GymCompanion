package dev.gym.companion.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutTest {
    private val chestPress = Exercise("Chest press", 30000, 2500)
    private val row = chestPress.copy(sets = listOf(LiftSet(12), LiftSet(9, 25000), LiftSet()))

    @Test fun carryOverTracksLastCompletedSetOnly() {
        assertEquals(25000, row.forNextDay().weight)
        assertEquals(30000, row.copy(sets = row.sets.take(2) + LiftSet(6)).forNextDay().weight)
        assertEquals(30000, row.copy(hidden = true).forNextDay().weight)
        assertNull(Exercise("Push-ups").forNextDay().weight)
        assertTrue(row.forNextDay().sets.isEmpty())
        assertEquals(2500, row.forNextDay().step)
        assertEquals(30000, chestPress.forNextDay().weight)
    }

    @Test fun defaultsAreOnlyForUntouchedRows() {
        val blank = chestPress.copy(sets = List(3) { LiftSet() })
        assertTrue(chestPress.editorSets().all { it.reps == 12 })
        assertTrue(blank.editorSets().all { it.reps == null })
        assertFalse(blank.done)
        assertTrue(row.done)
    }

    @Test fun weightsAreExact() {
        assertEquals(37500, "37.5".grams())
        assertEquals("37.125", 37125.kg())
        assertEquals("0", 0.kg())
        assertEquals("2.5", (250 + 2250).kg())
        assertNull("".grams())
        assertNull("0.0001".grams())
    }

    @Test fun deletingNewestRestoresPreviousWeightsAndSkippedRows() {
        val skipped = Exercise("Crunches", hidden = true)
        val first = GymDay(listOf(skipped, row))
        val latest = GymDay(listOf(Exercise("Press", 45000)), date = first.date)
        val log = Logbook(active = latest, history = listOf(first)).finish()
        val after = log.deletePastDay(latest.id)
        assertEquals(listOf(first), after.history)
        assertEquals(
            listOf(skipped.copy(hidden = false), chestPress.copy(weight = 25000)),
            after.start().active!!.exercises,
        )
        assertTrue(after.deletePastDay(first.id).start().active!!.exercises.isEmpty())
        val corrected = log.update(latest.copy(exercises = emptyList()))
        assertEquals(latest.exercises, corrected.deletePastDay(first.id).routine)
    }

    @Test fun emptyDaysKeepTheRoutine() {
        val finished = Logbook(active = GymDay(), routine = listOf(chestPress)).finish()
        assertEquals(listOf(chestPress), finished.routine)
        val latest = GymDay(listOf(Exercise("Press", 45000)))
        val log = Logbook(history = listOf(latest, GymDay(), GymDay(listOf(chestPress))))
        assertEquals(listOf(chestPress), log.deletePastDay(latest.id).routine)
    }

    @Test fun skipDeleteAndHistoryEditsAreIsolated() {
        val pushUps = Exercise("Push-ups", hidden = true)
        val day = GymDay(listOf(row, pushUps)).move(pushUps.id, row.id)
        val log = Logbook(active = day).finish()
        val corrected = log.update(day.remove(row))
        val next = corrected.start()
        assertTrue(Logbook().start().active!!.exercises.isEmpty())
        assertSame(next, next.start())
        assertEquals(listOf(pushUps.copy(hidden = false), row.forNextDay()), next.active!!.exercises)
        assertEquals(listOf(pushUps), next.history.first().exercises)
        val finished = next.update(next.active.remove(pushUps)).finish().start()
        assertEquals(listOf(row.forNextDay()), finished.active!!.exercises)
        assertEquals(pushUps, finished.history.last().exercises.single())
    }
}
