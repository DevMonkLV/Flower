package com.example.kbt_kval_darbs.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.kbt_kval_darbs.data.models.CbtEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface CbtEntryDao {

    @Insert
    suspend fun insert(entry: CbtEntry): Long

    @Update
    suspend fun update(entry: CbtEntry): Int

    @Query("SELECT * FROM cbt_entries ORDER BY createdAt DESC, id DESC")
    fun getAllEntries(): Flow<List<CbtEntry>>

    @Query("SELECT * FROM cbt_entries ORDER BY createdAt DESC, id DESC")
    suspend fun snapshot(): List<CbtEntry>

    @Query("SELECT EXISTS(SELECT 1 FROM cbt_entries WHERE isPending = 1)")
    suspend fun hasPending(): Boolean

    @Transaction
    suspend fun insertMissing(entries: List<CbtEntry>): Int {
        val known = snapshot().mapTo(HashSet()) { it.copy(id = 0) }
        var imported = 0
        for (entry in entries) {
            val newEntry = entry.copy(id = 0)
            if (known.add(newEntry)) {
                insert(newEntry)
                imported++
            }
        }
        return imported
    }

    @Query("DELETE FROM cbt_entries WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM cbt_entries")
    suspend fun deleteAll()
}