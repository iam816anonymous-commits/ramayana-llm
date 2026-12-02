package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.repository.RamayanaRepository
import com.example.domain.catalog.ArchitectureCatalog
import com.example.domain.engine.KnowledgeEngine
import com.example.domain.model.AnswerResponse
import com.example.domain.model.CorpusBuildSummary
import com.example.domain.model.DatasetInspectionReport
import com.example.domain.model.ExcludedDuplicate
import com.example.domain.model.HealthResponse
import com.example.domain.model.ParameterBreakdown
import com.example.domain.model.SearchResult
import com.example.domain.model.SourceEntry
import com.example.domain.model.TinyModelConfig
import com.example.domain.model.VerseRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class WorkbenchMode {
    ASK,
    EXACT_LOOKUP,
    SEARCH
}

enum class CorpusSplitFilter {
    ALL,
    TRAIN,
    VALIDATION
}

data class MainUiState(
    val records: List<VerseRecord> = emptyList(),
    val summary: CorpusBuildSummary? = null,
    val sources: List<SourceEntry> = emptyList(),
    val excludedDuplicate: ExcludedDuplicate? = null,
    val selectedSourceIds: Set<String> = setOf("venkatreddy_ramayana_book"),
    val workbenchMode: WorkbenchMode = WorkbenchMode.ASK,
    val questionInput: String = "",
    val lookupSourceId: String = "venkatreddy_ramayana_book",
    val lookupKanda: String = "balakanda",
    val lookupSarga: String = "1",
    val lookupVerse: String = "1",
    val searchInput: String = "",
    val includeActiveContext: Boolean = false,
    val activeContextVerse: VerseRecord? = null,
    val answerResponse: AnswerResponse? = null,
    val exactLookupResult: VerseRecord? = null,
    val exactLookupAttempted: Boolean = false,
    val searchResults: List<SearchResult> = emptyList(),
    val searchAttempted: Boolean = false,
    val inspectedVerseDetail: VerseRecord? = null,
    val inspectedSourceDetail: SourceEntry? = null,
    val splitFilter: CorpusSplitFilter = CorpusSplitFilter.ALL,
    val corpusFilterQuery: String = "",
    val validationPercentTarget: Int = 20,
    val inspectionReport: DatasetInspectionReport? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val isBusy: Boolean = false,
    val modelConfig: TinyModelConfig = ArchitectureCatalog.tinyBaseline,
    val parameterBreakdown: ParameterBreakdown = KnowledgeEngine.calculateParameters(ArchitectureCatalog.tinyBaseline),
    val apiHost: String = BuildConfig.RAMAYANA_API_HOST,
    val apiPort: String = BuildConfig.RAMAYANA_API_PORT,
    val remoteHealthStatus: HealthResponse? = null,
    val remoteHealthError: String? = null,
    val isCheckingRemoteHealth: Boolean = false
)

class MainViewModel(
    private val repository: RamayanaRepository
) : ViewModel() {

    private val internalState = MutableStateFlow(MainUiState())

    val uiState: StateFlow<MainUiState> = combine(
        internalState,
        repository.recordsFlow,
        repository.summaryFlow
    ) { state, records, summary ->
        val activeVerse = state.activeContextVerse
            ?: records.firstOrNull { it.kanda == "balakanda" && it.sarga == 1 && it.verse == 1 }
            ?: records.firstOrNull()
        state.copy(
            records = records,
            summary = summary,
            activeContextVerse = activeVerse
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState()
    )

    init {
        initializeWorkspace()
    }

    private fun initializeWorkspace() {
        viewModelScope.launch {
            runCatching {
                val registry = repository.loadSourceRegistry()
                internalState.update {
                    it.copy(
                        sources = registry.sources,
                        excludedDuplicate = registry.excludedAsDuplicate
                    )
                }
                // Populate fixture corpus automatically on first launch if DB is empty
                repository.buildBundledFixtureCorpus(validationPercent = internalState.value.validationPercentTarget)
            }.onSuccess { (_, report) ->
                internalState.update { it.copy(inspectionReport = report) }
            }.onFailure { err ->
                internalState.update { it.copy(errorMessage = err.message ?: "Failed to load workspace.") }
            }
        }
    }

    fun setWorkbenchMode(mode: WorkbenchMode) {
        internalState.update { it.copy(workbenchMode = mode, errorMessage = null) }
    }

    fun updateQuestionInput(value: String) {
        internalState.update { it.copy(questionInput = value) }
    }

    fun updateLookupKanda(value: String) {
        internalState.update { it.copy(lookupKanda = value) }
    }

    fun updateLookupSarga(value: String) {
        internalState.update { it.copy(lookupSarga = value) }
    }

    fun updateLookupVerse(value: String) {
        internalState.update { it.copy(lookupVerse = value) }
    }

    fun updateLookupSource(sourceId: String) {
        internalState.update { it.copy(lookupSourceId = sourceId) }
    }

    fun updateSearchInput(value: String) {
        internalState.update { it.copy(searchInput = value) }
    }

    fun toggleSourceSelection(sourceId: String) {
        internalState.update { current ->
            val updated = if (sourceId in current.selectedSourceIds) {
                current.selectedSourceIds - sourceId
            } else {
                current.selectedSourceIds + sourceId
            }
            current.copy(selectedSourceIds = updated)
        }
    }

    fun toggleIncludeActiveContext(enabled: Boolean) {
        internalState.update { it.copy(includeActiveContext = enabled) }
    }

    fun setActiveContextVerse(verse: VerseRecord) {
        internalState.update {
            it.copy(
                activeContextVerse = verse,
                statusMessage = "Active reader context set to ${verse.kanda} ${verse.sarga}:${verse.verse}"
            )
        }
    }

    fun runSampleQuestion(sample: String) {
        internalState.update {
            it.copy(workbenchMode = WorkbenchMode.ASK, questionInput = sample)
        }
        submitQuestion()
    }

    fun submitQuestion() {
        val current = uiState.value
        val response = KnowledgeEngine.answerQuestion(
            question = current.questionInput,
            records = current.records,
            registrySources = current.sources,
            selectedSourceIds = current.selectedSourceIds,
            activeReference = current.activeContextVerse,
            includeActiveReference = current.includeActiveContext,
            indexVersion = current.summary?.indexVersion ?: "fixture-v1"
        )
        internalState.update { it.copy(answerResponse = response, errorMessage = null) }
    }

    fun submitExactLookup() {
        val current = uiState.value
        val sargaInt = current.lookupSarga.trim().toIntOrNull()
        val verseInt = current.lookupVerse.trim().toIntOrNull()
        if (sargaInt == null || verseInt == null) {
            internalState.update {
                it.copy(errorMessage = "Sarga and verse must be integer numbers.")
            }
            return
        }
        val match = KnowledgeEngine.exactLookup(
            records = current.records,
            sourceId = current.lookupSourceId,
            kandaId = current.lookupKanda,
            sargaId = sargaInt,
            verseId = verseInt
        )
        internalState.update {
            it.copy(
                exactLookupResult = match,
                exactLookupAttempted = true,
                errorMessage = null
            )
        }
    }

    fun submitSearch() {
        val current = uiState.value
        val nonBlockedIds = current.sources
            .filter { it.id in current.selectedSourceIds && !it.isBlocked }
            .map { it.id }
            .toSet()
        val results = if (current.selectedSourceIds.isNotEmpty() && nonBlockedIds.isEmpty()) {
            emptyList()
        } else {
            KnowledgeEngine.search(
                query = current.searchInput,
                records = current.records,
                allowedSourceIds = nonBlockedIds,
                limit = 10
            )
        }
        internalState.update {
            it.copy(
                searchResults = results,
                searchAttempted = true,
                errorMessage = if (current.selectedSourceIds.isNotEmpty() && nonBlockedIds.isEmpty()) {
                    "Selected source scope is blocked pending license clearance."
                } else {
                    null
                }
            )
        }
    }

    fun openVerseByRecordId(recordId: String) {
        val match = uiState.value.records.firstOrNull { it.recordId == recordId }
        internalState.update { it.copy(inspectedVerseDetail = match) }
    }

    fun openVerseDetail(record: VerseRecord?) {
        internalState.update { it.copy(inspectedVerseDetail = record) }
    }

    fun openSourceDetail(source: SourceEntry?) {
        internalState.update { it.copy(inspectedSourceDetail = source) }
    }

    fun setSplitFilter(filter: CorpusSplitFilter) {
        internalState.update { it.copy(splitFilter = filter) }
    }

    fun updateCorpusFilterQuery(query: String) {
        internalState.update { it.copy(corpusFilterQuery = query) }
    }

    fun updateValidationPercent(percent: Int) {
        internalState.update { it.copy(validationPercentTarget = percent.coerceIn(0, 50)) }
    }

    fun rebuildFixtureCorpus() {
        viewModelScope.launch {
            internalState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            runCatching {
                repository.buildBundledFixtureCorpus(internalState.value.validationPercentTarget)
            }.onSuccess { (summary, report) ->
                internalState.update {
                    it.copy(
                        isBusy = false,
                        inspectionReport = report,
                        statusMessage = "Built ${summary.recordsTotal} canonical records (${summary.duplicatesRemoved} duplicate(s) logged)."
                    )
                }
            }.onFailure { err ->
                internalState.update {
                    it.copy(isBusy = false, errorMessage = err.message ?: "Failed to build fixture corpus.")
                }
            }
        }
    }

    fun importLocalJson(uri: Uri, displayName: String) {
        viewModelScope.launch {
            internalState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            runCatching {
                repository.importAndBuildFromUri(
                    uri = uri,
                    fileName = displayName,
                    validationPercent = internalState.value.validationPercentTarget
                )
            }.onSuccess { (summary, report) ->
                internalState.update {
                    it.copy(
                        isBusy = false,
                        inspectionReport = report,
                        statusMessage = "Imported $displayName: ${summary.recordsTotal} canonical records (${summary.duplicatesRemoved} duplicates)."
                    )
                }
            }.onFailure { err ->
                internalState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = "Import failed: ${err.message ?: "Unrecognized schema"}"
                    )
                }
            }
        }
    }

    fun clearLocalCorpus() {
        viewModelScope.launch {
            repository.clearCorpus()
            internalState.update {
                it.copy(
                    inspectionReport = null,
                    answerResponse = null,
                    exactLookupResult = null,
                    searchResults = emptyList(),
                    statusMessage = "Cleared local corpus records."
                )
            }
        }
    }

    fun updateModelConfig(
        dModel: Int = internalState.value.modelConfig.dModel,
        nLayers: Int = internalState.value.modelConfig.nLayers,
        nHeads: Int = internalState.value.modelConfig.nHeads,
        vocabSize: Int = internalState.value.modelConfig.vocabSize,
        tieEmbeddings: Boolean = internalState.value.modelConfig.tieEmbeddings
    ) {
        val updated = internalState.value.modelConfig.copy(
            dModel = dModel,
            nLayers = nLayers,
            nHeads = nHeads,
            dFf = dModel * 4,
            vocabSize = vocabSize,
            tieEmbeddings = tieEmbeddings
        )
        internalState.update {
            it.copy(
                modelConfig = updated,
                parameterBreakdown = KnowledgeEngine.calculateParameters(updated)
            )
        }
    }

    fun resetModelConfigToBaseline() {
        val baseline = ArchitectureCatalog.tinyBaseline
        internalState.update {
            it.copy(
                modelConfig = baseline,
                parameterBreakdown = KnowledgeEngine.calculateParameters(baseline)
            )
        }
    }

    fun updateApiHost(host: String) {
        internalState.update { it.copy(apiHost = host) }
    }

    fun updateApiPort(port: String) {
        internalState.update { it.copy(apiPort = port) }
    }

    fun probeRemoteHealth() {
        val host = internalState.value.apiHost
        val port = internalState.value.apiPort
        viewModelScope.launch {
            internalState.update {
                it.copy(
                    isCheckingRemoteHealth = true,
                    remoteHealthError = null,
                    remoteHealthStatus = null
                )
            }
            KnowledgeEngine.checkRemoteHealth(host, port)
                .onSuccess { health ->
                    internalState.update {
                        it.copy(isCheckingRemoteHealth = false, remoteHealthStatus = health)
                    }
                }
                .onFailure { err ->
                    internalState.update {
                        it.copy(
                            isCheckingRemoteHealth = false,
                            remoteHealthError = err.message ?: "Unable to reach /v1/health"
                        )
                    }
                }
        }
    }

    fun dismissBanner() {
        internalState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    class Factory(private val repository: RamayanaRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository) as T
        }
    }
}
