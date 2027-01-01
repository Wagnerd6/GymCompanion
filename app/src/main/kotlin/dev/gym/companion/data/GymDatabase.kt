package dev.gym.companion.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import dev.gym.companion.model.Exercise
import dev.gym.companion.model.GymDay
import dev.gym.companion.model.Logbook
import dev.gym.companion.model.logJson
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
            if (next.active == null) {
                clearActive()
            } else {
                put(Snapshot("active", logJson.encodeToString(next.active)))
            }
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
