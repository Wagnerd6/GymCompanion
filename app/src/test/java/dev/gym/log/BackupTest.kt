package dev.gym.log

import android.graphics.Bitmap
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.serialization.encodeToString
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BackupTest {
    @get:Rule val folder = TemporaryFolder()

    @Test fun roundTripWithSharedPhoto() {
        val image = folder.newFile("${UUID.randomUUID()}.jpg")
        image.outputStream().use {
            Bitmap.createBitmap(20, 10, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 85, it)
        }
        val press = Exercise("Press", 37500, photo = image.name)
        val day = GymDay(listOf(press))
        assertTrue(logJson.encodeToString(day).contains(day.date))
        val log = Logbook(active = day).finish().start().finish().start()
        val out = ByteArrayOutputStream()
        log.exportTo(out, folder.root)
        val target = folder.newFolder()
        val restored = readBackup(ByteArrayInputStream(out.toByteArray()), target)
        assertEquals(log, restored)
        assertArrayEquals(image.readBytes(), File(target, image.name).readBytes())
        assertEquals(1, target.listFiles()!!.size)
    }

    @Test fun rejectUnexpectedFiles() {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry("gym-log-v1.json"))
            zip.write(logJson.encodeToString(Logbook()).toByteArray())
            zip.putNextEntry(ZipEntry("unexpected.jpg"))
            zip.write(byteArrayOf(1, 2, 3))
        }
        assertThrows(IllegalArgumentException::class.java) {
            readBackup(ByteArrayInputStream(out.toByteArray()), folder.root)
        }
        assertTrue(folder.root.listFiles()!!.isEmpty())
    }
}
