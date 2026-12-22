package com.example.kbt_kval_darbs.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.kbt_kval_darbs.data.models.CbtEntry

@Database(
    entities = [CbtEntry::class],
    version = 3,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class CbtDatabase : RoomDatabase() {

    abstract fun cbtEntryDao(): CbtEntryDao

    companion object {

        @Volatile
        private var INSTANCE: CbtDatabase? = null

        fun getDatabase(context: Context): CbtDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE?.let { return@synchronized it }

                val database = Room.databaseBuilder(
                    context.applicationContext,
                    CbtDatabase::class.java,
                    "cbt_database"
                )
                    .build()

                INSTANCE = database
                database
            }
        }
    }
}
