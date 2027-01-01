package dev.gym.companion.ui

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModelProvider
import dev.gym.companion.GymViewModel
import dev.gym.companion.MainActivity
import dev.gym.companion.model.Logbook
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Drives the whole app like a user would. Every test starts with an empty database. */
@RunWith(RobolectricTestRunner::class)
abstract class AppTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    /** Continues from [book] instead of an empty app. */
    protected fun open(book: Logbook) {
        waitFor("New Gym Day")
        val vm = ViewModelProvider(ui.activity)[GymViewModel::class.java]
        ui.runOnIdle { vm.commit(book) }
        ui.waitUntil(TIMEOUT) { ui.runOnIdle { vm.book } == book }
    }

    private fun waitFor(matcher: SemanticsMatcher) =
        ui.waitUntil(TIMEOUT) { ui.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }

    protected fun waitFor(text: String) = waitFor(hasText(text))

    /** Waits until a cell such as "Leg press, set 2" is announced with [state]. */
    protected fun waitForSet(cell: String, state: String) =
        waitFor(hasContentDescription(cell) and hasStateDescription(state))

    protected fun waitForClose() = ui.waitUntil(TIMEOUT) { ui.onAllNodes(isDialog()).fetchSemanticsNodes().isEmpty() }

    protected fun click(text: String) {
        waitFor(text)
        ui.onNodeWithText(text).performClick()
    }

    /** Clicks a button that only has an icon. */
    protected fun tool(label: String) {
        waitFor(hasContentDescription(label))
        ui.onNodeWithContentDescription(label).performClick()
    }

    protected fun type(name: String) = ui.onNode(hasSetTextAction()).performTextInput(name)

    protected fun keys(number: String) = number.forEach { tool("Key $it") }

    /** Clicks a button that saves and then closes the editor or the confirmation. */
    protected fun submit(text: String) {
        click(text)
        waitForClose()
    }

    protected fun finishDay() {
        click("Finish")
        ui.onNode(hasText("Finish") and hasAnyAncestor(isDialog())).performClick()
        waitFor("New Gym Day")
    }

    private companion object {
        const val TIMEOUT = 10_000L
    }
}
