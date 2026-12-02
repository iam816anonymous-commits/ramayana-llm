package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "verse_records")
data class VerseRecordEntity(
    @PrimaryKey val recordId: String,
    val sourceId: String,
    val editionId: String,
    val language: String,
    val contentType: String,
    val kanda: String,
    val sarga: Int,
    val verse: Int,
    val verseIndex: Int,
    val sourceKandaNumber: String?,
    val sourceChapterNumber: Int,
    val sourceFile: String,
    val text: String,
    val textSha256: String,
    val split: String,
    val duplicateProvenanceJson: String,
    val rightsStatus: String
)

@Entity(tableName = "corpus_summary")
data class CorpusSummaryEntity(
    @PrimaryKey val id: Int = 1,
    val sourceId: String,
    val editionId: String,
    val recordsTotal: Int,
    val trainRecords: Int,
    val validationRecords: Int,
    val duplicatesRemoved: Int,
    val validationPercentTarget: Int,
    val trainingApproved: Boolean,
    val note: String,
    val indexVersion: String
)
