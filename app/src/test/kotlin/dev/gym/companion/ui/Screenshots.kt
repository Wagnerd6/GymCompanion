package dev.gym.companion.ui

import android.graphics.Bitmap
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.core.view.drawToBitmap
import java.io.File

/** Opt in with -PscreenshotDir=build/screenshots when refreshing the documentation. */
internal fun AndroidComposeTestRule<*, *>.screenshot(name: String) {
    if (System.getProperty("gymcompanion.screenshots") == null) return
    runOnIdle { activity.window.decorView.drawToBitmap() }.saveScreenshot(name)
}

internal fun Bitmap.saveScreenshot(name: String) {
    val directory = System.getProperty("gymcompanion.screenshots")?.let(::File) ?: return
    directory.mkdirs()
    File(directory, "$name.png").outputStream().use {
        check(compress(Bitmap.CompressFormat.PNG, 100, it))
    }
}
