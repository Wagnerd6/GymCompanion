package dev.gym.companion.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import dev.gym.companion.BuildConfig
import org.junit.Test

class SettingsTest : AppTest() {
    @Test fun themeIsRememberedAndTheVersionIsShown() {
        tool("Settings")
        click("Lavender")
        ui.activityRule.scenario.recreate()
        waitFor("Lavender")
        ui.onNodeWithText("Lavender").assertIsSelected()
        ui.onNodeWithText("Lime").assertIsNotSelected()
        ui.onNodeWithText(BuildConfig.VERSION_NAME).performScrollTo().assertIsDisplayed()
        ui.screenshot("settings")
    }
}
