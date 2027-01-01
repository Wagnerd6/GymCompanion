package dev.gym.companion.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import dev.gym.companion.model.Exercise
import dev.gym.companion.model.GymDay
import dev.gym.companion.model.LiftSet
import dev.gym.companion.model.Logbook
import org.junit.Test
import org.robolectric.annotation.Config

/** From an empty app to the next workout, on the oldest and the newest supported Android version. */
@Config(sdk = [26, 37])
class WorkoutFlowTest : AppTest() {
    private val legPress = Exercise("Leg press", 70_000, step = 5_000)
    private val november2 = GymDay(listOf(legPress.copy(sets = List(3) { LiftSet(12) })), "2026-11-02")
    private val november9 = GymDay(listOf(legPress.copy(sets = List(3) { LiftSet(10) })), "2026-11-09")

    @Test fun firstWorkoutCanBePausedAndFinished() {
        click("New Gym Day")
        waitFor("No exercises yet")
        tool("Add exercise")
        type("Push-ups")
        click("Bodyweight")
        submit("Add exercise")
        tool("Add exercise")
        type("Leg press")
        click("Weight (kg)")
        keys("70")
        click("Done")
        submit("Add exercise")
        waitForSet("Leg press, set 1", "No reps")

        click("Push-ups")
        submit("Save")
        waitForSet("Push-ups, set 3", "12 reps")
        tool("Back")
        waitFor("1 of 2 exercises logged")
        click("Continue Gym Day")

        finishDay()
        click("History")
        waitFor("1 exercise  ·  3 sets")
    }

    @Test fun nextDayStartsWithTheLastUsedWeightAndBlankSets() {
        open(Logbook(routine = listOf(legPress)))
        click("New Gym Day")
        tool("Leg press, set 2")
        keys("9")
        click("Next set")
        keys("8")
        click("Different weight")
        keys("65")
        submit("Save")
        waitForSet("Leg press, set 1", "12 reps")
        waitForSet("Leg press, set 2", "9 reps")
        waitForSet("Leg press, set 3", "8 reps, 65 kg")

        finishDay()
        click("New Gym Day")
        waitForSet("Leg press, set 3", "No reps")
        ui.onNodeWithText("65").assertIsDisplayed()
        click("Leg press")
        tool("Increase weight")
        ui.onNodeWithText("70").assertIsDisplayed()
        tool("Cancel")
        waitForClose()
        ui.onNodeWithText("65").assertIsDisplayed()
    }

    @Test fun correctingAPastDayLeavesTheRoutineAlone() {
        open(Logbook(routine = listOf(legPress), history = listOf(november2)))
        click("History")
        click("Mon, Nov 2, 2026")
        tool("Leg press, set 3")
        keys("7")
        click("Different weight")
        keys("60")
        submit("Save")
        waitForSet("Leg press, set 3", "7 reps, 60 kg")
        tool("Back")
        tool("Back")
        click("New Gym Day")
        waitForSet("Leg press, set 3", "No reps")
        ui.onNodeWithText("70").assertIsDisplayed()
    }

    @Test fun deletingADayAsksFirstAndKeepsTheOpenWorkout() {
        open(Logbook(active = november9, routine = listOf(legPress), history = listOf(november2)))
        click("Continue Gym Day")
        waitForSet("Leg press, set 1", "10 reps")
        ui.onNodeWithContentDescription("Delete gym day").assertDoesNotExist()
        tool("Back")

        click("History")
        click("Mon, Nov 2, 2026")
        tool("Delete gym day")
        ui.onNodeWithText("the entire workout from November 2, 2026", substring = true).assertIsDisplayed()
        submit("Cancel")
        tool("Delete gym day")
        click("Delete")
        waitFor("No gym days yet")
        tool("Back")
        click("Continue Gym Day")
        waitForSet("Leg press, set 1", "10 reps")
    }
}
