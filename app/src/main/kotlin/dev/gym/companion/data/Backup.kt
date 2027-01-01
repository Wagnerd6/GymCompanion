package dev.gym.companion.data

import android.graphics.BitmapFactory
import dev.gym.companion.model.Exercise
import dev.gym.companion.model.Logbook
import dev.gym.companion.model.logJson
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.serialization.encodeToString

// Preserve the entry name used by existing ZIP backups.
internal const val BACKUP_ENTRY = "gym-log-v1.json"
internal const val MAX_LOG = 12 * 1024 * 1024
internal const val MAX_ROW = 1_000_000
private const val MAX_PHOTO = 6 * 1024 * 1024

fun Logbook.photoNames(): Set<String> =
    (history.flatMap { it.exercises } + active?.exercises.orEmpty() + routine).mapNotNull { it.photo }.toSet()

private fun Logbook.withoutPhotos(names: Set<String>): Logbook {
    fun List<Exercise>.strip() = map { if (it.photo in names) it.copy(photo = null) else it }
    return Logbook(
        active?.let { it.copy(exercises = it.exercises.strip()) },
        routine.strip(),
        history.map { it.copy(exercises = it.exercises.strip()) },
    )
}

// A lost photo must not block the backup of the workouts. Returns how many photos were left out.
fun Logbook.exportTo(output: OutputStream, photos: File): Int {
    val missing = photoNames().filterNot { File(photos, it).isFile }.toSet()
    val log = if (missing.isEmpty()) this else withoutPhotos(missing)
    ZipOutputStream(output.buffered()).use { zip ->
        zip.putNextEntry(ZipEntry(BACKUP_ENTRY))
        val data = logJson.encodeToString(log).toByteArray()
        require(data.size <= MAX_LOG)
        zip.write(data)
        for (photo in log.photoNames()) {
            zip.putNextEntry(ZipEntry(photo))
            val file = File(photos, photo)
            require(file.length() <= MAX_PHOTO)
            file.inputStream().use { it.copyTo(zip) }
        }
    }
    return missing.size
}

private val photoFile = Regex("[0-9a-f-]{36}[.]jpg")

// An editor restored after a restart can still hold an unsaved photo, so spare recent files.
fun Logbook.deleteUnusedPhotos(photos: File, before: Long) {
    val used = photoNames()
    photos.listFiles().orEmpty()
        .filter { it.name.matches(photoFile) && it.name !in used && it.lastModified() < before }
        .forEach { it.delete() }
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

/**
 * Reads a file written by [exportTo]. It can come from anywhere, so anything unexpected or too large is rejected.
 * A failed restore removes the photos it added and never overwrites an existing one.
 */
fun readBackup(input: InputStream, photos: File): Logbook {
    val created = mutableListOf<File>()
    try {
        return ZipInputStream(input.buffered()).use { zip ->
            require(zip.nextEntry?.name == BACKUP_ENTRY)
            val log = logJson.decodeFromString<Logbook>(zip.readLimited(MAX_LOG).decodeToString())
            log.requireValid()
            val missing = log.photoNames().toMutableSet()
            while (true) {
                val name = zip.nextEntry?.name ?: break
                require(missing.remove(name))
                val bytes = zip.readLimited(MAX_PHOTO)
                requireJpeg(bytes)
                val photo = File(photos, name)
                if (photo.createNewFile()) {
                    created.add(photo)
                    photo.writeBytes(bytes)
                } else {
                    require(photo.readBytes().contentEquals(bytes))
                }
            }
            require(missing.isEmpty())
            log
        }
    } catch (e: Exception) {
        created.forEach { it.delete() }
        throw e
    }
}

private fun Logbook.requireValid() {
    val days = history + listOfNotNull(active)
    require(days.distinctBy { it.id }.size == days.size)
    require(routine.distinctBy { it.id }.size == routine.size)
    val ids = days.map { it.id } + (days.flatMap { it.exercises } + routine).map { it.id }
    require(ids.all { UUID.fromString(it).toString() == it })
    // SQLite can't read back rows of about 2 MB or more.
    require(days.all { logJson.encodeToString(it).toByteArray().size < MAX_ROW })
    require(logJson.encodeToString(routine).toByteArray().size < MAX_ROW)
}

private fun requireJpeg(bytes: ByteArray) {
    val image = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, image)
    require(image.outMimeType == "image/jpeg" && image.outWidth in 1..2048 && image.outHeight in 1..2048)
}
