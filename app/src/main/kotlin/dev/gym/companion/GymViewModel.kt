package dev.gym.companion

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import dev.gym.companion.data.GymDatabase
import dev.gym.companion.data.deleteUnusedPhotos
import dev.gym.companion.data.exportTo
import dev.gym.companion.data.photoNames
import dev.gym.companion.data.readBackup
import dev.gym.companion.data.withHistory
import dev.gym.companion.data.writeHistory
import dev.gym.companion.model.Logbook
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class GymViewModel(app: Application) : AndroidViewModel(app) {
    private val database = Room.databaseBuilder(app, GymDatabase::class.java, "gym.db").build()
    var book by mutableStateOf<Logbook?>(null)
        private set
    var error by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false)
        private set

    init { load() }

    override fun onCleared() {
        database.close()
        super.onCleared()
    }

    fun load() = run("Could not read your workouts. Your data has not been overwritten.") {
        book = withContext(Dispatchers.IO) {
            database.log().read().also {
                val yesterday = System.currentTimeMillis() - 24 * 60 * 60 * 1000
                it.deleteUnusedPhotos(getApplication<Application>().filesDir, yesterday)
            }
        }
    }

    fun commit(next: Logbook, saved: () -> Unit = {}) {
        val old = book ?: return
        run("Could not save your changes. Check the available storage and try again.") {
            withContext(Dispatchers.IO) {
                database.log().save(old, next)
                // A machine photo can still be in the routine, an open day or another past day.
                val app = getApplication<Application>()
                (old.photoNames() - next.photoNames()).forEach { app.deleteFile(it) }
            }
            book = next
            saved()
        }
    }

    fun exportHistory(file: Uri, done: () -> Unit) = run("Could not export the history file.") {
        val app = getApplication<Application>()
        val snapshot = requireNotNull(book)
        withContext(Dispatchers.IO) {
            requireNotNull(app.contentResolver.openOutputStream(file, "wt")).use(snapshot::writeHistory)
        }
        done()
    }

    fun importHistory(file: Uri, done: (Int) -> Unit) = run(
        "Could not import history. Choose a GymCompanion JSON file. Your log is unchanged."
    ) {
        val app = getApplication<Application>()
        val before = requireNotNull(book)
        val next = withContext(Dispatchers.IO) {
            val merged = requireNotNull(app.contentResolver.openInputStream(file)).use(before::withHistory)
            if (merged !== before) database.log().replace(merged)
            merged
        }
        book = next
        done(next.history.size - before.history.size)
    }

    fun export(file: Uri, done: (Int) -> Unit) = run("Could not save the backup. Check your storage.") {
        val app = getApplication<Application>()
        val snapshot = requireNotNull(book)
        val missing = withContext(Dispatchers.IO) {
            requireNotNull(app.contentResolver.openOutputStream(file, "wt")).use {
                snapshot.exportTo(it, app.filesDir)
            }
        }
        done(missing)
    }

    fun restore(file: Uri, done: () -> Unit) = run("Could not restore this backup. Your workouts are unchanged.") {
        val app = getApplication<Application>()
        book = withContext(Dispatchers.IO) {
            val restored = requireNotNull(app.contentResolver.openInputStream(file)).use {
                readBackup(it, app.filesDir)
            }
            database.log().replace(restored)
            restored
        }
        done()
    }

    private fun run(message: String, work: suspend () -> Unit) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            try {
                work()
            } catch (e: Exception) {
                android.util.Log.e("GymCompanion", message, e)
                error = message
            } finally { busy = false }
        }
    }
}
