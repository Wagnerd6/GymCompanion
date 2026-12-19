package dev.gym.companion.ui

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.core.view.drawToBitmap
import dev.gym.companion.syncLauncherIcon
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi")
class ShibaTest {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()

    @Test fun allThemesTintOnlyTheHeadband() {
        val theme = mutableStateOf(Theme.LIME)
        var expected = 0
        ui.setContent {
            GymTheme(theme.value) {
                expected = accent.toArgb()
                Shiba(Modifier.size(100.dp).testTag("Shiba"))
            }
        }
        for (choice in Theme.entries) {
            ui.runOnIdle { theme.value = choice }
            val bounds = ui.onNodeWithTag("Shiba").fetchSemanticsNode().boundsInWindow
            val bitmap = ui.runOnIdle { ui.activity.window.decorView.drawToBitmap() }
            fun sample(x: Float, y: Float) = bitmap.getPixel(
                (bounds.left + bounds.width * x).toInt(), (bounds.top + bounds.height * y).toInt())
            assertEquals(choice.label, expected, sample(.48f, .30f))
            assertEquals("White trim", 0xFFFFF7E5.toInt(), sample(.48f, .24f))
            assertEquals("Fur", 0xFFFFAC4B.toInt(), sample(.48f, .50f))
        }
    }

    @Suppress("DEPRECATION")
    @Test fun launcherKeepsOneMatchingIconAcrossChanges() {
        val context = ui.activity
        val pm = context.packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            .setPackage(context.packageName)
        var expected = 0
        val theme = mutableStateOf(Theme.LIME)
        ui.setContent { GymTheme(theme.value) { expected = accent.toArgb() } }
        val strip = Bitmap.createBitmap(Theme.entries.size * 160, 160, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(strip)
        for (choice in Theme.entries + Theme.LIME) {
            ui.runOnIdle {
                theme.value = choice
                context.syncLauncherIcon(choice)
                context.syncLauncherIcon(choice)
            }
            ui.waitForIdle()
            val info = pm.queryIntentActivities(launcher, 0).single().activityInfo
            assertEquals("${context.packageName}.launcher.${choice.name}", info.name)
            val icon = context.getDrawable(info.iconResource) as AdaptiveIconDrawable
            val left = choice.ordinal * 160 + 8
            icon.setBounds(left, 8, left + 144, 152)
            icon.draw(canvas)
            val image = icon.foreground.toBitmap(300, 300, Bitmap.Config.ARGB_8888)
            assertEquals(choice.label, expected, image.getPixel(146, 112))
            assertEquals("Fur", 0xFFFFAC4B.toInt(), image.getPixel(146, 150))
        }
        strip.saveScreenshot("headbands")
    }
}
