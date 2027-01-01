package dev.gym.companion

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import dev.gym.companion.data.GymDatabase
import dev.gym.companion.data.deleteUnusedPhotos
import dev.gym.companion.data.exportTo
import dev.gym.companion.data.photoNames
import dev.gym.companion.data.readBackup
import dev.gym.companion.data.withHistory
import dev.gym.companion.data.writeHistory
import dev.gym.companion.model.Logbook
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The only writer of workout data. Every change is saved first and shown afterwards. */
class GymViewModel(private val app: Application) : ViewModel() {
    private val database = Room.databaseBuilder(app, GymDatabase::class.java, "gym.db").build()

    var book by mutableStateOf<Logbook?>(null)
        private set

    @get:StringRes
    var error by mutableStateOf<Int?>(null)
        private set
    var busy by mutableStateOf(false)
        private set

    init {
        load()
    }

    override fun onCleared() = database.close()

    fun dismissError() {
        error = null
        if (book == null) load()
    }

    private fun load() = storageTask(R.string.error_load) {
        book = withContext(Dispatchers.IO) {
            database.log().read().also {
                val yesterday = System.currentTimeMillis() - 24.hours.inWholeMilliseconds
                it.deleteUnusedPhotos(app.filesDir, yesterday)
            }
        }
    }

    fun commit(next: Logbook, saved: () -> Unit = {}) {
        val old = book ?: return
        storageTask(R.string.error_save) {
            withContext(Dispatchers.IO) {
                database.log().save(old, next)
                // A machine photo can still be in the routine, an open day or another past day.
                (old.photoNames() - next.photoNames()).forEach { app.deleteFile(it) }
            }
            book = next
            saved()
        }
    }

    fun exportHistory(file: Uri, done: () -> Unit) = storageTask(R.string.error_export_history) {
        val snapshot = requireNotNull(book)
        withContext(Dispatchers.IO) {
            requireNotNull(app.contentResolver.openOutputStream(file, "wt")).use(snapshot::writeHistory)
        }
        done()
    }

    /** Calls [done] with the number of added days. */
    fun importHistory(file: Uri, done: (Int) -> Unit) = storageTask(R.string.error_import_history) {
        val before = requireNotNull(book)
        val next = withContext(Dispatchers.IO) {
            val merged = requireNotNull(app.contentResolver.openInputStream(file)).use(before::withHistory)
            if (merged !== before) database.log().replace(merged)
            merged
        }
        book = next
        done(next.history.size - before.history.size)
    }

    /** Calls [done] with the number of photos that were missing on the device. */
    fun saveBackup(file: Uri, done: (Int) -> Unit) = storageTask(R.string.error_save_backup) {
        val snapshot = requireNotNull(book)
        val missing = withContext(Dispatchers.IO) {
            requireNotNull(app.contentResolver.openOutputStream(file, "wt")).use {
                snapshot.exportTo(it, app.filesDir)
            }
        }
        done(missing)
    }

    fun restoreBackup(file: Uri, done: () -> Unit) = storageTask(R.string.error_restore_backup) {
        book = withContext(Dispatchers.IO) {
            val restored = requireNotNull(app.contentResolver.openInputStream(file)).use {
                readBackup(it, app.filesDir)
            }
            database.log().replace(restored)
            restored
        }
        done()
    }

    /** Runs one task at a time. A failed task shows [failure] and leaves [book] as it was. */
    private fun storageTask(@StringRes failure: Int, work: suspend () -> Unit) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            try {
                work()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("GymCompanion", app.getString(failure), e)
                error = failure
            } finally {
                busy = false
            }
        }
    }

    companion object {
        // Android's default factory keeps the first Application it sees, which leaks data between UI tests.
        val Factory = viewModelFactory {
            initializer { GymViewModel(checkNotNull(this[APPLICATION_KEY])) }
        }
    }
}
