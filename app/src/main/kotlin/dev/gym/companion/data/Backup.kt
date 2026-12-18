package dev.gym.companion.data

import android.graphics.BitmapFactory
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

fun Logbook.exportTo(output: OutputStream, photos: File) {
    ZipOutputStream(output.buffered()).use { zip ->
        zip.putNextEntry(ZipEntry(BACKUP_ENTRY))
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
