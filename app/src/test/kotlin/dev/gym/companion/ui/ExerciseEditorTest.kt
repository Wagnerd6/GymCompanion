package dev.gym.companion.ui

import android.graphics.Insets
import android.view.WindowInsets
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import dev.gym.companion.model.Exercise
import dev.gym.companion.model.Logbook
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config

class ExerciseEditorTest : AppTest() {
    private val row = Exercise("Single-arm row", 15_000, rightReps = emptyList())

    private fun openRow() {
        open(Logbook(routine = listOf(row)))
        click("New Gym Day")
        waitFor("Single-arm row")
    }

    @Test fun missingNameIsExplained() {
        click("New Gym Day")
        tool("Add exercise")
        click("Add exercise")
        ui.onNodeWithText("Enter an exercise name.").assertIsDisplayed()
        type("Plank")
        ui.onNodeWithText("Enter an exercise name.").assertDoesNotExist()
    }

    @Test fun keypadWalksThroughBothSidesOfEachSet() {
        openRow()
        tool("Single-arm row, Left, set 1")
        keys("9")
        click("Next side")
        keys("8")
        click("Next set")
        keys("7")
        click("Different weight")
        keys("12.5")
        submit("Save")
        waitForSet("Single-arm row, Left, set 1", "9 reps")
        waitForSet("Single-arm row, Right, set 1", "8 reps")
        waitForSet("Single-arm row, Left, set 2", "7 reps, 12.5 kg")
        waitForSet("Single-arm row, Right, set 2", "12 reps, 12.5 kg")

        tool("Single-arm row, Right, set 3")
        tool("Backspace")
        submit("Save")
        waitForSet("Single-arm row, Left, set 3", "12 reps")
        waitForSet("Single-arm row, Right, set 3", "No reps")
    }

    @Test fun droppingDifferentRepsOfOneSideAsksFirst() {
        openRow()
        tool("Single-arm row, Right, set 1")
        keys("8")
        submit("Save")
        click("Single-arm row")
        click("Alternating sides")
        click("Save")
        click("Keep left only")
        waitForClose()
        waitForSet("Single-arm row, set 1", "12 reps")
    }

    /** Reserves space like three-button navigation or an open keyboard and returns the lowest free pixel. */
    private fun coverBottom(pixels: Int, keyboard: Boolean): Float {
        val bottom = ui.runOnIdle {
            val view = ui.activity.window.decorView
            val covered = Insets.of(0, 0, 0, pixels)
            val type = if (keyboard) WindowInsets.Type.ime() else WindowInsets.Type.navigationBars()
            val insets = WindowInsets.Builder().setInsets(type, covered).setVisible(type, true)
            if (!keyboard) insets.setInsetsIgnoringVisibility(type, covered)
            view.dispatchApplyWindowInsets(insets.build())
            view.height - pixels
        }
        ui.waitForIdle()
        return bottom.toFloat()
    }

    private fun assertAbove(bottom: Float, button: String) {
        val bounds = ui.onNodeWithText(button).assertIsDisplayed().fetchSemanticsNode().boundsInWindow
        assertTrue("$button ends at ${bounds.bottom}, free space at $bottom", bounds.bottom <= bottom)
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-xhdpi")
    fun buttonsStayAboveKeyboardAndNavigationBar() {
        click("New Gym Day")
        tool("Add exercise")
        type("Plank")
        assertAbove(coverBottom(520, keyboard = true), "Add exercise")
        assertAbove(coverBottom(96, keyboard = false), "Add exercise")
        click("Weight (kg)")
        assertAbove(coverBottom(96, keyboard = false), "Save")
    }
}
