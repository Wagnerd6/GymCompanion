package dev.gym.companion.data

import androidx.room.Room
import dev.gym.companion.model.Exercise
import dev.gym.companion.model.GymDay
import dev.gym.companion.model.LiftSet
import dev.gym.companion.model.Logbook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class GymDatabaseTest {
    @Test fun deletionPersistsWithoutChangingAnOpenWorkout() {
        val db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), GymDatabase::class.java)
            .allowMainThreadQueries().build()
        try {
            val dao = db.log()
            val previous = GymDay(listOf(Exercise("Row", 35000)))
            val newest = GymDay(listOf(Exercise("Press", 55000)))
            val active = GymDay(listOf(Exercise("Press", 60000, sets = List(3) { LiftSet(9) })))
            val book = Logbook(active, newest.exercises, listOf(newest, previous))
            dao.replace(book)
            dao.save(book, book.deletePastDay(newest.id))
            val restored = dao.read()
            assertEquals(listOf(previous), restored.history)
            assertEquals(previous.exercises, restored.routine)
            assertEquals(active, restored.start().active)
            assertEquals(60000, restored.finish().start().active!!.exercises.single().weight)
            dao.save(restored, restored.deletePastDay(previous.id))
            assertEquals(Logbook(active = active), dao.read())
        } finally {
            db.close()
        }
    }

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
        } finally {
            db.close()
        }
    }
}
