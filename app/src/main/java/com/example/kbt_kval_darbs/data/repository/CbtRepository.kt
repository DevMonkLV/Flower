package com.example.kbt_kval_darbs.data.repository

import com.example.kbt_kval_darbs.database.CbtEntryDao
import com.example.kbt_kval_darbs.data.models.CbtEntry
import kotlinx.coroutines.flow.Flow

class CbtRepository(private val cbtEntryDao: CbtEntryDao) {

    val allEntries: Flow<List<CbtEntry>> = cbtEntryDao.getAllEntries()

    suspend fun snapshot(): List<CbtEntry> = cbtEntryDao.snapshot()

    suspend fun importMissing(entries: List<CbtEntry>): Int = cbtEntryDao.insertMissing(entries)

    suspend fun insert(entry: CbtEntry): Long = cbtEntryDao.insert(entry)

    suspend fun update(entry: CbtEntry) {
        check(cbtEntryDao.update(entry) == 1)
    }

    suspend fun delete(id: Long) {
        cbtEntryDao.delete(id)
    }

    suspend fun deleteAll() {
        cbtEntryDao.deleteAll()
    }
}