package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.Base58Codec
import com.example.core.Bech32Codec
import com.example.core.BitcoinCrypto
import com.example.data.local.CoreLensRepository
import com.example.data.local.InspectionHistoryEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CodecTab(val label: String) {
    BECH32("Bech32 / Bech32m"),
    BASE58("Base58Check"),
    HASH("Hash Digest")
}

data class HashDigestOutputs(
    val inputByteLength: Int = 0,
    val sha256: String = "",
    val doubleSha256: String = "",
    val hash160: String = "",
    val sha3_256: String = "",
    val sha512: String = "",
    val error: String? = null
)

data class CodecUiState(
    val activeTab: CodecTab = CodecTab.BECH32,
    // Bech32 / Bech32m inspector + encoder
    val bech32Input: String = "bc1qw508d6qejxtdg4y5r3zarvary0c5xw7kv8f3t4",
    val bech32Inspection: Bech32Codec.SegwitInspection = Bech32Codec.inspectSegwitAddress("bc1qw508d6qejxtdg4y5r3zarvary0c5xw7kv8f3t4"),
    val encodeHrp: String = "bc",
    val encodeWitnessVer: Int = 0,
    val encodeProgramHex: String = "751e76e8199196d454941c45d1b3a323f1433bd6",
    val encodedBech32Output: String? = Bech32Codec.encodeSegwitAddress(
        "bc",
        0,
        BitcoinCrypto.hexToBytesOrNull("751e76e8199196d454941c45d1b3a323f1433bd6")!!
    ),
    val encodeError: String? = null,
    // Base58 / Base58Check
    val base58Input: String = "1BgGZ9tcN4rm9KBzDn7KprQz87SZ26SAMH",
    val base58Inspection: Base58Codec.Base58CheckInspection = Base58Codec.inspectCheck("1BgGZ9tcN4rm9KBzDn7KprQz87SZ26SAMH"),
    val base58RawHexInput: String = "00751e76e8199196d454941c45d1b3a323f1433bd6",
    val base58EncodedOutput: String = "",
    val base58EncodeError: String? = null,
    // Hash Digest tool
    val hashInputText: String = "Bitcoin Core",
    val hashInputIsHex: Boolean = false,
    val reverseByteOrder: Boolean = false,
    val hashOutputs: HashDigestOutputs = HashDigestOutputs(),
    // Persisted Room inspection history
    val history: List<InspectionHistoryEntity> = emptyList(),
    val autoSaveHistory: Boolean = true
)

class CodecViewModel(
    private val repository: CoreLensRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        CodecUiState().let { initial ->
            initial.copy(
                base58EncodedOutput = encodeBase58FromHex(initial.base58RawHexInput).first,
                hashOutputs = computeHashes(initial.hashInputText, initial.hashInputIsHex, initial.reverseByteOrder)
            )
        }
    )
    val uiState: StateFlow<CodecUiState> = _uiState.asStateFlow()

    init {
        if (repository != null) {
            viewModelScope.launch {
                repository.inspectionHistory.collect { list ->
                    _uiState.update {
                        it.copy(history = list.filter { item -> item.toolType == "BECH32" || item.toolType == "BASE58" })
                    }
                }
            }
            viewModelScope.launch {
                repository.preferences.settingsFlow.collect { prefs ->
                    _uiState.update { it.copy(autoSaveHistory = prefs.autoSaveHistory) }
                }
            }
        }
    }

    fun selectTab(tab: CodecTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun inspectAddressFromExternal(address: String) {
        val trimmed = address.trim()
        if (trimmed.lowercase().startsWith("bc1") || trimmed.lowercase().startsWith("tb1") || trimmed.lowercase().startsWith("bcrt1")) {
            selectTab(CodecTab.BECH32)
            updateBech32Input(trimmed, recordIfValid = true)
        } else {
            selectTab(CodecTab.BASE58)
            updateBase58Input(trimmed, recordIfValid = true)
        }
    }

    fun updateBech32Input(input: String, recordIfValid: Boolean = false) {
        val inspection = Bech32Codec.inspectSegwitAddress(input)
        _uiState.update { it.copy(bech32Input = input, bech32Inspection = inspection) }
        if (recordIfValid && inspection.valid) {
            recordCurrentInspection("BECH32", input.trim(), "${inspection.encoding.label} · ${inspection.scriptTypeLabel}")
        }
    }

    fun saveCurrentBech32Inspection() {
        val st = _uiState.value
        val summary = if (st.bech32Inspection.valid) {
            "${st.bech32Inspection.encoding.label} · ${st.bech32Inspection.scriptTypeLabel}"
        } else {
            st.bech32Inspection.errorMessage ?: "Invalid Bech32"
        }
        recordCurrentInspection("BECH32", st.bech32Input, summary, force = true)
    }

    fun updateEncodeParams(hrp: String, witnessVersion: Int, programHex: String) {
        val cleanHrp = hrp.trim().lowercase()
        val bytes = BitcoinCrypto.hexToBytesOrNull(programHex)
        val (encoded, err) = when {
            cleanHrp.isEmpty() -> null to "HRP cannot be empty (e.g. bc, tb, bcrt)"
            bytes == null -> null to "Witness program must be valid even-length hex"
            witnessVersion !in 0..16 -> null to "Witness version must be 0..16"
            bytes.size !in 2..40 -> null to "Witness program must be 2..40 bytes (got ${bytes.size})"
            witnessVersion == 0 && bytes.size != 20 && bytes.size != 32 ->
                null to "SegWit v0 requires 20 bytes (P2WPKH) or 32 bytes (P2WSH)"
            else -> Bech32Codec.encodeSegwitAddress(cleanHrp, witnessVersion, bytes) to null
        }
        _uiState.update {
            it.copy(
                encodeHrp = hrp,
                encodeWitnessVer = witnessVersion,
                encodeProgramHex = programHex,
                encodedBech32Output = encoded,
                encodeError = err
            )
        }
    }

    fun updateBase58Input(input: String, recordIfValid: Boolean = false) {
        val inspection = Base58Codec.inspectCheck(input)
        _uiState.update { it.copy(base58Input = input, base58Inspection = inspection) }
        if (recordIfValid && inspection.valid) {
            recordCurrentInspection("BASE58", input.trim(), inspection.prefixDescription)
        }
    }

    fun saveCurrentBase58Inspection() {
        val st = _uiState.value
        val summary = if (st.base58Inspection.valid) {
            st.base58Inspection.prefixDescription
        } else {
            st.base58Inspection.error ?: "Invalid Base58Check"
        }
        recordCurrentInspection("BASE58", st.base58Input, summary, force = true)
    }

    fun restoreFromHistory(item: InspectionHistoryEntity) {
        when (item.toolType) {
            "BECH32" -> {
                selectTab(CodecTab.BECH32)
                updateBech32Input(item.inputValue)
            }
            "BASE58" -> {
                selectTab(CodecTab.BASE58)
                updateBase58Input(item.inputValue)
            }
        }
    }

    fun clearHistory() {
        val repo = repository ?: return
        viewModelScope.launch {
            repo.clearInspectionHistory()
        }
    }

    fun updateBase58RawHex(hex: String) {
        val (encoded, err) = encodeBase58FromHex(hex)
        _uiState.update {
            it.copy(
                base58RawHexInput = hex,
                base58EncodedOutput = encoded,
                base58EncodeError = err
            )
        }
    }

    fun updateHashInput(text: String, isHex: Boolean, reverseBytes: Boolean) {
        val outputs = computeHashes(text, isHex, reverseBytes)
        _uiState.update {
            it.copy(
                hashInputText = text,
                hashInputIsHex = isHex,
                reverseByteOrder = reverseBytes,
                hashOutputs = outputs
            )
        }
    }

    private fun recordCurrentInspection(
        toolType: String,
        inputValue: String,
        summaryLabel: String,
        force: Boolean = false
    ) {
        val repo = repository ?: return
        if (inputValue.isBlank()) return
        viewModelScope.launch {
            val autoSave = repo.preferences.settingsFlow.first().autoSaveHistory
            if (force || autoSave) {
                repo.recordInspection(toolType, inputValue, summaryLabel)
            }
        }
    }

    private fun encodeBase58FromHex(hex: String): Pair<String, String?> {
        val bytes = BitcoinCrypto.hexToBytesOrNull(hex)
            ?: return "" to "Payload must be valid hexadecimal"
        if (bytes.isEmpty()) return "" to "Enter at least 1 payload byte"
        return Base58Codec.encodeCheck(bytes) to null
    }

    private fun computeHashes(text: String, isHex: Boolean, reverseBytes: Boolean): HashDigestOutputs {
        val bytes = if (isHex) {
            BitcoinCrypto.hexToBytesOrNull(text)
                ?: return HashDigestOutputs(error = "Invalid hexadecimal input")
        } else {
            text.toByteArray(Charsets.UTF_8)
        }

        fun fmt(digest: ByteArray): String =
            if (reverseBytes) BitcoinCrypto.bytesToReversedHex(digest) else BitcoinCrypto.bytesToHex(digest)

        return HashDigestOutputs(
            inputByteLength = bytes.size,
            sha256 = fmt(BitcoinCrypto.sha256(bytes)),
            doubleSha256 = fmt(BitcoinCrypto.doubleSha256(bytes)),
            hash160 = fmt(BitcoinCrypto.hash160(bytes)),
            sha3_256 = fmt(BitcoinCrypto.sha3_256(bytes)),
            sha512 = fmt(BitcoinCrypto.sha512(bytes)),
            error = null
        )
    }

    class Factory(private val repository: CoreLensRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CodecViewModel(repository = repository) as T
        }
    }
}
