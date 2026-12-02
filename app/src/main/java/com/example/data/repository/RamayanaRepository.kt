package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.CorpusDao
import com.example.data.local.CorpusSummaryEntity
import com.example.data.local.VerseRecordEntity
import com.example.domain.corpus.CorpusBuilder
import com.example.domain.model.CorpusBuildSummary
import com.example.domain.model.DatasetInspectionReport
import com.example.domain.model.ProvenanceEntry
import com.example.domain.model.SourceRegistry
import com.example.domain.model.VerseRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class RamayanaRepository(
    private val context: Context,
    private val corpusDao: CorpusDao
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    val recordsFlow: Flow<List<VerseRecord>> = corpusDao.observeAllRecords().map { entities ->
        entities.map { it.toDomain() }
    }

    val summaryFlow: Flow<CorpusBuildSummary?> = corpusDao.observeSummary().map { entity ->
        entity?.toDomain()
    }

    suspend fun loadSourceRegistry(): SourceRegistry = withContext(Dispatchers.IO) {
        val raw = context.assets.open("source_registry.json").bufferedReader().use { it.readText() }
        json.decodeFromString<SourceRegistry>(raw)
    }

    suspend fun buildBundledFixtureCorpus(validationPercent: Int = 20): Pair<CorpusBuildSummary, DatasetInspectionReport> =
        withContext(Dispatchers.IO) {
            val bytes = context.assets.open("fixture_corpus.json").use { it.readBytes() }
            val report = CorpusBuilder.inspectJsonPayload("fixture_corpus.json", bytes)
            val result = CorpusBuilder.buildFromVenkatreddyJson(
                rawJson = bytes.toString(Charsets.UTF_8),
                sourceFileLabel = "fixtures/fixture_corpus.json",
                validationPercent = validationPercent,
                indexVersion = "fixture-v1"
            )
            corpusDao.replaceCorpus(
                records = result.records.map { it.toEntity() },
                summary = result.summary.toEntity()
            )
            result.summary to report
        }

    suspend fun importAndBuildFromUri(
        uri: Uri,
        fileName: String,
        validationPercent: Int = 20
    ): Pair<CorpusBuildSummary, DatasetInspectionReport> = withContext(Dispatchers.IO) {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Unable to open selected document.")
        val report = CorpusBuilder.inspectJsonPayload(fileName, bytes)
        val result = CorpusBuilder.buildFromVenkatreddyJson(
            rawJson = bytes.toString(Charsets.UTF_8),
            sourceFileLabel = fileName,
            validationPercent = validationPercent,
            indexVersion = "local-import-v1"
        )
        corpusDao.replaceCorpus(
            records = result.records.map { it.toEntity() },
            summary = result.summary.toEntity()
        )
        result.summary to report
    }

    suspend fun clearCorpus() = withContext(Dispatchers.IO) {
        corpusDao.clearAllCorpus()
    }

    private fun VerseRecordEntity.toDomain(): VerseRecord {
        val dupList = runCatching {
            json.decodeFromString<List<ProvenanceEntry>>(duplicateProvenanceJson)
        }.getOrDefault(emptyList())
        return VerseRecord(
            recordId = recordId,
            sourceId = sourceId,
            editionId = editionId,
            language = language,
            contentType = contentType,
            kanda = kanda,
            sarga = sarga,
            verse = verse,
            verseIndex = verseIndex,
            sourceKandaNumber = sourceKandaNumber,
            sourceChapterNumber = sourceChapterNumber,
            sourceFile = sourceFile,
            text = text,
            textSha256 = textSha256,
            split = split,
            duplicateProvenance = dupList,
            rightsStatus = rightsStatus
        )
    }

    private fun VerseRecord.toEntity(): VerseRecordEntity {
        return VerseRecordEntity(
            recordId = recordId,
            sourceId = sourceId,
            editionId = editionId,
            language = language,
            contentType = contentType,
            kanda = kanda,
            sarga = sarga,
            verse = verse,
            verseIndex = verseIndex,
            sourceKandaNumber = sourceKandaNumber,
            sourceChapterNumber = sourceChapterNumber,
            sourceFile = sourceFile,
            text = text,
            textSha256 = textSha256,
            split = split,
            duplicateProvenanceJson = json.encodeToString(duplicateProvenance),
            rightsStatus = rightsStatus
        )
    }

    private fun CorpusSummaryEntity.toDomain(): CorpusBuildSummary {
        return CorpusBuildSummary(
            sourceId = sourceId,
            editionId = editionId,
            recordsTotal = recordsTotal,
            trainRecords = trainRecords,
            validationRecords = validationRecords,
            duplicatesRemoved = duplicatesRemoved,
            validationPercentTarget = validationPercentTarget,
            trainingApproved = trainingApproved,
            note = note,
            indexVersion = indexVersion
        )
    }

    private fun CorpusBuildSummary.toEntity(): CorpusSummaryEntity {
        return CorpusSummaryEntity(
            id = 1,
            sourceId = sourceId,
            editionId = editionId,
            recordsTotal = recordsTotal,
            trainRecords = trainRecords,
            validationRecords = validationRecords,
            duplicatesRemoved = duplicatesRemoved,
            validationPercentTarget = validationPercentTarget,
            trainingApproved = trainingApproved,
            note = note,
            indexVersion = indexVersion
        )
    }
}
