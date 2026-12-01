package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AlgoFlowEntity
import com.example.data.local.AlgoFlowRunEntity
import com.example.data.local.CoreLensRepository
import com.example.domain.AlgoFlowPresets
import com.example.domain.AlgoFlowsEngine
import com.example.domain.AlgoStepType
import com.example.domain.MathExpressionEvaluator
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class AlgoFlowsTab(val label: String) {
    WORKFLOWS("AppEngine Flows"),
    RUN_LOGS("Run Proofs")
}

data class AlgoFlowDraft(
    val id: Long = 0L,
    val name: String = "",
    val description: String = "",
    val category: String = "ORACLE",
    val selectedSteps: Set<AlgoStepType> = setOf(
        AlgoStepType.MARKET_ORACLE_SYNC,
        AlgoStepType.MEMPOOL_FEE_PROBE,
        AlgoStepType.MATH_EVALUATE,
        AlgoStepType.CRYPTO_ATTEST_SHA256,
        AlgoStepType.INBOX_LOG
    ),
    val mathFormula: String = "(fastest_fee_satvb * 140) * btc_usd / 100000000",
    val triggerMode: String = "MANUAL",
    val isEnabled: Boolean = true,
    val webhookTargetUrl: String = "",
    val dispatchToInbox: Boolean = true
)

data class AlgoFlowsUiState(
    val activeTab: AlgoFlowsTab = AlgoFlowsTab.WORKFLOWS,
    val flows: List<AlgoFlowEntity> = emptyList(),
    val runLogs: List<AlgoFlowRunEntity> = emptyList(),
    val runningFlowIds: Set<Long> = emptySet(),
    val autoSchedulerEnabled: Boolean = true,
    val schedulerTickCount: Int = 0,
    val editorDraft: AlgoFlowDraft? = null,
    val editorFormulaPreview: String? = null,
    val editorError: String? = null,
    val lastBannerMessage: String? = null
)

class AlgoFlowsViewModel(
    private val repository: CoreLensRepository,
    private val engine: AlgoFlowsEngine = AlgoFlowsEngine(repository)
) : ViewModel() {

    private val _uiState = MutableStateFlow(AlgoFlowsUiState())
    val uiState: StateFlow<AlgoFlowsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.seedAlgoFlowsIfEmpty(AlgoFlowPresets.defaultFlows())
        }
        viewModelScope.launch {
            repository.algoFlows.collect { list ->
                _uiState.update { it.copy(flows = list) }
            }
        }
        viewModelScope.launch {
            repository.algoFlowRuns.collect { logs ->
                _uiState.update { it.copy(runLogs = logs) }
            }
        }
        viewModelScope.launch {
            repository.preferences.settingsFlow.collect { prefs ->
                _uiState.update { it.copy(autoSchedulerEnabled = prefs.algoEngineAutoEnabled) }
            }
        }
        // Lightweight AppEngine interval ticker (runs enabled AUTO_60S / AUTO_300S flows)
        viewModelScope.launch {
            while (isActive) {
                delay(60_000L)
                val state = _uiState.value
                if (state.autoSchedulerEnabled) {
                    val nextTick = state.schedulerTickCount + 1
                    _uiState.update { it.copy(schedulerTickCount = nextTick) }
                    val dueFlows = state.flows.filter { flow ->
                        flow.isEnabled && (
                            flow.triggerMode == "AUTO_60S" ||
                                (flow.triggerMode == "AUTO_300S" && nextTick % 5 == 0)
                            )
                    }
                    dueFlows.forEach { flow ->
                        runSingleFlowInternal(flow)
                    }
                }
            }
        }
    }

    fun selectTab(tab: AlgoFlowsTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun toggleAutoScheduler(enabled: Boolean) {
        _uiState.update { it.copy(autoSchedulerEnabled = enabled) }
        viewModelScope.launch {
            repository.preferences.setAlgoEngineAutoEnabled(enabled)
        }
    }

    fun runFlow(flow: AlgoFlowEntity) {
        viewModelScope.launch {
            runSingleFlowInternal(flow)
        }
    }

    fun runAllEnabledFlows() {
        viewModelScope.launch {
            val enabled = _uiState.value.flows.filter { it.isEnabled }
            enabled.forEach { flow -> runSingleFlowInternal(flow) }
            _uiState.update {
                it.copy(lastBannerMessage = "AppEngine completed ${enabled.size} active flow(s)")
            }
        }
    }

    private suspend fun runSingleFlowInternal(flow: AlgoFlowEntity) {
        _uiState.update { it.copy(runningFlowIds = it.runningFlowIds + flow.id) }
        val run = engine.executeFlow(flow)
        _uiState.update {
            it.copy(
                runningFlowIds = it.runningFlowIds - flow.id,
                lastBannerMessage = "${flow.name}: ${run.status} (${run.durationMs}ms)"
            )
        }
    }

    fun toggleFlowEnabled(flow: AlgoFlowEntity) {
        viewModelScope.launch {
            repository.saveAlgoFlow(flow.copy(isEnabled = !flow.isEnabled))
        }
    }

    fun openNewFlowEditor() {
        val draft = AlgoFlowDraft()
        _uiState.update {
            it.copy(
                editorDraft = draft,
                editorFormulaPreview = validateFormulaPreview(draft.mathFormula),
                editorError = null
            )
        }
    }

    fun openEditFlowEditor(flow: AlgoFlowEntity) {
        val steps = flow.stepsCsv.split(",")
            .mapNotNull { token -> AlgoStepType.entries.find { it.name == token.trim() } }
            .toSet()
        val draft = AlgoFlowDraft(
            id = flow.id,
            name = flow.name,
            description = flow.description,
            category = flow.category,
            selectedSteps = steps.ifEmpty { setOf(AlgoStepType.MATH_EVALUATE, AlgoStepType.CRYPTO_ATTEST_SHA256) },
            mathFormula = flow.mathFormula,
            triggerMode = flow.triggerMode,
            isEnabled = flow.isEnabled,
            webhookTargetUrl = flow.webhookTargetUrl,
            dispatchToInbox = flow.dispatchToInbox
        )
        _uiState.update {
            it.copy(
                editorDraft = draft,
                editorFormulaPreview = validateFormulaPreview(draft.mathFormula),
                editorError = null
            )
        }
    }

    fun updateDraft(transform: (AlgoFlowDraft) -> AlgoFlowDraft) {
        _uiState.update { state ->
            val updated = state.editorDraft?.let(transform) ?: return@update state
            state.copy(
                editorDraft = updated,
                editorFormulaPreview = validateFormulaPreview(updated.mathFormula),
                editorError = null
            )
        }
    }

    fun dismissEditor() {
        _uiState.update { it.copy(editorDraft = null, editorError = null, editorFormulaPreview = null) }
    }

    fun saveDraft() {
        val draft = _uiState.value.editorDraft ?: return
        if (draft.name.isBlank()) {
            _uiState.update { it.copy(editorError = "Flow name is required") }
            return
        }
        if (draft.selectedSteps.isEmpty()) {
            _uiState.update { it.copy(editorError = "Select at least one AppEngine pipeline step") }
            return
        }
        val orderedSteps = AlgoStepType.entries.filter { it in draft.selectedSteps }
        val previewError = if (AlgoStepType.MATH_EVALUATE in draft.selectedSteps) {
            runCatching { MathExpressionEvaluator.evaluate(draft.mathFormula, sampleVars()) }.exceptionOrNull()?.message
        } else {
            null
        }
        if (previewError != null) {
            _uiState.update { it.copy(editorError = "Formula error: $previewError") }
            return
        }
        val existing = _uiState.value.flows.find { it.id == draft.id }
        val entity = AlgoFlowEntity(
            id = draft.id,
            name = draft.name.trim(),
            description = draft.description.trim().ifBlank { "Custom AlgoFlows AppEngine workflow" },
            category = draft.category,
            stepsCsv = orderedSteps.joinToString(",") { it.name },
            mathFormula = draft.mathFormula.trim(),
            triggerMode = draft.triggerMode,
            isEnabled = draft.isEnabled,
            webhookTargetUrl = draft.webhookTargetUrl.trim(),
            dispatchToInbox = draft.dispatchToInbox,
            lastRunStatus = existing?.lastRunStatus ?: "Idle",
            lastOutputSummary = existing?.lastOutputSummary ?: "",
            lastSha256Proof = existing?.lastSha256Proof ?: "",
            executionCount = existing?.executionCount ?: 0,
            lastRunAt = existing?.lastRunAt,
            createdAt = existing?.createdAt ?: System.currentTimeMillis()
        )
        viewModelScope.launch {
            repository.saveAlgoFlow(entity)
            _uiState.update { it.copy(editorDraft = null, editorError = null) }
        }
    }

    fun deleteFlow(id: Long) {
        viewModelScope.launch {
            repository.deleteAlgoFlow(id)
        }
    }

    fun clearRunLogs() {
        viewModelScope.launch {
            repository.clearAlgoFlowRuns()
        }
    }

    private fun sampleVars(): Map<String, Double> = mapOf(
        "btc_usd" to 95000.0,
        "eth_usd" to 3200.0,
        "sol_usd" to 190.0,
        "market_assets_count" to 10.0,
        "fastest_fee_satvb" to 15.0,
        "half_hour_fee_satvb" to 10.0,
        "hour_fee_satvb" to 6.0,
        "tip_height" to 880000.0,
        "watchlist_count" to 2.0,
        "valid_address_count" to 2.0,
        "invalid_address_count" to 0.0,
        "watchlist_btc_total" to 0.5,
        "relay_total_count" to 2.0,
        "relay_ok_count" to 2.0,
        "relay_avg_latency_ms" to 120.0
    )

    private fun validateFormulaPreview(formula: String): String {
        return runCatching {
            val v = MathExpressionEvaluator.evaluate(formula, sampleVars())
            "Dry-run preview (with BTC=$95k, fee=15 sat/vB): ${String.format(java.util.Locale.US, "%.6f", v)}"
        }.getOrElse { err ->
            "Formula check: ${err.message}"
        }
    }

    class Factory(private val repository: CoreLensRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AlgoFlowsViewModel(repository = repository) as T
        }
    }
}
