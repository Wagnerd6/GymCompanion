package dev.gym.companion.ui

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class PhotoPickerTest {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()
    private val photo = mutableStateOf<String?>(null)

    private fun choose(action: String, result: (Intent) -> Intent) {
        ui.setContent { PhotoPicker(photo.value) { photo.value = it } }
        ui.onNodeWithContentDescription("Add photo").performClick()
        ui.onNodeWithText(action).performClick()
        ui.runOnIdle {
            val activity = shadowOf(ui.activity)
            val request = activity.nextStartedActivityForResult
            activity.receiveResult(request.intent, Activity.RESULT_OK, result(request.intent))
        }
        ui.waitUntil(10000) {
            ui.onAllNodes(hasContentDescription("Exercise photo") or hasText("Couldn’t load photo"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        ui.onNodeWithText("Couldn’t load photo").assertDoesNotExist()
        ui.onNodeWithContentDescription("Exercise photo").assertIsDisplayed()
    }

    private fun dimensions(): Pair<Int, Int> {
        val file = File(ui.activity.filesDir, requireNotNull(photo.value))
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        assertEquals("image/jpeg", bounds.outMimeType)
        return bounds.outWidth to bounds.outHeight
    }

    @Test fun galleryImportsSmallPng() {
        val bytes = ByteArrayOutputStream()
        Bitmap.createBitmap(320, 240, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, bytes)
        val uri = Uri.parse("content://gallery/images/7")
        shadowOf(ui.activity.contentResolver).registerInputStreamSupplier(uri) { bytes.toByteArray().inputStream() }
        choose("Choose from gallery") { Intent().setData(uri) }
        assertEquals(320 to 240, dimensions())
    }

    @Test fun cameraDownsamplesAndRotatesLargeJpeg() {
        val capture = File(ui.activity.cacheDir, "camera/capture.jpg")
        choose("Take photo") { intent ->
            val output = requireNotNull(intent.getParcelableExtra(MediaStore.EXTRA_OUTPUT, Uri::class.java))
            assertEquals("content", output.scheme)
            capture.outputStream().use {
                Bitmap.createBitmap(4000, 3000, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 90, it)
            }
            ExifInterface(capture).apply {
                setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
                saveAttributes()
            }
            Intent()
        }
        assertEquals(750 to 1000, dimensions())
        assertFalse(capture.exists())
    }
}
