package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DomainVerification
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.CopyableMonoBlock
import com.example.ui.components.KeyValueRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CoreLensTheme
import com.example.ui.theme.MonoTextStyle
import com.example.ui.viewmodel.DomainLookupState
import com.example.ui.viewmodel.DomainRegistryUiState
import com.example.ui.viewmodel.DomainRegistryViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DomainRegistryScreen(
    uiState: DomainRegistryUiState,
    viewModel: DomainRegistryViewModel,
    onApplyDomainToDispatch: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ext = CoreLensTheme.extendedColors
    val quickDomains = listOf("bitcoin.org", "mempool.space", "icann.org", "iana.org")

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                SectionHeader(
                    title = "Domain Registry & WHOIS / RDAP",
                    subtitle = "Real-time OkHttp RDAP inspection for domain registration, expiry & DNSSEC",
                    icon = Icons.Outlined.DomainVerification
                )
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            quickDomains.forEach { sample ->
                                FilterChip(
                                    selected = uiState.domainInput.equals(sample, ignoreCase = true),
                                    onClick = { viewModel.updateDomainInput(sample) },
                                    label = { Text(sample) },
                                    modifier = Modifier.testTag("domain_preset_${sample.replace('.', '_')}")
                                )
                            }
                        }

                        OutlinedTextField(
                            value = uiState.domainInput,
                            onValueChange = viewModel::updateDomainInput,
                            label = { Text("Domain Name") },
                            placeholder = { Text("e.g. bitcoin.org") },
                            singleLine = true,
                            textStyle = MonoTextStyle,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("domain_registry_input")
                        )

                        Button(
                            onClick = viewModel::performLookup,
                            enabled = uiState.lookupState !is DomainLookupState.Loading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("domain_whois_lookup_button")
                        ) {
                            if (uiState.lookupState is DomainLookupState.Loading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(Icons.Outlined.Search, contentDescription = "Lookup WHOIS")
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (uiState.lookupState is DomainLookupState.Loading) "Querying RDAP…"
                                else "WHOIS / RDAP Lookup"
                            )
                        }
                    }
                }
            }

            when (val state = uiState.lookupState) {
                is DomainLookupState.Idle -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Ready for Real-Time WHOIS / RDAP Query", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Enter a domain above and tap WHOIS / RDAP Lookup to inspect live registrar, registration timestamp, expiration date, EPP status codes, and nameservers via OkHttp.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                is DomainLookupState.Loading -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp))
                                Text("Resolving RDAP registry record for ${uiState.domainInput}…")
                            }
                        }
                    }
                }

                is DomainLookupState.Error -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Registry Lookup Error",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }

                is DomainLookupState.Success -> {
                    val rec = state.record
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.testTag("domain_whois_result_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rec.ldhName, style = MaterialTheme.typography.titleLarge)
                                        Text(
                                            text = "Registrar: ${rec.registrar}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    StatusPill(
                                        label = if (rec.dnssecSigned) "DNSSEC Signed" else "Active Record",
                                        color = ext.valid,
                                        containerColor = ext.valid.copy(alpha = 0.14f)
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                KeyValueRow("Registration Date", rec.registeredDate, monoValue = true)
                                KeyValueRow("Expiration Date", rec.expirationDate, monoValue = true)
                                KeyValueRow("Last Registry Update", rec.lastChangedDate, monoValue = true)
                                KeyValueRow("Registry Handle", rec.handle, monoValue = true)
                                if (rec.statuses.isNotEmpty()) {
                                    Text(
                                        text = "EPP Status Flags",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        rec.statuses.forEach { st ->
                                            StatusPill(
                                                label = st,
                                                color = MaterialTheme.colorScheme.primary,
                                                containerColor = MaterialTheme.colorScheme.primaryContainer
                                            )
                                        }
                                    }
                                }
                                if (rec.nameservers.isNotEmpty()) {
                                    CopyableMonoBlock(
                                        label = "Authoritative Nameservers (${rec.nameservers.size})",
                                        value = rec.nameservers.joinToString("\n"),
                                        testTag = "domain_nameservers_block"
                                    )
                                }
                                if (onApplyDomainToDispatch != null) {
                                    OutlinedButton(
                                        onClick = { onApplyDomainToDispatch(rec.domain) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("domain_use_in_dispatch_button")
                                    ) {
                                        Text("Use '${rec.domain}' in Dispatch Custom Domain")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeader(
                            title = "Global Authorities, Cloudflare DoH & Public Feeds",
                            subtitle = "Unaffiliated public HTTP/API availability checks (ICANN, WHOIS, Cloudflare, SEC, IRS, US Treasury, Fed)",
                            icon = Icons.Outlined.DomainVerification
                        )
                        OutlinedButton(
                            onClick = viewModel::probeAuthoritiesAndGov,
                            enabled = !uiState.probingAuthorities,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("probe_authorities_button")
                        ) {
                            if (uiState.probingAuthorities) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Probing Global Authorities & DoH…")
                            } else {
                                Text("Probe ICANN, WHOIS, Cloudflare DoH & Gov Feeds")
                            }
                        }

                        if (uiState.authorityProbes.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            uiState.authorityProbes.forEach { probe ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(probe.label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                        StatusPill(
                                            label = if (probe.httpCode > 0) "HTTP ${probe.httpCode} · ${probe.latencyMs}ms" else "Offline",
                                            color = if (probe.isReachable) ext.valid else MaterialTheme.colorScheme.error,
                                            containerColor = (if (probe.isReachable) ext.valid else MaterialTheme.colorScheme.error).copy(alpha = 0.14f)
                                        )
                                    }
                                    Text(probe.url, style = MonoTextStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(probe.snippet, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
