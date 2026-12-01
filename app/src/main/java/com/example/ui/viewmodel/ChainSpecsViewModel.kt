package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.example.core.BitcoinChain
import com.example.core.ChainSpecsRepository
import com.example.core.CompactTargetResult
import com.example.core.FinancialUnitConverter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ChainSpecsUiState(
    val selectedChain: BitcoinChain = BitcoinChain.MAINNET,
    val btcInput: String = "1.0",
    val satsOutput: String = "100000000",
    val weightInput: String = "400",
    val vbytesOutput: String = "100",
    val nBitsInput: String = "1d00ffff",
    val targetResult: CompactTargetResult = ChainSpecsRepository.decodeCompactNBits("1d00ffff")
)

class ChainSpecsViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ChainSpecsUiState())
    val uiState: StateFlow<ChainSpecsUiState> = _uiState.asStateFlow()

    fun selectChain(chain: BitcoinChain) {
        _uiState.update { it.copy(selectedChain = chain) }
    }

    fun updateBtcInput(btc: String) {
        val sats = runCatching {
            val bd = FinancialUnitConverter.parseAmount(btc)
                ?: throw IllegalArgumentException("Invalid BTC value")
            FinancialUnitConverter.btcToSatoshis(bd).toPlainString()
        }.getOrElse { "Invalid BTC value" }
        _uiState.update { it.copy(btcInput = btc, satsOutput = sats) }
    }

    fun updateSatsInput(sats: String) {
        val btc = runCatching {
            val bd = FinancialUnitConverter.parseAmount(sats)
                ?: throw IllegalArgumentException("Invalid sats value")
            FinancialUnitConverter.satoshisToBtc(bd.toLong()).toPlainString()
        }.getOrElse { "Invalid sats value" }
        _uiState.update { it.copy(satsOutput = sats, btcInput = btc) }
    }

    fun updateWeightInput(weight: String) {
        val vbytes = weight.trim().toLongOrNull()?.let { wu ->
            ((wu + 3L) / 4L).toString()
        } ?: "Invalid WU"
        _uiState.update { it.copy(weightInput = weight, vbytesOutput = vbytes) }
    }

    fun updateNBitsInput(nBits: String) {
        _uiState.update {
            it.copy(
                nBitsInput = nBits,
                targetResult = ChainSpecsRepository.decodeCompactNBits(nBits)
            )
        }
    }
}
