package com.example.domain.corpus

import com.example.domain.model.CorpusBuildSummary
import com.example.domain.model.DatasetInspectionReport
import com.example.domain.model.ProvenanceEntry
import com.example.domain.model.VerseRecord
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.text.Normalizer

/**
 * Kotlin port of scripts/build_corpus.py and scripts/inspect_dataset.py.
 * Preserves NFC normalization, Devanagari/ASCII verse coordinate parsing,
 * deterministic Sarga-level split hashing, and duplicate provenance tracking.
 */
object CorpusBuilder {

    const val DEFAULT_SOURCE_ID = "venkatreddy_ramayana_book"
    const val DEFAULT_EDITION_ID = "venkatreddy_sanskrit_wikisource_aligned"

    private val markerRegex = Regex("""॥\s*([0-9०-९]+)-([0-9०-९]+)-([0-9०-९]+)\s*॥\s*$""")
    private val whitespaceRegex = Regex("""\s+""")

    private val recognizedTextKeys = setOf(
        "shloka_text", "sanskrit", "verse", "text", "transliteration",
        "translation", "english_translation", "explanation", "meaning", "comments"
    )

    private val jsonParser = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun clean(text: String): String {
        val nfc = Normalizer.normalize(text, Normalizer.Form.NFC)
        return whitespaceRegex.replace(nfc, " ").trim()
    }

    fun digest(text: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun parseIndicDigits(raw: String): Int? {
        val normalized = buildString {
            for (ch in raw) {
                when (ch) {
                    in '0'..'9' -> append(ch)
                    in '०'..'९' -> append(('0'.code + (ch.code - '०'.code)).toChar())
                }
            }
        }
        return normalized.toIntOrNull()
    }

    /**
     * Exact port of Python split_for_sarga(kanda, sarga, validation_percent).
     * Uses SHA-256("$kanda:$sarga")[:4] big-endian unsigned int mod 100.
     */
    fun splitForSarga(kanda: String, sarga: Int, validationPercent: Int): String {
        require(validationPercent in 0..100) { "validationPercent must be 0..100" }
        if (validationPercent == 0) return "train"
        if (validationPercent == 100) return "validation"
        val raw = MessageDigest.getInstance("SHA-256")
            .digest("$kanda:$sarga".toByteArray(Charsets.UTF_8))
        val unsignedFirst4Bytes = ByteBuffer.wrap(raw, 0, 4).int.toLong() and 0xFFFFFFFFL
        return if ((unsignedFirst4Bytes % 100L) < validationPercent.toLong()) "validation" else "train"
    }

    data class BuildResult(
        val records: List<VerseRecord>,
        val summary: CorpusBuildSummary
    )

    fun buildFromVenkatreddyJson(
        rawJson: String,
        sourceFileLabel: String,
        sourceId: String = DEFAULT_SOURCE_ID,
        editionId: String = DEFAULT_EDITION_ID,
        validationPercent: Int = 20,
        indexVersion: String = "fixture-v1"
    ): BuildResult {
        val stripped = rawJson.removePrefix("\uFEFF")
        val rootElement = jsonParser.parseToJsonElement(stripped)
        if (rootElement !is JsonObject) {
            throw IllegalArgumentException("Expected top-level JSON object keyed by Kanda.")
        }

        val parsedRows = mutableListOf<VerseRecord>()
        for ((kandaKey, container) in rootElement) {
            val containerObj = container as? JsonObject ?: continue
            val chapters = containerObj["chapters"] as? JsonArray ?: continue
            for (chapterEl in chapters) {
                val chapterObj = chapterEl as? JsonObject ?: continue
                val chapterNumber = chapterObj["chapter_number"]?.jsonPrimitive?.intOrNull ?: continue
                val slokas = chapterObj["slokas"] as? JsonArray ?: continue
                slokas.forEachIndexed { zeroIdx, slokaEl ->
                    val rawText = runCatching { slokaEl.jsonPrimitive.content }.getOrNull()
                    if (rawText.isNullOrBlank()) return@forEachIndexed
                    val index = zeroIdx + 1
                    val cleanedText = clean(rawText)
                    val marker = markerRegex.find(cleanedText)
                    val markerKanda = marker?.groupValues?.get(1)
                    val markerSarga = marker?.groupValues?.get(2)?.let(::parseIndicDigits) ?: chapterNumber
                    val verseNum = marker?.groupValues?.get(3)?.let(::parseIndicDigits) ?: index
                    val kandaNormalized = kandaKey.lowercase()
                    val recordId = "${sourceId}:${editionId}:${kandaNormalized}:${markerSarga}:${verseNum}:${index}"
                    parsedRows += VerseRecord(
                        recordId = recordId,
                        sourceId = sourceId,
                        editionId = editionId,
                        language = "sa",
                        contentType = "moolam",
                        kanda = kandaNormalized,
                        sarga = markerSarga,
                        verse = verseNum,
                        verseIndex = index,
                        sourceKandaNumber = markerKanda,
                        sourceChapterNumber = chapterNumber,
                        sourceFile = sourceFileLabel,
                        text = cleanedText,
                        textSha256 = digest(cleanedText),
                        split = "train",
                        duplicateProvenance = emptyList(),
                        rightsStatus = "source_level_rights_review_required"
                    )
                }
            }
        }

        if (parsedRows.isEmpty()) {
            throw IllegalArgumentException("No valid sloka records parsed from JSON. Check Venkatreddy Kanda/chapters/slokas schema.")
        }

        val canonical = LinkedHashMap<String, VerseRecord>()
        var duplicatesRemoved = 0

        for (row in parsedRows) {
            val dedupKey = clean(row.text)
            val existing = canonical[dedupKey]
            if (existing != null) {
                val dupEntry = ProvenanceEntry(
                    sourceId = row.sourceId,
                    editionId = row.editionId,
                    kanda = row.kanda,
                    sarga = row.sarga,
                    verse = row.verse,
                    verseIndex = row.verseIndex,
                    sourceKandaNumber = row.sourceKandaNumber,
                    sourceChapterNumber = row.sourceChapterNumber,
                    sourceFile = row.sourceFile
                )
                canonical[dedupKey] = existing.copy(
                    duplicateProvenance = existing.duplicateProvenance + dupEntry
                )
                duplicatesRemoved += 1
            } else {
                val split = splitForSarga(row.kanda, row.sarga, validationPercent)
                canonical[dedupKey] = row.copy(split = split)
            }
        }

        val finalRecords = canonical.values.toList()
        val trainCount = finalRecords.count { it.split == "train" }
        val valCount = finalRecords.count { it.split == "validation" }

        val summary = CorpusBuildSummary(
            sourceId = sourceId,
            editionId = editionId,
            recordsTotal = finalRecords.size,
            trainRecords = trainCount,
            validationRecords = valCount,
            duplicatesRemoved = duplicatesRemoved,
            validationPercentTarget = validationPercent,
            trainingApproved = false,
            note = "Rights review is required before any training.",
            indexVersion = indexVersion
        )
        return BuildResult(records = finalRecords, summary = summary)
    }

    /**
     * Port of scripts/inspect_dataset.py: walks JSON payload, counts recognized
     * text fields and byte footprint without exposing raw scripture in logs.
     */
    fun inspectJsonPayload(fileName: String, rawBytes: ByteArray): DatasetInspectionReport {
        val errors = mutableListOf<String>()
        val fieldCounts = linkedMapOf<String, Int>()
        var recordCount = 0

        try {
            val text = rawBytes.toString(Charsets.UTF_8).removePrefix("\uFEFF")
            val element = jsonParser.parseToJsonElement(text)

            fun walk(node: JsonElement) {
                when (node) {
                    is JsonObject -> {
                        var hasTextField = false
                        for ((k, v) in node) {
                            val lower = k.lowercase()
                            if (lower in recognizedTextKeys) {
                                val str = runCatching { v.jsonPrimitive.content }.getOrNull()
                                if (!str.isNullOrBlank()) {
                                    hasTextField = true
                                    fieldCounts[k] = (fieldCounts[k] ?: 0) + 1
                                }
                            }
                            if (lower == "slokas" && v is JsonArray && v.isNotEmpty()) {
                                val nonBlank = v.count { el ->
                                    runCatching { el.jsonPrimitive.content }.getOrNull()?.isNotBlank() == true
                                }
                                if (nonBlank > 0) {
                                    fieldCounts["slokas[]"] = (fieldCounts["slokas[]"] ?: 0) + nonBlank
                                    recordCount += nonBlank
                                }
                            }
                        }
                        if (hasTextField) recordCount += 1
                        node.values.forEach(::walk)
                    }
                    is JsonArray -> node.forEach(::walk)
                    else -> Unit
                }
            }

            walk(element)
        } catch (e: Exception) {
            errors += "$fileName: ${e.message ?: "Invalid JSON"}"
        }

        return DatasetInspectionReport(
            fileCount = 1,
            totalBytes = rawBytes.size.toLong(),
            recordCount = recordCount,
            fieldFrequencies = fieldCounts,
            fileErrors = errors
        )
    }
}
