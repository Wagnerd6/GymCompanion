package dev.gym.companion.data

import android.graphics.BitmapFactory
import dev.gym.companion.model.Exercise
import dev.gym.companion.model.Logbook
import dev.gym.companion.model.logJson
import java.io.*
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.serialization.encodeToString

// Preserve the entry name used by existing ZIP backups.
internal const val BACKUP_ENTRY = "gym-log-v1.json"
internal const val MAX_LOG = 12 * 1024 * 1024
private const val MAX_PHOTO = 6 * 1024 * 1024

fun Logbook.photoNames(): Set<String> =
    (history.flatMap { it.exercises } + active?.exercises.orEmpty() + routine).mapNotNull { it.photo }.toSet()

private fun Logbook.withoutPhotos(names: Set<String>): Logbook {
    fun List<Exercise>.strip() = map { if (it.photo in names) it.copy(photo = null) else it }
    return Logbook(active?.let { it.copy(exercises = it.exercises.strip()) }, routine.strip(),
        history.map { it.copy(exercises = it.exercises.strip()) })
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

// Read only known entries. Never overwrite an existing image, even on a failed restore.
fun readBackup(input: InputStream, photos: File): Logbook {
    val created = mutableListOf<File>()
    try {
        return ZipInputStream(input.buffered()).use { zip ->
            require(zip.nextEntry?.name == BACKUP_ENTRY)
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
