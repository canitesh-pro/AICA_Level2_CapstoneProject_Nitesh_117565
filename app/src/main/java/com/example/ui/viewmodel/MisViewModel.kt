package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.engine.MisCalculationEngine
import com.example.data.model.AiCommentary
import com.example.data.model.AppThemeMode
import com.example.data.model.ClosingPeriod
import com.example.data.model.CurrencyCode
import com.example.data.model.DisplayScale
import com.example.data.model.GlMapping
import com.example.data.model.MisException
import com.example.data.model.MisProject
import com.example.data.model.ScenarioInput
import com.example.data.model.ScenarioResult
import com.example.data.model.TbUpload
import com.example.data.model.TbValidationReport
import com.example.data.model.UiState
import com.example.data.model.UserRole
import com.example.data.model.WorkspaceSettings
import com.example.data.repository.AiAnalystRepository
import com.example.data.repository.MisRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String) : AiUiState
    data class Success(val text: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

class MisViewModel(
    private val repository: MisRepository,
    private val aiRepository: AiAnalystRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _selectedEntity = MutableStateFlow("All Consolidated (3 Entities)")
    val selectedEntity: StateFlow<String> = _selectedEntity.asStateFlow()

    private val _includeCompletedProjects = MutableStateFlow(false)
    val includeCompletedProjects: StateFlow<Boolean> = _includeCompletedProjects.asStateFlow()

    private val _scenarioInput = MutableStateFlow(ScenarioInput())
    val scenarioInput: StateFlow<ScenarioInput> = _scenarioInput.asStateFlow()

    private val _lastTbValidation = MutableStateFlow<TbValidationReport?>(null)
    val lastTbValidation: StateFlow<TbValidationReport?> = _lastTbValidation.asStateFlow()

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private val _lastAiPrompt = MutableStateFlow("")
    val lastAiPrompt: StateFlow<String> = _lastAiPrompt.asStateFlow()

    private val _actionBanner = MutableStateFlow<String?>(null)
    val actionBanner: StateFlow<String?> = _actionBanner.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeededIfEmpty(currentUserId)
                .onFailure { err ->
                    Log.w(TAG, "Initial seed check warning: ${err.message}")
                }
        }
    }

    val settingsState: StateFlow<WorkspaceSettings> = repository.observeSettings(currentUserId)
        .catch { error ->
            val fsError = unwrapFirestoreErrorOrThrow(error)
            Log.w(TAG, "Error observing settings", fsError)
            emit(WorkspaceSettings(userId = currentUserId))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), WorkspaceSettings(userId = currentUserId))

    val projectsState: StateFlow<UiState<List<MisProject>>> =
        repository.observeProjects(currentUserId).toUiState("projects")

    val glMappingsState: StateFlow<UiState<List<GlMapping>>> =
        repository.observeGlMappings(currentUserId).toUiState("gl_mappings")

    val tbUploadsState: StateFlow<UiState<List<TbUpload>>> =
        repository.observeTbUploads(currentUserId).toUiState("tb_uploads")

    val exceptionsState: StateFlow<UiState<List<MisException>>> =
        repository.observeExceptions(currentUserId).toUiState("exceptions")

    val closingPeriodsState: StateFlow<UiState<List<ClosingPeriod>>> =
        repository.observeClosingPeriods(currentUserId).toUiState("closing_periods")

    val aiCommentariesState: StateFlow<UiState<List<AiCommentary>>> =
        repository.observeAiCommentaries(currentUserId).toUiState("ai_commentary")

    val filteredProjects: StateFlow<List<MisProject>> = combine(
        projectsState,
        _selectedEntity,
        _includeCompletedProjects
    ) { state, entity, includeCompleted ->
        val all = (state as? UiState.Success)?.data ?: emptyList()
        all.filter { p ->
            val entityMatch = entity.startsWith("All") || p.entityName == entity
            val statusMatch = includeCompleted || p.projectStatus == "ACTIVE"
            entityMatch && statusMatch
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val consolidatedSummary: StateFlow<MisCalculationEngine.ConsolidatedSummary> = combine(
        filteredProjects,
        _includeCompletedProjects
    ) { projects, includeCompleted ->
        MisCalculationEngine.computeConsolidated(projects, includeCompleted = true.takeIf { includeCompleted } ?: false)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        MisCalculationEngine.computeConsolidated(emptyList())
    )

    val scenarioResult: StateFlow<ScenarioResult> = combine(
        _scenarioInput,
        projectsState
    ) { input, state ->
        val projects = (state as? UiState.Success)?.data ?: emptyList()
        MisCalculationEngine.simulateScenario(input, projects)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        MisCalculationEngine.simulateScenario(ScenarioInput(), emptyList())
    )

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val rootError = unwrapFirestoreErrorOrThrow(error)
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private fun unwrapFirestoreErrorOrThrow(error: Throwable): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        return firestoreError ?: error
    }

    fun clearBanner() {
        _actionBanner.value = null
    }

    fun setEntityFilter(entity: String) {
        _selectedEntity.value = entity
    }

    fun setIncludeCompleted(include: Boolean) {
        _includeCompletedProjects.value = include
    }

    fun setTheme(themeMode: AppThemeMode) {
        viewModelScope.launch {
            repository.updateSettingsFields(currentUserId, mapOf("themeId" to themeMode.name))
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Failed to save theme" }
        }
    }

    fun setCurrency(currency: CurrencyCode) {
        viewModelScope.launch {
            repository.updateSettingsFields(currentUserId, mapOf("currencyCode" to currency.name))
        }
    }

    fun setDisplayScale(scale: DisplayScale) {
        viewModelScope.launch {
            repository.updateSettingsFields(currentUserId, mapOf("displayScale" to scale.name))
        }
    }

    fun toggleConfidentialMode() {
        val next = !settingsState.value.confidentialMode
        viewModelScope.launch {
            repository.updateSettingsFields(currentUserId, mapOf("confidentialMode" to next))
        }
    }

    fun setActivePeriod(periodCode: String) {
        viewModelScope.launch {
            repository.updateSettingsFields(currentUserId, mapOf("activePeriod" to periodCode))
        }
    }

    fun setActiveRole(role: UserRole) {
        viewModelScope.launch {
            repository.updateSettingsFields(currentUserId, mapOf("activeRole" to role.name))
        }
    }

    fun resetSampleData() {
        viewModelScope.launch {
            repository.seedSampleDataset(currentUserId)
                .onSuccess { _actionBanner.value = "Sample Oman portfolio dataset loaded & reconciled." }
                .onFailure { _actionBanner.value = "Failed to load sample dataset: ${it.localizedMessage}" }
        }
    }

    fun clearSampleData() {
        viewModelScope.launch {
            repository.clearSampleData(currentUserId)
                .onSuccess { _actionBanner.value = "Sample dataset cleared. Upload Trial Balance in Data Centre." }
                .onFailure { _actionBanner.value = "Failed to clear sample data: ${it.localizedMessage}" }
        }
    }

    fun processTrialBalanceCsv(fileName: String, csvContent: String, entityCode: String) {
        val currentProjects = (projectsState.value as? UiState.Success)?.data ?: emptyList()

        if (MisCalculationEngine.isProjectScheduleCsv(csvContent)) {
            val updates = MisCalculationEngine.parseProjectScheduleCsv(csvContent, currentProjects)
            viewModelScope.launch {
                if (updates.isEmpty()) {
                    _actionBanner.value = "No matching project codes found in $fileName."
                    return@launch
                }
                repository.batchUpdateProjects(currentUserId, updates)
                    .onSuccess {
                        _actionBanner.value = "Schedule CSV applied: ${updates.size} projects updated in real time."
                    }
                    .onFailure {
                        _actionBanner.value = "Schedule update failed: ${it.localizedMessage}"
                    }
            }
            return
        }

        val currentMappings = (glMappingsState.value as? UiState.Success)?.data ?: emptyList()
        val report = MisCalculationEngine.parseAndValidateTrialBalanceCsv(fileName, csvContent, currentMappings)
        _lastTbValidation.value = report

        viewModelScope.launch {
            val unmappedPairs = report.unmappedGlCodes.map { code ->
                val desc = report.parsedLines.firstOrNull { it.glCode == code }?.description ?: "Unmapped GL $code"
                code to desc
            }
            val status = when {
                !report.balanced || report.rowCount == 0 -> "EXCEPTIONS"
                report.unmappedGlCodes.isNotEmpty() -> "EXCEPTIONS"
                else -> "VALIDATED"
            }
            val projectUpdates = if (report.rowCount > 0) {
                MisCalculationEngine.deriveProjectUpdatesFromTrialBalance(report, currentMappings, currentProjects)
            } else emptyMap()

            val notes = buildString {
                append("${report.rowCount} rows parsed. ")
                if (report.balanced) append("Dr = Cr balanced. ") else append("Out of balance by OMR ${report.differenceOmr}. ")
                if (report.unmappedGlCodes.isNotEmpty()) append("${report.unmappedGlCodes.size} unmapped GL accounts queued. ")
                else append("100% GL accounts mapped. ")
                if (projectUpdates.isNotEmpty()) append("${projectUpdates.size} projects synced live.")
            }
            val upload = TbUpload(
                userId = currentUserId,
                fileName = fileName,
                reportingPeriod = settingsState.value.activePeriod,
                entityCode = entityCode,
                rowCount = report.rowCount.toLong(),
                totalDebitOmr = report.totalDebitOmr,
                totalCreditOmr = report.totalCreditOmr,
                unmappedCount = report.unmappedGlCodes.size.toLong(),
                balanced = report.balanced,
                status = status,
                notes = notes
            )
            repository.saveTbUploadAndMappings(currentUserId, upload, unmappedPairs)
                .onSuccess {
                    if (projectUpdates.isNotEmpty()) {
                        repository.batchUpdateProjects(currentUserId, projectUpdates)
                    }
                    _actionBanner.value = "Trial Balance processed: $notes"
                }
                .onFailure { _actionBanner.value = "Upload save failed: ${it.localizedMessage}" }
        }
    }

    fun updateLiveProjectMetrics(projectId: String, updates: Map<String, Any>) {
        viewModelScope.launch {
            repository.updateProjectMetrics(currentUserId, projectId, updates)
                .onSuccess { _actionBanner.value = "Project metrics updated in real time." }
                .onFailure { _actionBanner.value = "Live update failed: ${it.localizedMessage}" }
        }
    }

    fun approveGlMapping(mapping: GlMapping, section: String, projectCode: String) {
        viewModelScope.launch {
            repository.approveGlMapping(currentUserId, mapping.id, section, projectCode, mapping.mappingVersion)
                .onSuccess { _actionBanner.value = "GL ${mapping.glCode} mapped to $section (v${mapping.mappingVersion + 1})." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Failed to update GL mapping" }
        }
    }

    fun updateExceptionStatus(exception: MisException, newStatus: String, mitigation: String) {
        viewModelScope.launch {
            repository.updateExceptionStatus(currentUserId, exception.id, newStatus, mitigation)
                .onSuccess { _actionBanner.value = "Exception '${exception.title}' updated to $newStatus." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Failed to update exception" }
        }
    }

    fun updateClosingWorkflow(period: ClosingPeriod, targetStatus: String, stepsCompleted: Long, auditNote: String) {
        viewModelScope.launch {
            repository.updateClosingPeriodWorkflow(currentUserId, period.id, targetStatus, stepsCompleted, auditNote)
                .onSuccess { _actionBanner.value = "${period.periodLabel} moved to $targetStatus." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Workflow transition blocked by control rules." }
        }
    }

    fun updateScenarioInput(transform: (ScenarioInput) -> ScenarioInput) {
        _scenarioInput.value = transform(_scenarioInput.value)
    }

    fun resetScenario() {
        _scenarioInput.value = ScenarioInput(projectId = _scenarioInput.value.projectId)
    }

    fun askAiAnalyst(question: String) {
        if (question.isBlank()) return
        _lastAiPrompt.value = question
        viewModelScope.launch {
            _aiState.value = AiUiState.Loading
            val accumulated = StringBuilder()
            try {
                val projects = (projectsState.value as? UiState.Success)?.data ?: emptyList()
                val exceptions = (exceptionsState.value as? UiState.Success)?.data ?: emptyList()
                val summary = consolidatedSummary.value
                val currency = CurrencyCode.safeValueOf(settingsState.value.currencyCode)
                val periodLabel = settingsState.value.activePeriod

                withTimeout(60_000L) {
                    aiRepository.streamAnalysis(
                        userQuestion = question,
                        periodLabel = periodLabel,
                        summary = summary,
                        projects = projects,
                        exceptions = exceptions,
                        currency = currency
                    ).collect { chunk ->
                        accumulated.append(chunk)
                        _aiState.value = AiUiState.Streaming(accumulated.toString())
                    }
                }
                if (accumulated.isNotBlank()) {
                    _aiState.value = AiUiState.Success(accumulated.toString())
                } else {
                    _aiState.value = AiUiState.Error("AI Analyst returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Analyst timed out", e)
                _aiState.value = AiUiState.Error("Analysis timed out after 60 seconds. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI Analyst failed", e)
                _aiState.value = AiUiState.Error(e.localizedMessage ?: "AI Analyst failed to generate commentary.")
            }
        }
    }

    fun saveGeneratedCommentary(title: String, body: String) {
        viewModelScope.launch {
            repository.saveAiCommentary(
                userId = currentUserId,
                periodCode = settingsState.value.activePeriod,
                title = title,
                promptText = _lastAiPrompt.value.ifBlank { title },
                commentaryBody = body
            ).onSuccess {
                _actionBanner.value = "Commentary saved to Board Audit Log as DRAFT."
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Failed to save commentary"
            }
        }
    }

    fun updateCommentaryApproval(commentary: AiCommentary, editedNotes: String, status: String) {
        viewModelScope.launch {
            repository.updateAiCommentaryApproval(currentUserId, commentary.id, editedNotes, status)
                .onSuccess { _actionBanner.value = "Board commentary status set to $status." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Cannot modify locked commentary" }
        }
    }

    private companion object {
        const val TAG = "MisViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
