package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.BitcoinChain
import com.example.core.RawTxParser
import com.example.data.local.CoreLensRepository
import com.example.data.local.InspectionHistoryEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface TxParseState {
    data object Empty : TxParseState
    data class Parsed(val tx: RawTxParser.ParsedTransaction) : TxParseState
    data class Error(val message: String) : TxParseState
}

data class TxInspectorUiState(
    val rawHexInput: String = "",
    val selectedChain: BitcoinChain = BitcoinChain.MAINNET,
    val parseState: TxParseState = TxParseState.Empty,
    val history: List<InspectionHistoryEntity> = emptyList()
)

class TxInspectorViewModel(
    private val repository: CoreLensRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(TxInspectorUiState())
    val uiState: StateFlow<TxInspectorUiState> = _uiState.asStateFlow()

    init {
        if (repository != null) {
            viewModelScope.launch {
                repository.inspectionHistory.collect { list ->
                    _uiState.update {
                        it.copy(history = list.filter { item -> item.toolType == "TX_HEX" })
                    }
                }
            }
        }
    }

    fun updateHexInput(hex: String, recordIfValid: Boolean = true) {
        val stateAfterParse = parse(hex, _uiState.value.selectedChain)
        _uiState.update { state ->
            state.copy(
                rawHexInput = hex,
                parseState = stateAfterParse
            )
        }
        if (recordIfValid && stateAfterParse is TxParseState.Parsed) {
            saveTxHistory(hex, stateAfterParse.tx)
        }
    }

    fun selectChain(chain: BitcoinChain) {
        _uiState.update { state ->
            state.copy(
                selectedChain = chain,
                parseState = parse(state.rawHexInput, chain)
            )
        }
    }

    fun loadBip141TestVector() {
        updateHexInput(RawTxParser.BIP141_SAMPLE_HEX, recordIfValid = true)
    }

    fun restoreFromHistory(item: InspectionHistoryEntity) {
        updateHexInput(item.inputValue, recordIfValid = false)
    }

    fun clearHistory() {
        val repo = repository ?: return
        viewModelScope.launch { repo.clearInspectionHistory() }
    }

    fun clearInput() {
        updateHexInput("", recordIfValid = false)
    }

    private fun saveTxHistory(hex: String, tx: RawTxParser.ParsedTransaction) {
        val repo = repository ?: return
        viewModelScope.launch {
            val autoSave = repo.preferences.settingsFlow.first().autoSaveHistory
            if (autoSave) {
                val summary = "txid ${tx.txid.take(12)}… · ${tx.virtualBytes} vB · ${tx.outputs.size} out"
                repo.recordInspection("TX_HEX", hex.trim(), summary)
            }
        }
    }

    private fun parse(hex: String, chain: BitcoinChain): TxParseState {
        if (hex.isBlank()) return TxParseState.Empty
        return RawTxParser.parseHex(hex, chain.bech32Hrp).fold(
            onSuccess = { TxParseState.Parsed(it) },
            onFailure = { TxParseState.Error(it.message ?: "Unable to parse raw transaction hex") }
        )
    }

    class Factory(private val repository: CoreLensRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TxInspectorViewModel(repository = repository) as T
        }
    }
}
