package dev.gym.companion.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.center
import androidx.compose.ui.test.down
import androidx.compose.ui.test.moveBy
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.up
import dev.gym.companion.model.Exercise
import dev.gym.companion.model.Logbook
import org.junit.Before
import org.junit.Test

class ExerciseListTest : AppTest() {
    @Before fun openRoutine() {
        open(Logbook(routine = listOf("Push-ups", "Squat", "Calf raise").map { Exercise(it) }))
        click("New Gym Day")
        waitFor("Push-ups")
    }

    private fun top(name: String) = ui.onNodeWithText(name).fetchSemanticsNode().boundsInRoot.top

    private fun waitForOrder(vararg names: String) = ui.waitUntil(5000) { names.toList() == names.sortedBy { top(it) } }

    @Test fun holdAndDragChangesTheOrderForGood() {
        waitForOrder("Push-ups", "Squat", "Calf raise")
        val distance = top("Squat") - top("Push-ups")
        ui.mainClock.autoAdvance = false
        val row = ui.onNodeWithText("Push-ups")
        row.performTouchInput { down(center) }
        ui.mainClock.advanceTimeBy(800) // Long press
        row.performTouchInput {
            repeat(6) { moveBy(Offset(0f, distance / 6), 32) }
            up()
        }
        ui.mainClock.autoAdvance = true
        waitForOrder("Squat", "Push-ups", "Calf raise")
        finishDay()
        click("New Gym Day")
        waitFor("Push-ups")
        waitForOrder("Squat", "Push-ups", "Calf raise")
    }

    @Test fun hiddenExerciseReturnsOnRequestOrNextTime() {
        click("Squat")
        tool("Hide for this day")
        click("Hidden (1)")
        click("Restore")
        waitForSet("Squat, set 1", "No reps")
        click("Squat")
        tool("Hide for this day")
        waitFor("Hidden (1)")
        finishDay()
        click("New Gym Day")
        waitForSet("Squat, set 1", "No reps")
    }

    @Test fun deletedExerciseStaysAwayNextTime() {
        click("Squat")
        tool("Delete exercise")
        submit("Delete")
        finishDay()
        click("New Gym Day")
        waitFor("Calf raise")
        ui.onNodeWithText("Squat").assertDoesNotExist()
    }
}
