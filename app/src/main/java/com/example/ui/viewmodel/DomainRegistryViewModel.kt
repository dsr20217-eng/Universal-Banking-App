package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.rpc.AuthorityProbeResult
import com.example.data.rpc.DomainRegistryClient
import com.example.data.rpc.DomainWhoisRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface DomainLookupState {
    data object Idle : DomainLookupState
    data object Loading : DomainLookupState
    data class Success(val record: DomainWhoisRecord) : DomainLookupState
    data class Error(val message: String) : DomainLookupState
}

data class DomainRegistryUiState(
    val domainInput: String = "bitcoin.org",
    val lookupState: DomainLookupState = DomainLookupState.Idle,
    val authorityProbes: List<AuthorityProbeResult> = emptyList(),
    val probingAuthorities: Boolean = false
)

class DomainRegistryViewModel(
    private val client: DomainRegistryClient = DomainRegistryClient()
) : ViewModel() {

    private val _uiState = MutableStateFlow(DomainRegistryUiState())
    val uiState: StateFlow<DomainRegistryUiState> = _uiState.asStateFlow()

    fun updateDomainInput(value: String) {
        _uiState.update { it.copy(domainInput = value) }
    }

    fun performLookup() {
        val domain = _uiState.value.domainInput
        viewModelScope.launch {
            _uiState.update { it.copy(lookupState = DomainLookupState.Loading) }
            client.lookupDomain(domain)
                .onSuccess { record ->
                    _uiState.update { it.copy(lookupState = DomainLookupState.Success(record)) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            lookupState = DomainLookupState.Error(
                                err.message ?: "WHOIS / RDAP lookup failed"
                            )
                        )
                    }
                }
        }
    }

    fun probeAuthoritiesAndGov() {
        viewModelScope.launch {
            _uiState.update { it.copy(probingAuthorities = true) }
            val results = client.probeAuthorityAndGovEndpoints()
            _uiState.update {
                it.copy(
                    probingAuthorities = false,
                    authorityProbes = results
                )
            }
        }
    }
}
