package com.example.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SourceRegistry(
    @SerialName("schema_version") val schemaVersion: Int,
    val project: String,
    @SerialName("selection_doc") val selectionDoc: String,
    val sources: List<SourceEntry>,
    @SerialName("excluded_as_duplicate") val excludedAsDuplicate: ExcludedDuplicate? = null
)

@Serializable
data class SourceEntry(
    val id: String,
    val repository: String,
    val url: String,
    @SerialName("clone_url") val cloneUrl: String,
    val ref: String,
    val role: String,
    @SerialName("training_candidate") val trainingCandidate: Boolean,
    val status: String,
    val languages: List<String>,
    @SerialName("reported_counts") val reportedCounts: Map<String, Int> = emptyMap(),
    @SerialName("provenance_note") val provenanceNote: String,
    @SerialName("sparse_paths") val sparsePaths: List<String> = emptyList(),
    @SerialName("dedup_group") val dedupGroup: String
) {
    val isBlocked: Boolean
        get() = status.startsWith("blocked") || !trainingCandidate
}

@Serializable
data class ExcludedDuplicate(
    val repository: String,
    val url: String,
    val reason: String
)

@Serializable
data class ProvenanceEntry(
    @SerialName("source_id") val sourceId: String,
    @SerialName("edition_id") val editionId: String,
    val kanda: String,
    val sarga: Int,
    val verse: Int,
    @SerialName("verse_index") val verseIndex: Int,
    @SerialName("source_kanda_number") val sourceKandaNumber: String? = null,
    @SerialName("source_chapter_number") val sourceChapterNumber: Int,
    @SerialName("source_file") val sourceFile: String
)

@Serializable
data class VerseRecord(
    @SerialName("record_id") val recordId: String,
    @SerialName("source_id") val sourceId: String,
    @SerialName("edition_id") val editionId: String,
    val language: String,
    @SerialName("content_type") val contentType: String = "moolam",
    val kanda: String,
    val sarga: Int,
    val verse: Int,
    @SerialName("verse_index") val verseIndex: Int,
    @SerialName("source_kanda_number") val sourceKandaNumber: String? = null,
    @SerialName("source_chapter_number") val sourceChapterNumber: Int,
    @SerialName("source_file") val sourceFile: String,
    val text: String,
    @SerialName("text_sha256") val textSha256: String,
    val split: String = "train",
    @SerialName("duplicate_provenance") val duplicateProvenance: List<ProvenanceEntry> = emptyList(),
    @SerialName("rights_status") val rightsStatus: String = "source_level_rights_review_required"
)

@Serializable
data class CorpusBuildSummary(
    @SerialName("source_id") val sourceId: String,
    @SerialName("edition_id") val editionId: String,
    @SerialName("records_total") val recordsTotal: Int,
    @SerialName("train_records") val trainRecords: Int,
    @SerialName("validation_records") val validationRecords: Int,
    @SerialName("duplicates_removed") val duplicatesRemoved: Int,
    @SerialName("validation_percent_target") val validationPercentTarget: Int,
    @SerialName("training_approved") val trainingApproved: Boolean = false,
    val note: String,
    @SerialName("index_version") val indexVersion: String = "fixture-v1"
)

@Serializable
data class DatasetInspectionReport(
    val fileCount: Int,
    val totalBytes: Long,
    val recordCount: Int,
    val fieldFrequencies: Map<String, Int>,
    val fileErrors: List<String>
)

@Serializable
data class VerseReference(
    @SerialName("kanda_id") val kandaId: String,
    @SerialName("sarga_id") val sargaId: String,
    @SerialName("verse_id") val verseId: String
) {
    fun formatted(): String = "$kandaId / sarga-$sargaId / verse-$verseId"
}

@Serializable
data class SearchResult(
    @SerialName("record_id") val recordId: String,
    @SerialName("source_id") val sourceId: String,
    @SerialName("edition_id") val editionId: String,
    val reference: VerseReference,
    val snippet: String,
    @SerialName("retrieval_method") val retrievalMethod: String,
    val score: Double
)

@Serializable
data class Citation(
    @SerialName("record_id") val recordId: String,
    @SerialName("source_id") val sourceId: String,
    @SerialName("edition_id") val editionId: String,
    val reference: VerseReference,
    @SerialName("evidence_text") val evidenceText: String,
    @SerialName("text_sha256") val textSha256: String = ""
)

@Serializable
data class EvidenceSignals(
    @SerialName("retrieval_score") val retrievalScore: Double,
    @SerialName("evidence_count") val evidenceCount: Int,
    @SerialName("citation_validation_passed") val citationValidationPassed: Boolean,
    @SerialName("active_context_included") val activeContextIncluded: Boolean
)

@Serializable
data class VersionInfo(
    val api: String = "1",
    val model: String = "not-loaded",
    @SerialName("knowledge_index") val knowledgeIndex: String = "fixture-v1"
)

@Serializable
data class AnswerResponse(
    val answer: String,
    val language: String = "en",
    val abstained: Boolean,
    @SerialName("abstention_reason") val abstentionReason: String? = null,
    val citations: List<Citation> = emptyList(),
    @SerialName("evidence_status") val evidenceStatus: String,
    val signals: EvidenceSignals,
    val versions: VersionInfo = VersionInfo()
)

@Serializable
data class HealthModelStatus(
    val loaded: Boolean = false,
    @SerialName("model_version") val modelVersion: String? = null
)

@Serializable
data class HealthKnowledgeStatus(
    val loaded: Boolean = true,
    @SerialName("index_version") val indexVersion: String? = "fixture-v1"
)

@Serializable
data class HealthResponse(
    val status: String = "ok",
    @SerialName("api_version") val apiVersion: String = "1",
    val model: HealthModelStatus = HealthModelStatus(),
    val knowledge: HealthKnowledgeStatus = HealthKnowledgeStatus()
)

data class TinyModelConfig(
    val name: String = "ramayana_tiny_baseline",
    val architecture: String = "decoder_only_transformer",
    val vocabSize: Int = 2048,
    val contextLength: Int = 256,
    val dModel: Int = 128,
    val nLayers: Int = 4,
    val nHeads: Int = 4,
    val dFf: Int = 512,
    val dropout: Double = 0.1,
    val norm: String = "layer_norm",
    val positionalEncoding: String = "learned",
    val tieEmbeddings: Boolean = true,
    val initSeed: Int = 1234,
    val pretrainedWeights: String? = null
)

data class ParameterBreakdown(
    val tokenEmbeddings: Long,
    val positionalEmbeddings: Long,
    val attentionParamsPerLayer: Long,
    val ffnParamsPerLayer: Long,
    val normParamsTotal: Long,
    val lmHeadParams: Long,
    val totalParams: Long
) {
    val fp32MemoryMb: Double get() = (totalParams * 4.0) / (1024.0 * 1024.0)
    val bf16MemoryMb: Double get() = (totalParams * 2.0) / (1024.0 * 1024.0)
}

data class TrainingConfigSpec(
    val id: String,
    val name: String,
    val stage: String,
    val seed: Int,
    val maxSteps: Int,
    val batchSizeSequences: Int,
    val learningRate: String,
    val optimizer: String,
    val notes: String
)

data class RoadmapMilestone(
    val code: String,
    val title: String,
    val gate: String,
    val status: String
)

data class AdrRecord(
    val id: String,
    val title: String,
    val decision: String,
    val reason: String
)
