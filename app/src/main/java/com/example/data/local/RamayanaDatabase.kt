package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [VerseRecordEntity::class, CorpusSummaryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class RamayanaDatabase : RoomDatabase() {
    abstract fun corpusDao(): CorpusDao

    companion object {
        @Volatile
        private var instance: RamayanaDatabase? = null

        fun getInstance(context: Context): RamayanaDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    RamayanaDatabase::class.java,
                    "ramayana_corpus.db"
                ).build().also { instance = it }
            }
        }
    }
}
