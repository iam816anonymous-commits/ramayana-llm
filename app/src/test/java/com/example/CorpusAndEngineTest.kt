package com.example

import com.example.domain.catalog.ArchitectureCatalog
import com.example.domain.corpus.CorpusBuilder
import com.example.domain.engine.KnowledgeEngine
import com.example.domain.model.SourceEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CorpusAndEngineTest {

    @Test
    fun cleanNfcAndWhitespaceMatchesPythonPort() {
        assertEquals("रामः सीता", CorpusBuilder.clean("  रामः\n सीता "))
    }

    @Test
    fun parseCoordinatesAndDeduplicateRetainsProvenance() {
        val payload = """
            {
              "ayodhyakanda": {
                "chapters": [
                  {
                    "chapter_number": 1,
                    "slokas": ["रामः ॥२-१-१॥", "रामः ॥२-१-१॥"]
                  }
                ]
              }
            }
        """.trimIndent()
        val result = CorpusBuilder.buildFromVenkatreddyJson(
            rawJson = payload,
            sourceFileLabel = "c.json",
            validationPercent = 0
        )
        assertEquals(1, result.summary.recordsTotal)
        assertEquals(1, result.summary.duplicatesRemoved)
        val record = result.records.first()
        assertEquals("ayodhyakanda", record.kanda)
        assertEquals(1, record.sarga)
        assertEquals(1, record.verse)
        assertEquals(1, record.duplicateProvenance.size)
    }

    @Test
    fun splitForSargaIsDeterministic() {
        val first = CorpusBuilder.splitForSarga("ayodhyakanda", 1, 20)
        val second = CorpusBuilder.splitForSarga("ayodhyakanda", 1, 20)
        assertEquals(first, second)
    }

    @Test
    fun answerEngineGroundsCitationsAndAbstainsOnUnsupportedQueries() {
        val payload = """
            {
              "balakanda": {
                "chapters": [
                  {
                    "chapter_number": 1,
                    "slokas": ["नारदं परिपप्रच्छ वाल्मीकिर्मुनिपुङ्गवम् ॥१-१-१॥"]
                  }
                ]
              }
            }
        """.trimIndent()
        val built = CorpusBuilder.buildFromVenkatreddyJson(payload, "fixture.json", validationPercent = 0)
        val sources = listOf(
            SourceEntry(
                id = CorpusBuilder.DEFAULT_SOURCE_ID,
                repository = "svenkatreddy/Ramayana_Book",
                url = "https://example.com",
                cloneUrl = "https://example.com",
                ref = "master",
                role = "primary",
                trainingCandidate = true,
                status = "source_level_rights_review_required",
                languages = listOf("sa"),
                provenanceNote = "test",
                dedupGroup = "g1"
            ),
            SourceEntry(
                id = "vishvasa_ramayanam",
                repository = "vishvAsa/rAmAyaNam",
                url = "https://example.com",
                cloneUrl = "https://example.com",
                ref = "content",
                role = "audit",
                trainingCandidate = false,
                status = "blocked_no_declared_repository_license_found",
                languages = listOf("sa"),
                provenanceNote = "blocked",
                dedupGroup = "g2"
            )
        )

        val grounded = KnowledgeEngine.answerQuestion(
            question = "Who did Valmiki ask in 1-1-1?",
            records = built.records,
            registrySources = sources,
            selectedSourceIds = setOf(CorpusBuilder.DEFAULT_SOURCE_ID),
            activeReference = null,
            includeActiveReference = false
        )
        assertFalse(grounded.abstained)
        assertEquals(1, grounded.citations.size)
        assertNotNull(KnowledgeEngine.exactLookup(built.records, CorpusBuilder.DEFAULT_SOURCE_ID, "balakanda", 1, 1))

        val abstained = KnowledgeEngine.answerQuestion(
            question = "What is the weather in Tokyo?",
            records = built.records,
            registrySources = sources,
            selectedSourceIds = setOf(CorpusBuilder.DEFAULT_SOURCE_ID),
            activeReference = null,
            includeActiveReference = false
        )
        assertTrue(abstained.abstained)
        assertEquals("EVIDENCE_INSUFFICIENT", abstained.abstentionReason)

        val blocked = KnowledgeEngine.answerQuestion(
            question = "Narada",
            records = built.records,
            registrySources = sources,
            selectedSourceIds = setOf("vishvasa_ramayanam"),
            activeReference = null,
            includeActiveReference = false
        )
        assertTrue(blocked.abstained)
        assertEquals("SOURCE_NOT_ALLOWED", blocked.abstentionReason)
    }

    @Test
    fun tinyBaselineParameterCalculationIsPositive() {
        val breakdown = KnowledgeEngine.calculateParameters(ArchitectureCatalog.tinyBaseline)
        assertTrue(breakdown.totalParams > 500_000L)
        assertEquals(0L, breakdown.lmHeadParams)
    }
}
