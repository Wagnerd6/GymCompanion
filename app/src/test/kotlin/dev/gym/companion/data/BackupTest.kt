package dev.gym.companion.data

import android.graphics.Bitmap
import dev.gym.companion.model.Exercise
import dev.gym.companion.model.GymDay
import dev.gym.companion.model.Logbook
import dev.gym.companion.model.logJson
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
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

    @Test fun missingPhotosDoNotBlockTheBackup() {
        val image = folder.newFile("${UUID.randomUUID()}.jpg")
        image.outputStream().use {
            Bitmap.createBitmap(20, 10, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 85, it)
        }
        val kept = Exercise("Press", 37500, photo = image.name)
        val lost = Exercise("Row", 20000, photo = "${UUID.randomUUID()}.jpg")
        val log = Logbook(active = GymDay(listOf(kept, lost))).finish().start()
        val out = ByteArrayOutputStream()
        assertEquals(1, log.exportTo(out, folder.root))
        val restored = readBackup(ByteArrayInputStream(out.toByteArray()), folder.newFolder())
        for (rows in listOf(restored.routine, restored.active!!.exercises, restored.history.single().exercises)) {
            assertEquals(listOf(kept, lost.copy(photo = null)), rows)
        }
    }

    @Test fun cleanupDeletesOnlyOldUnusedPhotos() {
        fun photo(modified: Long) = folder.newFile("${UUID.randomUUID()}.jpg").apply { setLastModified(modified) }
        val used = photo(1_000)
        val unused = photo(1_000)
        val draft = photo(9_000)
        val other = folder.newFile("other.txt").apply { setLastModified(1_000) }
        Logbook(routine = listOf(Exercise("Press", photo = used.name))).deleteUnusedPhotos(folder.root, 5_000)
        assertEquals(setOf(used, draft, other), folder.root.listFiles()!!.toSet())
        assertFalse(unused.exists())
    }

    @Test fun restorePreRenameBackup() {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            // Use a literal fixture so a future constant rename cannot invalidate older backups.
            zip.putNextEntry(ZipEntry("gym-log-v1.json"))
            zip.write("""{"active":null,"routine":[],"history":[]}""".toByteArray())
            zip.closeEntry()
        }
        assertEquals(Logbook(), readBackup(ByteArrayInputStream(out.toByteArray()), folder.root))
    }

    @Test fun rejectUnexpectedFiles() {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry(BACKUP_ENTRY))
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
