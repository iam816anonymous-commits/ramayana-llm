package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CorpusDao {

    @Query("SELECT * FROM verse_records ORDER BY kanda ASC, sarga ASC, verse ASC")
    fun observeAllRecords(): Flow<List<VerseRecordEntity>>

    @Query("SELECT * FROM corpus_summary WHERE id = 1")
    fun observeSummary(): Flow<CorpusSummaryEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecords(records: List<VerseRecordEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSummary(summary: CorpusSummaryEntity)

    @Query("DELETE FROM verse_records")
    suspend fun clearRecords()

    @Query("DELETE FROM corpus_summary")
    suspend fun clearSummary()

    @Transaction
    suspend fun replaceCorpus(records: List<VerseRecordEntity>, summary: CorpusSummaryEntity) {
        clearRecords()
        clearSummary()
        insertRecords(records)
        insertSummary(summary)
    }

    @Transaction
    suspend fun clearAllCorpus() {
        clearRecords()
        clearSummary()
    }
}
