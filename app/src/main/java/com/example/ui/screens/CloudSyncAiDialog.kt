package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.KeyValueRow
import com.example.ui.components.StatusPill
import com.example.ui.theme.CoreLensTheme
import com.example.ui.viewmodel.AiInsightUiState
import com.example.ui.viewmodel.CloudUiState
import com.example.ui.viewmodel.FirebaseBackendViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun CloudSyncAiDialog(
    viewModel: FirebaseBackendViewModel,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val ext = CoreLensTheme.extendedColors
    val relaysState by viewModel.relaysState.collectAsStateWithLifecycle()
    val addressesState by viewModel.watchAddressesState.collectAsStateWithLifecycle()
    val flowsState by viewModel.algoFlowsState.collectAsStateWithLifecycle()
    val insightsState by viewModel.aiInsightsState.collectAsStateWithLifecycle()
    val connectorsState by viewModel.customConnectorsState.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val actionStatus by viewModel.actionStatus.collectAsStateWithLifecycle()

    val currentUser = remember { Firebase.auth.currentUser }
    val dbId = stringResource(id = R.string.firestore_database_id)
    var topicInput by rememberSaveable { mutableStateOf("RPC & Multi-Chain Health Audit") }
    var promptInput by rememberSaveable {
        mutableStateOf("Summarize best practices for securing Bitcoin Core JSON-RPC + Plaid Live + Magic API production credentials.")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Firebase Firestore & AI Logic") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Google Account", style = MaterialTheme.typography.titleSmall)
                            StatusPill(
                                label = "Authenticated",
                                color = ext.valid,
                                containerColor = ext.valid.copy(alpha = 0.14f)
                            )
                        }
                        KeyValueRow("Operator", currentUser?.displayName ?: "Verified User")
                        KeyValueRow("Email", currentUser?.email ?: "Google ID")
                        KeyValueRow("Package", context.packageName, monoValue = true)
                        KeyValueRow("Firestore DB", dbId.take(24) + "…", monoValue = true)
                    }
                }

                val relayCount = (relaysState as? CloudUiState.Success)?.data?.size ?: 0
                val addrCount = (addressesState as? CloudUiState.Success)?.data?.size ?: 0
                val flowCount = (flowsState as? CloudUiState.Success)?.data?.size ?: 0
                val connCount = (connectorsState as? CloudUiState.Success)?.data?.size ?: 0
                KeyValueRow("Cloud Synced", "$relayCount relays · $addrCount addrs · $flowCount flows · $connCount links")

                Button(
                    onClick = { viewModel.syncAllToFirestore() },
                    enabled = !actionStatus.isSyncing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("cloud_sync_now_button")
                ) {
                    if (actionStatus.isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Syncing to Firestore…")
                    } else {
                        Icon(Icons.Outlined.CloudSync, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sync Local Integrations to Firestore")
                    }
                }

                if (!actionStatus.statusMessage.isNullOrBlank()) {
                    Text(
                        text = actionStatus.statusMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.valid
                    )
                }
                if (!actionStatus.errorMessage.isNullOrBlank()) {
                    Text(
                        text = actionStatus.errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text("Gemini AI Logic (gemini-4-hydrogen)", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = topicInput,
                    onValueChange = { topicInput = it },
                    label = { Text("Analysis Topic") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = promptInput,
                    onValueChange = { promptInput = it },
                    label = { Text("Ask Gemini AI Logic") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gemini_prompt_input")
                )
                OutlinedButton(
                    onClick = { viewModel.analyzeWithGeminiAndSave(topicInput, promptInput) },
                    enabled = aiState !is AiInsightUiState.Loading && aiState !is AiInsightUiState.Streaming,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("run_gemini_analysis_button")
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Run Gemini Analysis & Save")
                }

                when (val state = aiState) {
                    AiInsightUiState.Idle -> Unit
                    AiInsightUiState.Loading -> Text("Connecting to Firebase AI Logic…", style = MaterialTheme.typography.bodySmall)
                    is AiInsightUiState.Streaming -> Text(state.text, style = MaterialTheme.typography.bodySmall)
                    is AiInsightUiState.Success -> Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        Text(
                            text = state.text,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    is AiInsightUiState.Error -> Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                val savedInsights = (insightsState as? CloudUiState.Success)?.data.orEmpty()
                if (savedInsights.isNotEmpty()) {
                    Text("Saved Cloud AI Insights (${savedInsights.size})", style = MaterialTheme.typography.labelLarge)
                    savedInsights.take(3).forEach { item ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.topic, style = MaterialTheme.typography.labelMedium)
                                    Text(
                                        text = item.responseMarkdown.take(120),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteInsight(item.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete insight")
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onDismiss()
                    onSignOut()
                },
                modifier = Modifier.testTag("cloud_sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Sign Out")
            }
        }
    )
}
