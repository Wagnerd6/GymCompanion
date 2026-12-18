package dev.gym.log

import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.serialization.encodeToString
import java.io.*
import java.time.LocalDate
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

private const val LOG_FILE = "gym-log-v1.json"
internal const val MAX_LOG = 12 * 1024 * 1024
private const val MAX_PHOTO = 6 * 1024 * 1024

fun Logbook.photoNames(): Set<String> =
    (history.flatMap { it.exercises } + active?.exercises.orEmpty() + routine).mapNotNull { it.photo }.toSet()

fun Logbook.exportTo(output: OutputStream, photos: File) {
    ZipOutputStream(output.buffered()).use { zip ->
        zip.putNextEntry(ZipEntry(LOG_FILE))
        val data = logJson.encodeToString(this).toByteArray()
        require(data.size <= MAX_LOG)
        zip.write(data)
        for (photo in photoNames()) {
            zip.putNextEntry(ZipEntry(photo))
            val file = File(photos, photo)
            require(file.length() <= MAX_PHOTO)
            file.inputStream().use { it.copyTo(zip) }
        }
    }
}

internal fun InputStream.readLimited(limit: Int): ByteArray {
    val result = ByteArrayOutputStream()
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    while (true) {
        val n = read(buffer)
        if (n == -1) return result.toByteArray()
        require(result.size() + n <= limit)
        result.write(buffer, 0, n)
    }
}

// Read only known entries. Never overwrite an existing image, even on a failed restore.
fun readBackup(input: InputStream, photos: File): Logbook {
    val created = mutableListOf<File>()
    try {
        return ZipInputStream(input.buffered()).use { zip ->
            require(zip.nextEntry?.name == LOG_FILE)
            val log = logJson.decodeFromString<Logbook>(zip.readLimited(MAX_LOG).decodeToString())
            val days = log.history + listOfNotNull(log.active)
            require(days.distinctBy { it.id }.size == days.size)
            days.forEach { day ->
                require(UUID.fromString(day.id).toString() == day.id)
                require(logJson.encodeToString(day).toByteArray().size < 1_000_000)
            }
            require(log.routine.distinctBy { it.id }.size == log.routine.size)
            require(logJson.encodeToString(log.routine).toByteArray().size < 1_000_000)
            for (exercise in days.flatMap { it.exercises } + log.routine) {
                require(UUID.fromString(exercise.id).toString() == exercise.id)
            }
            val missing = log.photoNames().toMutableSet()
            while (true) {
                val name = zip.nextEntry?.name ?: break
                require(missing.remove(name))
                val bytes = zip.readLimited(MAX_PHOTO)
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                require(options.outMimeType == "image/jpeg" && options.outWidth in 1..2048 && options.outHeight in 1..2048)
                val photo = File(photos, name)
                if (photo.createNewFile()) {
                    created.add(photo)
                    photo.writeBytes(bytes)
                } else require(photo.readBytes().contentEquals(bytes))
            }
            require(missing.isEmpty())
            log
        }
    } catch (e: Exception) {
        created.forEach { it.delete() }
        throw e
    }
}

@Composable
fun BackupActions(vm: GymModel) {
    val ctx = LocalContext.current
    var pending by remember { mutableStateOf<Uri?>(null) }
    fun notify(message: String) = Toast.makeText(ctx, message, Toast.LENGTH_SHORT).show()
    val export = rememberLauncherForActivityResult(CreateDocument("application/zip")) { file ->
        if (file != null) vm.export(file) { notify("Backup saved") }
    }
    val import = rememberLauncherForActivityResult(OpenDocument()) { pending = it }
    Row {
        TextButton(enabled = !vm.busy, onClick = { export.launch("GymCompanion-${LocalDate.now()}.zip") }) {
            Text("Save backup")
        }
        TextButton(enabled = !vm.busy, onClick = { import.launch(arrayOf("application/zip", "application/x-zip-compressed")) }) {
            Text("Restore backup")
        }
    }
    pending?.let { uri ->
        Confirm("Restore backup?", "This replaces the routine, current day and history on this device. Save a backup first if you need to keep them.",
            "Restore", { pending = null }) {
            pending = null
            vm.restore(uri) { notify("Backup restored") }
        }
    }
}
