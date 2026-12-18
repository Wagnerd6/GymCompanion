package dev.gym.log

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.core.view.drawToBitmap
import org.robolectric.shadows.ShadowDialog
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi")
class GymFlowTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun waitFor(label: String) {
        ui.waitForIdle()
        ui.waitUntil(10_000) { ui.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun waitForClose() {
        ui.waitUntil(5000) { ui.onAllNodes(isDialog()).fetchSemanticsNodes().isEmpty() }
    }

    private fun click(label: String) {
        waitFor(label)
        ui.onNodeWithText(label).performClick()
        if (label == "Save" || label == "Add exercise") waitForClose()
    }

    private fun tool(label: String) = ui.onNodeWithContentDescription(label).performClick()

    private fun screenshot(name: String, dialog: Boolean = false) {
        val folder = System.getProperty("gym.screenshots") ?: return
        ui.waitForIdle()
        val image = ui.runOnIdle {
            val window = if (dialog) ShadowDialog.getLatestDialog().window!! else ui.activity.window
            window.decorView.drawToBitmap()
        }
        File(folder, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun startLogResumeFinishAndReview() {
        waitFor("New Gym Day")
        screenshot("home")
        click("New Gym Day")
        waitFor("No exercises yet")
        screenshot("empty")
        tool("Add exercise")
        ui.onNode(hasSetTextAction()).performTextInput("Push-ups")
        click("Bodyweight")
        click("Add exercise")
        waitFor("Push-ups")
        tool("Add exercise")
        ui.onNode(hasSetTextAction()).performTextInput("Chest press")
        click("Weight (kg)")
        tool("Key 3")
        tool("Key 0")
        click("Done")
        click("Weight step")
        tool("Key 2")
        tool("Key .")
        tool("Key 5")
        click("Done")
        screenshot("create", true)
        click("Add exercise")
        waitFor("Chest press")
        tool("Chest press, set 2")
        tool("Key 9")
        screenshot("reps", true)
        click("Different weight")
        tool("Key 2")
        tool("Key 5")
        screenshot("override", true)
        click("Next set")
        tool("Backspace")
        click("Save")
        waitFor("25 kg")
        click("Push-ups")
        click("Save")
        waitFor("BW")
        ui.waitUntil(5000) { ui.onAllNodes(isDialog()).fetchSemanticsNodes().isEmpty() }
        screenshot("workout")
        tool("Back")
        waitFor("Continue Gym Day")
        screenshot("resume")
        click("Continue Gym Day")
        click("Finish")
        ui.onNode(hasText("Finish") and hasAnyAncestor(isDialog())).performClick()
        click("History")
        waitFor("2 exercises  ·  5 sets")
        screenshot("history")
        click("2 exercises  ·  5 sets")
        tool("Chest press, set 2")
        tool("Key 8")
        click("Save")
        waitFor("8")
        click("Done")
        tool("Back")
        click("New Gym Day")
        waitFor("25")
        ui.onNodeWithText("8").assertDoesNotExist()
        click("Chest press")
        tool("Increase weight")
        ui.onNodeWithText("27.5").assertIsDisplayed()
        tool("Cancel")
        tool("Back")
        tool("Settings")
        click("Lavender")
        screenshot("settings")
    }

    @Test
    @Config(sdk = [34], qualifiers = "w320dp-h640dp-xhdpi")
    fun reorderSkipRestoreAndDelete() {
        ui.waitForIdle()
        waitFor("New Gym Day")
        screenshot("narrowStart")
        click("New Gym Day")
        waitFor("No exercises yet")
        for (name in listOf("Push-ups", "Crunches", "Shoulder press", "Side plank LR", "Back extension")) {
            tool("Add exercise")
            ui.onNode(hasSetTextAction()).performTextInput(name)
            click("Bodyweight")
            click("Add exercise")
        }
        screenshot("narrow")
        val hipY = ui.onNodeWithText("Crunches").fetchSemanticsNode().boundsInRoot.center.y
        val startY = ui.onNodeWithText("Push-ups").fetchSemanticsNode().boundsInRoot.center.y
        ui.mainClock.autoAdvance = false
        val row = ui.onNodeWithText("Push-ups")
        row.performTouchInput { down(center) }
        ui.mainClock.advanceTimeBy(800)
        row.performTouchInput {
            moveBy(Offset.Zero, 800)
            repeat(6) { moveBy(Offset(0f, (hipY - startY) / 6f), 32) }
            up()
        }
        ui.mainClock.autoAdvance = true
        screenshot("dragged")
        ui.waitUntil(5000) { ui.onNodeWithText("Push-ups").fetchSemanticsNode().boundsInRoot.center.y > startY }
        click("Crunches")
        tool("Hide for this day")
        waitForClose()
        click("Hidden (1)")
        click("Restore")
        // The name is also present in the hidden section while the write is pending.
        ui.waitUntil(5000) {
            ui.onAllNodesWithContentDescription("Crunches, set 1").fetchSemanticsNodes().isNotEmpty()
        }
        click("Crunches")
        tool("Hide for this day")
        waitForClose()
        click("Push-ups")
        tool("Delete exercise")
        click("Delete")
        waitForClose()
        click("Finish")
        ui.onNode(hasText("Finish") and hasAnyAncestor(isDialog())).performClick()
        click("New Gym Day")
        waitFor("Crunches")
        ui.onNodeWithText("Push-ups").assertDoesNotExist()
        tool("Crunches, set 1")
        tool("Key 6")
        screenshot("narrowPad", true)
        click("Save")
        waitFor("6")
    }
}
