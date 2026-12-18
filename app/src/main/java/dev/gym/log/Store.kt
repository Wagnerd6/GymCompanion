package dev.gym.log

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString

// Keep one small JSON document per snapshot, even after years of training.
@Entity
data class Snapshot(@PrimaryKey val key: String, val data: String)

@Dao
abstract class LogDao {
    @Query("SELECT * FROM Snapshot ORDER BY rowid DESC")
    abstract fun rows(): List<Snapshot>

    @Upsert
    abstract fun put(row: Snapshot)

    @Query("DELETE FROM Snapshot WHERE `key` = 'active'")
    abstract fun clearActive()

    @Query("DELETE FROM Snapshot WHERE `key` = 'day:' || :id")
    abstract fun deleteDay(id: String)

    fun read(): Logbook {
        val records = rows().associate { it.key to it.data }
        return Logbook(
            active = records["active"]?.let { logJson.decodeFromString<GymDay>(it) },
            routine = records["routine"]?.let { logJson.decodeFromString<List<Exercise>>(it) }.orEmpty(),
            history = records.filterKeys { it.startsWith("day:") }.values.map { logJson.decodeFromString(it) },
        )
    }

    @Query("DELETE FROM Snapshot")
    abstract fun clearAll()

    @Transaction
    open fun replace(book: Logbook) {
        clearAll()
        // SQLite assigns row IDs in insertion order. Insert the oldest day first.
        save(Logbook(), book.copy(history = book.history.reversed()))
    }

    @Transaction
    open fun save(old: Logbook, next: Logbook) {
        if (old.active !== next.active) {
            if (next.active == null) clearActive()
            else put(Snapshot("active", logJson.encodeToString(next.active)))
        }
        if (old.routine !== next.routine) put(Snapshot("routine", logJson.encodeToString(next.routine)))
        if (old.history !== next.history) {
            val previous = old.history.associateByTo(mutableMapOf()) { it.id }
            for (day in next.history) {
                if (day !== previous.remove(day.id)) put(Snapshot("day:${day.id}", logJson.encodeToString(day)))
            }
            previous.keys.forEach { deleteDay(it) }
        }
    }
}

@Database(entities = [Snapshot::class], version = 1)
abstract class GymDatabase : RoomDatabase() {
    abstract fun log(): LogDao
}

class GymModel(app: Application) : AndroidViewModel(app) {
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

    fun load() = run("Could not read the gym log. Your data has not been overwritten.") {
        book = withContext(Dispatchers.IO) { database.log().read() }
    }

    fun commit(next: Logbook, saved: () -> Unit = {}) {
        val old = book ?: return
        run("Could not save your changes. Check the available storage and try again.") {
            withContext(Dispatchers.IO) {
                database.log().save(old, next)
                // A machine photo can still be in the routine, an open day or another past day.
                if (next.history.size < old.history.size) {
                    val app = getApplication<Application>()
                    (old.photoNames() - next.photoNames()).forEach { app.deleteFile(it) }
                }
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

    fun export(file: Uri, done: () -> Unit) = run("Could not save the backup. Check your storage.") {
        val app = getApplication<Application>()
        val snapshot = requireNotNull(book)
        withContext(Dispatchers.IO) {
            requireNotNull(app.contentResolver.openOutputStream(file, "wt")).use {
                snapshot.exportTo(it, app.filesDir)
            }
        }
        done()
    }

    fun restore(file: Uri, done: () -> Unit) = run("Could not restore this backup. Your gym log is unchanged.") {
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
