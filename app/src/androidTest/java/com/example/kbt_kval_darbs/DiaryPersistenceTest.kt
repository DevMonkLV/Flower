package com.example.kbt_kval_darbs

import android.net.Uri
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.kbt_kval_darbs.data.models.CbtEntry
import com.example.kbt_kval_darbs.data.models.DIARY_FIELD_CHARACTER_LIMIT
import com.example.kbt_kval_darbs.data.transfer.DiaryCsvLimitException
import com.example.kbt_kval_darbs.data.transfer.DiaryDocuments
import java.io.File
import com.example.kbt_kval_darbs.data.repository.CbtRepository
import com.example.kbt_kval_darbs.database.CbtDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DiaryPersistenceTest {
    @Test
    fun repeatedImportsDoNotDuplicateEqualEntries() = runBlocking<Unit> {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, CbtDatabase::class.java).build()
        try {
            val repository = CbtRepository(database.cbtEntryDao())
            val entry = CbtEntry(situation = "Synthetic transfer", prediction = "", createdAt = 1L)
            assertEquals(1, repository.importMissing(listOf(entry, entry)))
            assertEquals(0, repository.importMissing(listOf(entry)))
            assertEquals(entry, repository.snapshot().single().copy(id = 0))
        } finally {
            database.close()
        }
    }

    @Test
    fun createCompleteEditAndDelete() = runBlocking<Unit> {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, CbtDatabase::class.java).build()
        try {
            val repository = CbtRepository(database.cbtEntryDao())
            val id = repository.insert(CbtEntry(situation = "Synthetic entry", prediction = "Synthetic prediction"))
            val original = repository.allEntries.first().single()
            assertEquals(id, original.id)
            assertTrue(original.isPending)

            val completed = original.copy(
                isPending = false, actualOutcome = "Synthetic outcome",
                learnedLesson = "Synthetic lesson", finalAnxiety = 0, completedAt = original.createdAt
            )
            repository.update(completed)
            val edited = repository.allEntries.first().single().copy(situation = "Synthetic edit")
            repository.update(edited)
            assertEquals(completed.copy(situation = "Synthetic edit"), repository.allEntries.first().single())
            repository.delete(id)
            assertTrue(repository.allEntries.first().isEmpty())
        } finally {
            database.close()
        }
    }

    @Test
    fun exportCanBeReadBackAndOversizedDataDoesNotTruncateDestination() = runBlocking<Unit> {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, CbtDatabase::class.java).build()
        val destination = File.createTempFile("flower-backup-test", ".csv", context.cacheDir)
        try {
            val repository = CbtRepository(database.cbtEntryDao())
            val documents = DiaryDocuments(context.contentResolver, repository)
            val uri = Uri.fromFile(destination)
            val entry = CbtEntry(situation = "Pārbaude \"ABC\"\nOtrā rinda", prediction = "", createdAt = 42L)
            repository.insert(entry)
            documents.export(uri)
            assertEquals(listOf(entry), documents.previewImport(uri))
            val originalBackup = destination.readText()

            repository.insert(entry.copy(situation = "ā".repeat(DIARY_FIELD_CHARACTER_LIMIT + 1)))
            val error = runCatching { documents.export(uri) }.exceptionOrNull()
            assertTrue(error is DiaryCsvLimitException)
            assertEquals(originalBackup, destination.readText())
        } finally {
            destination.delete()
            database.close()
        }
    }

    @Test
    fun importRollsBackWhenARecordCannotBeWritten() = runBlocking<Unit> {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, CbtDatabase::class.java).build()
        try {
            database.openHelper.writableDatabase.execSQL(
                """
                CREATE TRIGGER reject_test_record BEFORE INSERT ON cbt_entries
                WHEN NEW.situation = 'Synthetic rejected'
                BEGIN SELECT RAISE(ABORT, 'Synthetic insert failure'); END
                """.trimIndent()
            )
            val repository = CbtRepository(database.cbtEntryDao())
            val first = CbtEntry(situation = "Synthetic valid", prediction = "")
            val second = first.copy(situation = "Synthetic rejected")
            val error = runCatching { repository.importMissing(listOf(first, second)) }.exceptionOrNull()
            assertNotNull(error)
            assertTrue(repository.snapshot().isEmpty())
        } finally {
            database.close()
        }
    }
}
