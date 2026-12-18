package dev.gym.log

import java.io.ByteArrayOutputStream
import org.junit.Assert.*
import org.junit.Test

class HistoryFileTest {
    private val last = GymDay(listOf(
        Exercise("Press", 37500, 2500, sets = listOf(LiftSet(12), LiftSet(9, 35000), LiftSet())),
        Exercise("Press", 55000, hidden = true),
        Exercise("Push-ups", sets = List(3) { LiftSet(15) }),
    ), "2026-12-12")
    private val prior = GymDay(listOf(Exercise("Squat", 32000)), "2026-12-05")
    private fun Logbook.file() = ByteArrayOutputStream().also { writeHistory(it) }.toByteArray().inputStream()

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

    @Test fun rejectsUnsupportedOrInvalidFiles() {
        val file = Logbook(history = listOf(last)).file().reader().readText()
        for (invalid in listOf("{}", file.replace("37.5", "-37.5"), file.replace("2026-12-12", "bad date"))) {
            assertThrows(Exception::class.java) { Logbook().withHistory(invalid.byteInputStream()) }
        }
    }
}
