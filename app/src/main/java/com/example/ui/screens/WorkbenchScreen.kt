package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AnswerResponse
import com.example.domain.model.Citation
import com.example.domain.model.SearchResult
import com.example.domain.model.VerseRecord
import com.example.ui.MainUiState
import com.example.ui.WorkbenchMode
import com.example.ui.components.HeroManuscriptHeader
import com.example.ui.components.StatusPill

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkbenchScreen(
    state: MainUiState,
    onModeChange: (WorkbenchMode) -> Unit,
    onQuestionChange: (String) -> Unit,
    onSubmitQuestion: () -> Unit,
    onRunSampleQuestion: (String) -> Unit,
    onToggleSource: (String) -> Unit,
    onToggleActiveContext: (Boolean) -> Unit,
    onLookupKandaChange: (String) -> Unit,
    onLookupSargaChange: (String) -> Unit,
    onLookupVerseChange: (String) -> Unit,
    onSubmitLookup: () -> Unit,
    onSearchChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onOpenVerseByRecordId: (String) -> Unit,
    onOpenVerseDetail: (VerseRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
            ) {
                HeroManuscriptHeader(
                    recordsTotal = state.records.size,
                    indexVersion = state.summary?.indexVersion ?: "empty"
                )

                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val modes = listOf(
                        WorkbenchMode.ASK to "Grounded Q&A",
                        WorkbenchMode.EXACT_LOOKUP to "Exact Lookup",
                        WorkbenchMode.SEARCH to "Lexical Search"
                    )
                    modes.forEachIndexed { index, (mode, title) ->
                        SegmentedButton(
                            selected = state.workbenchMode == mode,
                            onClick = { onModeChange(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                            modifier = Modifier.testTag("workbench_mode_${mode.name.lowercase()}")
                        ) {
                            Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                // Edition & Source Scope Filter
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "SOURCE / EDITION SCOPE (NO SILENT MERGING)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        state.sources.forEach { src ->
                            val selected = src.id in state.selectedSourceIds
                            FilterChip(
                                selected = selected,
                                onClick = { onToggleSource(src.id) },
                                label = {
                                    Text(
                                        text = if (src.isBlocked) "${src.id} (blocked)" else src.id,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = if (src.isBlocked) {
                                    {
                                        Icon(
                                            Icons.Outlined.Block,
                                            contentDescription = "Blocked source",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                modifier = Modifier.testTag("scope_chip_${src.id}")
                            )
                        }
                    }
                }
            }
        }

        when (state.workbenchMode) {
            WorkbenchMode.ASK -> {
                item {
                    AskSection(
                        state = state,
                        onQuestionChange = onQuestionChange,
                        onSubmitQuestion = onSubmitQuestion,
                        onRunSampleQuestion = onRunSampleQuestion,
                        onToggleActiveContext = onToggleActiveContext,
                        onOpenVerseByRecordId = onOpenVerseByRecordId
                    )
                }
            }
            WorkbenchMode.EXACT_LOOKUP -> {
                item {
                    ExactLookupSection(
                        state = state,
                        onLookupKandaChange = onLookupKandaChange,
                        onLookupSargaChange = onLookupSargaChange,
                        onLookupVerseChange = onLookupVerseChange,
                        onSubmitLookup = onSubmitLookup,
                        onOpenVerseDetail = onOpenVerseDetail
                    )
                }
            }
            WorkbenchMode.SEARCH -> {
                item {
                    SearchInputSection(
                        query = state.searchInput,
                        onQueryChange = onSearchChange,
                        onSubmit = onSubmitSearch
                    )
                }
                if (state.searchAttempted && state.searchResults.isEmpty()) {
                    item {
                        EmptyResultCard(
                            title = "No matching verses in scoped sources",
                            body = state.errorMessage ?: "Try Sanskrit terms, Kanda names (balakanda, ayodhyakanda, sundarakanda), or coordinates like 2-1-1."
                        )
                    }
                }
                items(state.searchResults, key = { it.recordId }) { result ->
                    SearchResultCard(
                        result = result,
                        onClick = { onOpenVerseByRecordId(result.recordId) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AskSection(
    state: MainUiState,
    onQuestionChange: (String) -> Unit,
    onSubmitQuestion: () -> Unit,
    onRunSampleQuestion: (String) -> Unit,
    onToggleActiveContext: (Boolean) -> Unit,
    onOpenVerseByRecordId: (String) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
    ) {
        OutlinedTextField(
            value = state.questionInput,
            onValueChange = onQuestionChange,
            label = { Text("Ask a scripture question (e.g. Narada, Sita, 2-1-1)") },
            placeholder = { Text("Evidence is retrieved before answering; unsupported queries abstain.") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("question_input")
        )

        // Active reader context opt-in (API_CONTRACT.md §1)
        state.activeContextVerse?.let { active ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Outlined.BookmarkBorder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Include active verse context",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = "${active.kanda} ${active.sarga}:${active.verse} (never assumed as truth unless opted in)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = state.includeActiveContext,
                        onCheckedChange = onToggleActiveContext,
                        modifier = Modifier.testTag("active_context_switch")
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = onSubmitQuestion,
                modifier = Modifier
                    .weight(1f)
                    .testTag("ask_submit_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Assemble Evidence & Answer")
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val samples = listOf(
                "Who did Valmiki question in 1-1-1?" to "sample_narada",
                "Where did Hanuman see Sita?" to "sample_sita",
                "Test Abstention: Weather in Tokyo" to "sample_abstain"
            )
            samples.forEach { (prompt, tag) ->
                AssistChip(
                    onClick = { onRunSampleQuestion(prompt) },
                    label = { Text(prompt, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag(tag)
                )
            }
        }

        state.answerResponse?.let { response ->
            AnswerResponseCard(
                response = response,
                onOpenCitation = { citation -> onOpenVerseByRecordId(citation.recordId) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnswerResponseCard(
    response: AnswerResponse,
    onOpenCitation: (Citation) -> Unit
) {
    val containerColor = if (response.abstained) {
        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("answer_response_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (response.abstained) Icons.Outlined.WarningAmber else Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = if (response.abstained) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (response.abstained) {
                            "ABSTAINED · ${response.abstentionReason ?: "EVIDENCE_INSUFFICIENT"}"
                        } else {
                            "EVIDENCE RETRIEVED & VALIDATED"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (response.abstained) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            Text(
                text = response.answer,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (response.citations.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "VALIDATED SOURCE CITATIONS (${response.citations.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                response.citations.forEach { citation ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenCitation(citation) }
                            .testTag("citation_card_${citation.reference.kandaId}_${citation.reference.sargaId}_${citation.reference.verseId}")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = citation.reference.formatted(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = citation.sourceId,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = citation.evidenceText,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tap to inspect SHA-256 & duplicate provenance",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(
                    label = "api: v${response.versions.api}",
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StatusPill(
                    label = "model: ${response.versions.model}",
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StatusPill(
                    label = "index: ${response.versions.knowledgeIndex}",
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StatusPill(
                    label = "score: ${response.signals.retrievalScore}",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExactLookupSection(
    state: MainUiState,
    onLookupKandaChange: (String) -> Unit,
    onLookupSargaChange: (String) -> Unit,
    onLookupVerseChange: (String) -> Unit,
    onSubmitLookup: () -> Unit,
    onOpenVerseDetail: (VerseRecord) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
    ) {
        Text(
            text = "GET /v1/verses/${state.lookupSourceId}/{kanda}/{sarga}/{verse}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("balakanda", "ayodhyakanda", "sundarakanda").forEach { kanda ->
                FilterChip(
                    selected = state.lookupKanda.equals(kanda, ignoreCase = true),
                    onClick = { onLookupKandaChange(kanda) },
                    label = { Text(kanda) },
                    modifier = Modifier.testTag("kanda_chip_$kanda")
                )
            }
        }

        OutlinedTextField(
            value = state.lookupKanda,
            onValueChange = onLookupKandaChange,
            label = { Text("kanda_id") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("lookup_kanda_input")
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = state.lookupSarga,
                onValueChange = onLookupSargaChange,
                label = { Text("sarga_id") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("lookup_sarga_input")
            )
            OutlinedTextField(
                value = state.lookupVerse,
                onValueChange = onLookupVerseChange,
                label = { Text("verse_id") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("lookup_verse_input")
            )
        }

        Button(
            onClick = onSubmitLookup,
            modifier = Modifier.fillMaxWidth().testTag("lookup_submit_button")
        ) {
            Icon(Icons.Outlined.FindInPage, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Resolve Exact Edition Reference")
        }

        state.errorMessage?.let { err ->
            EmptyResultCard(title = "INVALID_REQUEST", body = err)
        }

        if (state.exactLookupAttempted) {
            val found = state.exactLookupResult
            if (found != null) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenVerseDetail(found) }
                        .testTag("exact_lookup_result_card")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "${found.kanda} · Sarga ${found.sarga} · Verse ${found.verse}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = found.text,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
                        )
                        Text(
                            text = "record_id: ${found.recordId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                EmptyResultCard(
                    title = "HTTP 404 · UNKNOWN_REFERENCE",
                    body = "No record found for ${state.lookupSourceId} / ${state.lookupKanda} / ${state.lookupSarga} / ${state.lookupVerse}."
                )
            }
        }
    }
}

@Composable
private fun SearchInputSection(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            label = { Text("POST /v1/search query") },
            placeholder = { Text("Search Sanskrit tokens, character names (Sita, Bharata), or 5-15-1") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("search_query_input")
        )
        Button(
            onClick = onSubmit,
            modifier = Modifier.fillMaxWidth().testTag("search_submit_button")
        ) {
            Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Run Lexical Retrieval")
        }
    }
}

@Composable
private fun SearchResultCard(
    result: SearchResult,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("search_result_${result.reference.kandaId}_${result.reference.sargaId}_${result.reference.verseId}")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = result.reference.formatted(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                StatusPill(
                    label = "${result.retrievalMethod} · ${result.score}",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Text(
                text = result.snippet,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = "${result.sourceId} · ${result.editionId}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EmptyResultCard(title: String, body: String) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
        modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier.padding(16.dp)
        ) {
            Icon(
                Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
