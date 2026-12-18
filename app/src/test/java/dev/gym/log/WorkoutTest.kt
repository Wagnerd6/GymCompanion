package dev.gym.log

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import androidx.room.Room
import org.robolectric.RuntimeEnvironment

class WorkoutTest {
    private val butterfly = Exercise("Chest press", 30000, 2500)
    private val row = butterfly.copy(sets = listOf(LiftSet(12), LiftSet(9, 25000), LiftSet()))

    @Test fun carryOverTracksLastCompletedSetOnly() {
        assertEquals(25000, row.forNextDay().weight)
        assertEquals(30000, row.copy(sets = row.sets.take(2) + LiftSet(6)).forNextDay().weight)
        assertEquals(30000, row.copy(hidden = true).forNextDay().weight)
        assertNull(Exercise("Push-ups").forNextDay().weight)
        assertTrue(row.forNextDay().sets.isEmpty())
        assertEquals(2500, row.forNextDay().step)
        assertEquals(30000, butterfly.forNextDay().weight)
    }

    @Test fun defaultsAreOnlyForUntouchedRows() {
        val blank = butterfly.copy(sets = List(3) { LiftSet() })
        assertTrue(butterfly.editorSets().all { it.reps == 12 })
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

    @Test fun skipDeleteAndHistoryEditsAreIsolated() {
        val sit = Exercise("Push-ups", hidden = true)
        val day = GymDay(listOf(row, sit)).move(sit.id, row.id)
        val log = Logbook(active = day).finish()
        val corrected = log.update(day.remove(row))
        val next = corrected.start()
        assertTrue(Logbook().start().active!!.exercises.isEmpty())
        assertSame(next, next.start())
        assertEquals(listOf(sit.copy(hidden = false), row.forNextDay()), next.active!!.exercises)
        assertEquals(listOf(sit), next.history.first().exercises)
        val finished = next.update(next.active.remove(sit)).finish().start()
        assertEquals(listOf(row.forNextDay()), finished.active!!.exercises)
        assertEquals(sit, finished.history.last().exercises.single())
    }
}

@RunWith(RobolectricTestRunner::class)
class DatabaseTest {
    @Test fun resumeFinishAndCorrectWithoutChangingRoutine() {
        val db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), GymDatabase::class.java)
            .allowMainThreadQueries().build()
        try {
            val dao = db.log()
            val old = GymDay(listOf(Exercise("Row", 35000)))
            val first = Logbook(active = old)
            dao.save(Logbook(), first)
            assertEquals(first, dao.read())
            dao.save(first, first.finish())
            val second = dao.read().start()
            dao.save(dao.read(), second)
            dao.save(second, second.finish())
            val saved = dao.read()
            assertNull(saved.active)
            assertEquals(listOf(second.active, old), saved.history)
            dao.save(saved, saved.update(old.copy(exercises = emptyList())))
            assertTrue(dao.read().history.last().exercises.isEmpty())
            assertEquals(old.exercises, dao.read().start().active!!.exercises)
        } finally { db.close() }
    }
}
