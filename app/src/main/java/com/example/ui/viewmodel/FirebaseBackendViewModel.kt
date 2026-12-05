package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.CoreLensRepository
import com.example.data.remote.CloudAiInsight
import com.example.data.remote.CloudAlgoFlow
import com.example.data.remote.CloudCustomConnector
import com.example.data.remote.CloudDispatchLog
import com.example.data.remote.CloudRelayEndpoint
import com.example.data.remote.CloudUserProfile
import com.example.data.remote.CloudWatchAddress
import com.example.data.remote.CoreLensAiService
import com.example.data.remote.CoreLensFirestoreRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "FirebaseBackendVM"
private const val STOP_TIMEOUT_MILLIS = 5000L

sealed interface CloudUiState<out T> {
    data object Loading : CloudUiState<Nothing>
    data class Success<T>(val data: T) : CloudUiState<T>
    data class Error(val message: String) : CloudUiState<Nothing>
}

sealed interface AiInsightUiState {
    data object Idle : AiInsightUiState
    data object Loading : AiInsightUiState
    data class Streaming(val text: String) : AiInsightUiState
    data class Success(val text: String) : AiInsightUiState
    data class Error(val message: String) : AiInsightUiState
}

data class CloudActionStatus(
    val isSyncing: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val showCloudAiDialog: Boolean = false
)

class FirebaseBackendViewModel(
    private val firestoreRepository: CoreLensFirestoreRepository,
    private val localRepository: CoreLensRepository,
    private val currentUserId: String,
    private val aiService: CoreLensAiService = CoreLensAiService()
) : ViewModel() {

    private fun <T> Flow<T>.toCloudUiState(label: String): StateFlow<CloudUiState<T>> =
        map<T, CloudUiState<T>> { CloudUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(CloudUiState.Error(rootError.message ?: "Failed to observe $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = CloudUiState.Loading
            )

    val profileState: StateFlow<CloudUiState<CloudUserProfile?>> =
        firestoreRepository.observeProfile(currentUserId).toCloudUiState("profile")

    val relaysState: StateFlow<CloudUiState<List<CloudRelayEndpoint>>> =
        firestoreRepository.observeRelays(currentUserId).toCloudUiState("relays")

    val watchAddressesState: StateFlow<CloudUiState<List<CloudWatchAddress>>> =
        firestoreRepository.observeWatchAddresses(currentUserId).toCloudUiState("watchAddresses")

    val algoFlowsState: StateFlow<CloudUiState<List<CloudAlgoFlow>>> =
        firestoreRepository.observeAlgoFlows(currentUserId).toCloudUiState("algoFlows")

    val dispatchLogsState: StateFlow<CloudUiState<List<CloudDispatchLog>>> =
        firestoreRepository.observeDispatchLogs(currentUserId).toCloudUiState("dispatchLogs")

    val aiInsightsState: StateFlow<CloudUiState<List<CloudAiInsight>>> =
        firestoreRepository.observeAiInsights(currentUserId).toCloudUiState("aiInsights")

    val customConnectorsState: StateFlow<CloudUiState<List<CloudCustomConnector>>> =
        firestoreRepository.observeCustomConnectors(currentUserId).toCloudUiState("customConnectors")

    private val _aiState = MutableStateFlow<AiInsightUiState>(AiInsightUiState.Idle)
    val aiState: StateFlow<AiInsightUiState> = _aiState.asStateFlow()

    private val _actionStatus = MutableStateFlow(CloudActionStatus())
    val actionStatus: StateFlow<CloudActionStatus> = _actionStatus.asStateFlow()

    init {
        ensureProfileInitialized()
    }

    fun setCloudAiDialogVisible(visible: Boolean) {
        _actionStatus.update { it.copy(showCloudAiDialog = visible) }
    }

    private fun ensureProfileInitialized() {
        val user = Firebase.auth.currentUser ?: return
        if (user.uid != currentUserId) return
        viewModelScope.launch {
            val prefs = localRepository.preferences.settingsFlow.first()
            firestoreRepository.ensureUserProfile(
                user = user,
                preferredFiat = prefs.preferredFiatCurrency,
                activeEnvironmentId = prefs.activeEnvironmentId
            )
        }
    }

    fun syncAllToFirestore() {
        viewModelScope.launch {
            _actionStatus.update { it.copy(isSyncing = true, statusMessage = "Syncing CoreLens state to Firestore…", errorMessage = null) }
            val user = Firebase.auth.currentUser
            if (user == null || user.uid != currentUserId) {
                _actionStatus.update {
                    it.copy(isSyncing = false, errorMessage = "Active Google session required for Firestore sync.")
                }
                return@launch
            }
            val prefs = localRepository.preferences.settingsFlow.first()
            val profileResult = firestoreRepository.ensureUserProfile(
                user = user,
                preferredFiat = prefs.preferredFiatCurrency,
                activeEnvironmentId = prefs.activeEnvironmentId
            )
            if (profileResult.isFailure) {
                _actionStatus.update {
                    it.copy(
                        isSyncing = false,
                        errorMessage = profileResult.exceptionOrNull()?.localizedMessage ?: "Failed to sync profile"
                    )
                }
                return@launch
            }
            val syncResult = firestoreRepository.syncAllFromLocal(currentUserId, localRepository)
            syncResult
                .onSuccess { count ->
                    _actionStatus.update {
                        it.copy(
                            isSyncing = false,
                            statusMessage = "Synced $count CoreLens records (relays, watch addresses, AlgoFlows, connectors) to Firestore.",
                            errorMessage = null
                        )
                    }
                }
                .onFailure { err ->
                    _actionStatus.update {
                        it.copy(
                            isSyncing = false,
                            errorMessage = err.localizedMessage ?: "Firestore sync failed"
                        )
                    }
                }
        }
    }

    fun analyzeWithGeminiAndSave(topic: String, userPrompt: String) {
        if (userPrompt.isBlank()) {
            _aiState.value = AiInsightUiState.Error("Enter a protocol, transaction, or endpoint prompt to analyze.")
            return
        }
        viewModelScope.launch {
            _aiState.value = AiInsightUiState.Loading
            var latestText = ""
            try {
                val systemContext = """
                    You are an engineering diagnostic engine inside CoreLens (multi-chain RPC, watch-only address monitor, AlgoFlows, Plaid & Magic API studio).
                    Respond concisely with actionable technical findings in plain Markdown.
                    Topic: $topic
                    Operator Prompt: $userPrompt
                """.trimIndent()
                aiService.streamAnalysis(systemContext).collect { partial ->
                    latestText = partial
                    _aiState.value = AiInsightUiState.Streaming(partial)
                }
                if (latestText.isNotBlank()) {
                    _aiState.value = AiInsightUiState.Success(latestText)
                    firestoreRepository.saveAiInsight(
                        userId = currentUserId,
                        topic = topic,
                        promptSummary = userPrompt.take(400),
                        modelName = CoreLensAiService.DEFAULT_MODEL,
                        responseMarkdown = latestText
                    )
                } else {
                    _aiState.value = AiInsightUiState.Error("Gemini returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini analysis timed out", e)
                _aiState.value = AiInsightUiState.Error("Gemini analysis timed out after 60s. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini AI Logic analysis failed", e)
                _aiState.value = AiInsightUiState.Error(e.localizedMessage ?: "Firebase AI Logic request failed.")
            }
        }
    }

    fun deleteInsight(insightId: String) {
        viewModelScope.launch {
            firestoreRepository.deleteAiInsight(currentUserId, insightId)
                .onFailure { err ->
                    _actionStatus.update {
                        it.copy(errorMessage = err.localizedMessage ?: "Unable to delete insight")
                    }
                }
        }
    }

    class Factory(
        private val firestoreRepository: CoreLensFirestoreRepository,
        private val localRepository: CoreLensRepository,
        private val currentUserId: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FirebaseBackendViewModel(
                firestoreRepository = firestoreRepository,
                localRepository = localRepository,
                currentUserId = currentUserId
            ) as T
        }
    }
}
