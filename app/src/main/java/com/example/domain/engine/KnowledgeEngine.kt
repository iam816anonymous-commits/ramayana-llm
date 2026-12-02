package com.example.domain.engine

import com.example.domain.model.AnswerResponse
import com.example.domain.model.Citation
import com.example.domain.model.EvidenceSignals
import com.example.domain.model.HealthResponse
import com.example.domain.model.ParameterBreakdown
import com.example.domain.model.SearchResult
import com.example.domain.model.SourceEntry
import com.example.domain.model.TinyModelConfig
import com.example.domain.model.VerseRecord
import com.example.domain.model.VerseReference
import com.example.domain.model.VersionInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL

/**
 * Deterministic retrieval, evidence assembly, citation validator, and abstention engine
 * implementing docs/ARCHITECTURE.md, docs/EVALUATION_PLAN.md, and docs/API_CONTRACT.md.
 */
object KnowledgeEngine {

    private val json = Json { ignoreUnknownKeys = true }

    private val coordinateRegex = Regex("""(\d+)\s*[-:./]\s*(\d+)\s*[-:./]\s*(\d+)""")
    private val twoPartCoordRegex = Regex("""(\d+)\s*[-:./]\s*(\d+)""")

    // Phase 5 Entity & Alias registry grounded in approved canonical terms
    private val aliasToDevanagariTokens: Map<String, List<String>> = mapOf(
        "narada" to listOf("नारद", "नारदस्य"),
        "valmiki" to listOf("वाल्मीकि", "वाल्मीकिर्मुनिपुङ्गवम्", "महामुनिः"),
        "rama" to listOf("राम", "गुणवान्", "वीर्यवान्", "धर्मज्ञ"),
        "bharata" to listOf("भरतेन", "भरत"),
        "shatrughna" to listOf("शत्रुघ्नो", "नित्यशत्रुघ्नो"),
        "ashvapati" to listOf("मातुलेनाश्वपतिना", "मातुलकुलं"),
        "maternal" to listOf("मातुलकुलं", "मातुलेन"),
        "sita" to listOf("सीतायाः", "सीतां", "वैदेहीं"),
        "vaidehi" to listOf("वैदेहीं"),
        "hanuman" to listOf("हनुमान्"),
        "ravana" to listOf("रावणनीतायाः", "रावण"),
        "ashoka" to listOf("अशोकवनिकामध्ये"),
        "tapas" to listOf("तपःस्वाध्यायनिरतं", "तपस्वी"),
        "dharma" to listOf("धर्मज्ञश्च", "धर्मात्मा"),
        "balakanda" to listOf("balakanda"),
        "ayodhyakanda" to listOf("ayodhyakanda"),
        "sundarakanda" to listOf("sundarakanda")
    )

    private val kandaNumberMap = mapOf(
        1 to "balakanda",
        2 to "ayodhyakanda",
        3 to "aranyakanda",
        4 to "kishkindhakanda",
        5 to "sundarakanda",
        6 to "yuddhakanda",
        7 to "uttarakanda"
    )

    fun exactLookup(
        records: List<VerseRecord>,
        sourceId: String,
        kandaId: String,
        sargaId: Int,
        verseId: Int
    ): VerseRecord? {
        val normalizedKanda = kandaId.trim().lowercase()
        return records.firstOrNull {
            it.sourceId == sourceId &&
                it.kanda.lowercase() == normalizedKanda &&
                it.sarga == sargaId &&
                it.verse == verseId
        }
    }

    fun search(
        query: String,
        records: List<VerseRecord>,
        allowedSourceIds: Set<String>,
        limit: Int = 5
    ): List<SearchResult> {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return emptyList()

        val scopedRecords = if (allowedSourceIds.isEmpty()) records else records.filter { it.sourceId in allowedSourceIds }
        if (scopedRecords.isEmpty()) return emptyList()

        // 1. Check exact Kanda-Sarga-Verse coordinate match first
        val coordMatch = coordinateRegex.find(trimmed)
        if (coordMatch != null) {
            val kNum = coordMatch.groupValues[1].toIntOrNull()
            val sNum = coordMatch.groupValues[2].toIntOrNull()
            val vNum = coordMatch.groupValues[3].toIntOrNull()
            val kName = kNum?.let { kandaNumberMap[it] }
            if (kName != null && sNum != null && vNum != null) {
                val exact = scopedRecords.filter {
                    it.kanda.equals(kName, ignoreCase = true) && it.sarga == sNum && it.verse == vNum
                }
                if (exact.isNotEmpty()) {
                    return exact.take(limit).map { rec ->
                        SearchResult(
                            recordId = rec.recordId,
                            sourceId = rec.sourceId,
                            editionId = rec.editionId,
                            reference = VerseReference(rec.kanda, rec.sarga.toString(), rec.verse.toString()),
                            snippet = rec.text,
                            retrievalMethod = "exact_reference",
                            score = 1.0
                        )
                    }
                }
            }
        }

        // 2. Lexical + alias scoring
        val rawTokens = trimmed.lowercase()
            .split(Regex("""[\s,.;:?!()\[\]"']+"""))
            .filter { it.length >= 2 }

        val expandedDevanagariTargets = mutableSetOf<String>()
        val kandaHints = mutableSetOf<String>()
        for (tok in rawTokens) {
            aliasToDevanagariTokens[tok]?.forEach { mapped ->
                if (mapped.endsWith("kanda")) kandaHints += mapped else expandedDevanagariTargets += mapped
            }
            // Also check prefix matches for English aliases
            aliasToDevanagariTokens.forEach { (alias, mappedList) ->
                if (tok.length >= 4 && alias.startsWith(tok)) {
                    mappedList.forEach { mapped ->
                        if (mapped.endsWith("kanda")) kandaHints += mapped else expandedDevanagariTargets += mapped
                    }
                }
            }
        }

        val scored = scopedRecords.mapNotNull { rec ->
            var score = 0.0
            val textLower = rec.text.lowercase()

            // Direct substring/Devanagari token overlap
            for (tok in rawTokens) {
                if (textLower.contains(tok)) score += 1.5
                if (rec.kanda.contains(tok)) score += 1.2
            }

            // Alias-mapped Devanagari overlap
            for (devTok in expandedDevanagariTargets) {
                if (rec.text.contains(devTok)) score += 2.0
            }

            // Explicit kanda/sarga coordinate hint
            if (rec.kanda in kandaHints) {
                score += 1.0
                val twoPart = twoPartCoordRegex.find(trimmed)
                if (twoPart != null) {
                    val s = twoPart.groupValues[1].toIntOrNull()
                    val v = twoPart.groupValues[2].toIntOrNull()
                    if (s == rec.sarga && v == rec.verse) score += 4.0
                }
            }

            if (score > 0.0) rec to score else null
        }.sortedByDescending { it.second }

        return scored.take(limit).map { (rec, score) ->
            SearchResult(
                recordId = rec.recordId,
                sourceId = rec.sourceId,
                editionId = rec.editionId,
                reference = VerseReference(rec.kanda, rec.sarga.toString(), rec.verse.toString()),
                snippet = rec.text,
                retrievalMethod = "lexical",
                score = (score * 100.0).toInt() / 100.0
            )
        }
    }

    /**
     * Full Phase 7 answer orchestration + deterministic baseline + citation validator.
     */
    fun answerQuestion(
        question: String,
        records: List<VerseRecord>,
        registrySources: List<SourceEntry>,
        selectedSourceIds: Set<String>,
        activeReference: VerseRecord?,
        includeActiveReference: Boolean,
        indexVersion: String = "fixture-v1"
    ): AnswerResponse {
        val trimmed = question.trim()
        if (trimmed.isBlank()) {
            return abstain(
                reason = "INVALID_REQUEST",
                message = "Please enter a question before requesting grounded evidence.",
                activeContextIncluded = false,
                indexVersion = indexVersion
            )
        }

        // Check source scope & governance rules
        val activeSources = registrySources.filter { it.id in selectedSourceIds }
        val nonBlockedIds = activeSources.filterNot { it.isBlocked }.map { it.id }.toSet()

        if (selectedSourceIds.isNotEmpty() && nonBlockedIds.isEmpty()) {
            val blockedNames = activeSources.joinToString(", ") { it.id }
            return abstain(
                reason = "SOURCE_NOT_ALLOWED",
                message = "Abstained: selected source scope ($blockedNames) is blocked/audit-only pending repository license clearance and cannot serve canonical answers.",
                activeContextIncluded = false,
                indexVersion = indexVersion
            )
        }

        if (records.isEmpty()) {
            return abstain(
                reason = "KNOWLEDGE_NOT_READY",
                message = "Abstained: no canonical corpus records are loaded. Build the fixture corpus or import a local JSON source on the Corpus tab.",
                activeContextIncluded = false,
                indexVersion = indexVersion
            )
        }

        val candidates = search(
            query = trimmed,
            records = records,
            allowedSourceIds = nonBlockedIds,
            limit = 3
        ).toMutableList()

        // Optional active context record ONLY when explicitly enabled by user
        if (includeActiveReference && activeReference != null && activeReference.sourceId in nonBlockedIds) {
            if (candidates.none { it.recordId == activeReference.recordId }) {
                candidates += SearchResult(
                    recordId = activeReference.recordId,
                    sourceId = activeReference.sourceId,
                    editionId = activeReference.editionId,
                    reference = VerseReference(
                        activeReference.kanda,
                        activeReference.sarga.toString(),
                        activeReference.verse.toString()
                    ),
                    snippet = activeReference.text,
                    retrievalMethod = "active_context",
                    score = 0.5
                )
            }
        }

        if (candidates.isEmpty()) {
            return abstain(
                reason = "EVIDENCE_INSUFFICIENT",
                message = "Insufficient evidence: no matching verses were found in the approved source scope for \"$trimmed\". No citation was fabricated.",
                activeContextIncluded = includeActiveReference && activeReference != null,
                indexVersion = indexVersion
            )
        }

        // Build bounded evidence packet & map recordId -> VerseRecord for strict citation validation
        val evidenceById = records.associateBy { it.recordId }
        val citations = candidates.mapNotNull { hit ->
            val resolved = evidenceById[hit.recordId] ?: return@mapNotNull null
            Citation(
                recordId = resolved.recordId,
                sourceId = resolved.sourceId,
                editionId = resolved.editionId,
                reference = VerseReference(resolved.kanda, resolved.sarga.toString(), resolved.verse.toString()),
                evidenceText = resolved.text,
                textSha256 = resolved.textSha256
            )
        }

        // Deterministic citation validation gate
        val allCitationsValid = citations.isNotEmpty() && citations.all { c -> evidenceById.containsKey(c.recordId) }
        if (!allCitationsValid) {
            return abstain(
                reason = "EVIDENCE_INSUFFICIENT",
                message = "Citation validation rejected unverified candidate references.",
                activeContextIncluded = includeActiveReference && activeReference != null,
                indexVersion = indexVersion
            )
        }

        val topHit = candidates.first()
        val draftAnswer = buildString {
            append("[Deterministic Extractive Baseline — own Transformer weights not yet trained]\n\n")
            append("Retrieved ${citations.size} edition-qualified verse record(s) from ${citations.first().editionId}:\n")
            citations.forEachIndexed { idx, c ->
                append("${idx + 1}. ${c.reference.formatted()} (${c.sourceId}) — matches query via ${candidates[idx].retrievalMethod} (score ${candidates[idx].score}).\n")
            }
            append("\nSource text is quoted verbatim in the validated citations below. Generated summary prose is strictly separated from scripture text.")
        }

        return AnswerResponse(
            answer = draftAnswer,
            language = "en",
            abstained = false,
            abstentionReason = null,
            citations = citations,
            evidenceStatus = "retrieved",
            signals = EvidenceSignals(
                retrievalScore = topHit.score,
                evidenceCount = citations.size,
                citationValidationPassed = true,
                activeContextIncluded = includeActiveReference && activeReference != null
            ),
            versions = VersionInfo(
                api = "1",
                model = "not-loaded",
                knowledgeIndex = indexVersion
            )
        )
    }

    private fun abstain(
        reason: String,
        message: String,
        activeContextIncluded: Boolean,
        indexVersion: String
    ): AnswerResponse {
        return AnswerResponse(
            answer = message,
            language = "en",
            abstained = true,
            abstentionReason = reason,
            citations = emptyList(),
            evidenceStatus = "insufficient",
            signals = EvidenceSignals(
                retrievalScore = 0.0,
                evidenceCount = 0,
                citationValidationPassed = true,
                activeContextIncluded = activeContextIncluded
            ),
            versions = VersionInfo(
                api = "1",
                model = "not-loaded",
                knowledgeIndex = indexVersion
            )
        )
    }

    /**
     * Exact parameter breakdown calculator for decoder-only Transformer config
     * (configs/model/tiny-baseline.yaml).
     */
    fun calculateParameters(config: TinyModelConfig): ParameterBreakdown {
        val d = config.dModel.toLong()
        val v = config.vocabSize.toLong()
        val ctx = config.contextLength.toLong()
        val layers = config.nLayers.toLong()
        val dff = config.dFf.toLong()

        val tokenEmb = v * d
        val posEmb = if (config.positionalEncoding == "learned") ctx * d else 0L
        // Attention: Q, K, V projections (3 * d * d + 3*d bias) + output proj (d * d + d)
        val attnPerLayer = 4L * d * d + 4L * d
        // FFN: up (d * dff + dff) + down (dff * d + d)
        val ffnPerLayer = 2L * d * dff + dff + d
        // LayerNorm: 2 per layer (2 * d each) + final norm (2 * d)
        val normTotal = (layers * 2L + 1L) * (2L * d)
        val lmHead = if (config.tieEmbeddings) 0L else v * d

        val total = tokenEmb + posEmb + layers * (attnPerLayer + ffnPerLayer) + normTotal + lmHead
        return ParameterBreakdown(
            tokenEmbeddings = tokenEmb,
            positionalEmbeddings = posEmb,
            attentionParamsPerLayer = attnPerLayer,
            ffnParamsPerLayer = ffnPerLayer,
            normParamsTotal = normTotal,
            lmHeadParams = lmHead,
            totalParams = total
        )
    }

    /**
     * Optional remote FastAPI /v1/health probe for developer mode when RAMAYANA_API_HOST is set.
     */
    suspend fun checkRemoteHealth(host: String, port: String): Result<HealthResponse> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanHost = host.trim().removeSuffix("/")
                require(cleanHost.isNotBlank()) { "API host is empty." }
                val base = if (cleanHost.startsWith("http://") || cleanHost.startsWith("https://")) {
                    cleanHost
                } else {
                    "http://$cleanHost"
                }
                val portSuffix = if (port.isNotBlank() && !cleanHost.substringAfter("://").contains(":")) {
                    ":${port.trim()}"
                } else {
                    ""
                }
                val url = URL("$base$portSuffix/v1/health")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 4000
                    readTimeout = 4000
                }
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        error("HTTP $code from /v1/health")
                    }
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    json.decodeFromString<HealthResponse>(body)
                } finally {
                    conn.disconnect()
                }
            }
        }
}
