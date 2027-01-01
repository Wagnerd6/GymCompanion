package dev.gym.companion.data

import dev.gym.companion.model.Exercise
import dev.gym.companion.model.GymDay
import dev.gym.companion.model.LiftSet
import dev.gym.companion.model.Logbook
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryFileTest {
    private val last = GymDay(
        listOf(
            Exercise("Press", 37500, 2500, sets = listOf(LiftSet(12), LiftSet(9, 35000), LiftSet())),
            Exercise("Press", 55000, hidden = true),
            Exercise("Push-ups", sets = List(3) { LiftSet(15) }),
        ),
        "2026-12-12",
    )
    private val prior = GymDay(listOf(Exercise("Squat", 32000)), "2026-12-05")
    private fun Logbook.file() = ByteArrayOutputStream().also { writeHistory(it) }.toByteArray().inputStream()

    @Test fun documentedSampleImportsAndSeedsTheNextWorkout() {
        val sample = requireNotNull(javaClass.getResourceAsStream("/sample-history.json"))
        val book = sample.use { Logbook().withHistory(it) }
        val day = book.history.single()
        assertEquals("2025-03-15", day.date)
        assertEquals(3, day.exercises.count { it.done })
        assertEquals(11, day.exercises.sumOf { it.setCount })
        assertEquals(listOf(12, 10, 9), day.exercises[1].rightReps)
        val next = book.start().active!!.exercises
        assertEquals(listOf(65000, 15000, null, 40000), next.map { it.weight })
        assertTrue(next.all { !it.hidden && it.sets.isEmpty() })
        assertTrue(next[1].alternatingSides)
        assertEquals(book, Logbook().withHistory(book.file()))
    }

    @Test fun roundTripExcludesDraftAndBuildsRoutineFromNewestDay() {
        val history = Logbook(active = GymDay(), history = listOf(prior, last))
        val result = Logbook().withHistory(history.file())
        assertNull(result.active)
        assertEquals(listOf(last, prior), result.history)
        assertEquals(listOf(35000, 55000, null), result.routine.map { it.weight })
        assertTrue(result.routine.all { !it.hidden && it.sets.isEmpty() })
        assertEquals(result.routine, Logbook().start().withHistory(history.file()).active!!.exercises)
        assertSame(result, result.withHistory(history.file()))
    }

    @Test fun mergeKeepsCurrentWorkAndLocalCorrections() {
        val local = Logbook(active = GymDay(listOf(Exercise("Row"))), history = listOf(prior))
        val imported = Logbook(history = listOf(last, prior.copy(exercises = emptyList())))
        val result = local.withHistory(imported.file())
        assertSame(local.active, result.active)
        assertEquals(listOf(last, prior), result.history)
    }

    @Test fun importKeepsLocalPhotosAndRoutine() {
        val (row, curl) = List(2) { Exercise("Machine $it", 20000, photo = "${java.util.UUID.randomUUID()}.jpg") }
        // The photo of the second machine was removed after the earlier day.
        val local = Logbook(
            routine = listOf(row, curl.copy(photo = null)),
            history = listOf(GymDay(listOf(row, curl), "2026-12-01")),
        )
        val result = local.withHistory(Logbook(history = listOf(GymDay(listOf(row, curl), "2026-12-30"))).file())
        assertEquals(listOf(row.photo, null), result.routine.map { it.photo })
        assertEquals(listOf(row.photo, null), result.history.first().exercises.map { it.photo })
        assertEquals(result.routine, result.deletePastDay(result.history.last().id).routine)
        val empty = local.withHistory(Logbook(history = listOf(GymDay(date = "2026-12-30"))).file())
        assertEquals(local.routine, empty.routine)
    }

    @Test fun rejectsUnsupportedOrInvalidFiles() {
        val file = Logbook(history = listOf(last)).file().reader().readText()
        for (invalid in listOf("{}", file.replace("37.5", "-37.5"), file.replace("2026-12-12", "bad date"))) {
            assertThrows(Exception::class.java) { Logbook().withHistory(invalid.byteInputStream()) }
        }
    }
}
