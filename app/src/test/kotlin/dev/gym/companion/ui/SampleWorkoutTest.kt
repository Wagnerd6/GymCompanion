package dev.gym.companion.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.gym.companion.data.withHistory
import dev.gym.companion.model.Logbook
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SampleWorkoutTest {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()

    @Test fun correctingOneSideOfTheSampleKeepsTheOtherSideIntact() {
        val sample = requireNotNull(javaClass.getResourceAsStream("/sample-history.json"))
        val book = sample.use { Logbook().withHistory(it) }
        val day = mutableStateOf(book.history.single())
        ui.setContent {
            GymTheme(Theme.LIME) {
                Box(Modifier.background(Ink)) {
                    DayScreen(
                        day.value,
                        live = false,
                        back = {},
                        finish = {},
                        deleteDay = {},
                        save = { updated, done ->
                            day.value = updated
                            done()
                        },
                    )
                }
            }
        }
        ui.onNodeWithText("65 kg").assertIsDisplayed()
        ui.onNodeWithText("Hidden (1)").assertIsDisplayed()
        ui.screenshot("sample-history")
        ui.onNodeWithContentDescription("Single-arm row, Right, set 2").performClick()
        ui.screenshot("sample-keypad")
        ui.onNodeWithContentDescription("Key 8").performClick()
        ui.onNodeWithText("Save").performClick()
        ui.onNodeWithText("Single-arm row").performClick()
        ui.screenshot("sample-editor")
        ui.runOnIdle {
            val row = day.value.exercises.single { it.alternatingSides }
            assertEquals(listOf(12, 11, 9), row.sets.map { it.reps })
            assertEquals(listOf(12, 8, 9), row.rightReps)
            assertEquals(15000, row.weight)
        }
    }
}
