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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AlgoFlowEntity
import com.example.data.local.AlgoFlowRunEntity
import com.example.domain.AlgoStepType
import com.example.ui.components.CopyableMonoBlock
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CoreLensTheme
import com.example.ui.theme.MonoTextStyle
import com.example.ui.viewmodel.AlgoFlowDraft
import com.example.ui.viewmodel.AlgoFlowsTab
import com.example.ui.viewmodel.AlgoFlowsUiState
import com.example.ui.viewmodel.AlgoFlowsViewModel

@Composable
fun AlgoFlowsScreen(
    uiState: AlgoFlowsUiState,
    viewModel: AlgoFlowsViewModel,
    modifier: Modifier = Modifier
) {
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
                    title = "AlgoFlows AppEngine",
                    subtitle = "Orchestrates Market Oracles, Mempool Fees, Watchlist Audits, Relay Probes, Formula Eval & SHA-256 Proofs",
                    icon = Icons.Outlined.AccountTree
                )
            }

            item {
                AppEngineControlCard(uiState = uiState, viewModel = viewModel)
            }

            item {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("algoflows_tab_row")
                ) {
                    AlgoFlowsTab.entries.forEachIndexed { idx, tab ->
                        SegmentedButton(
                            selected = uiState.activeTab == tab,
                            onClick = { viewModel.selectTab(tab) },
                            shape = SegmentedButtonDefaults.itemShape(idx, AlgoFlowsTab.entries.size),
                            modifier = Modifier.testTag("algoflows_tab_${tab.name.lowercase()}")
                        ) {
                            Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            when (uiState.activeTab) {
                AlgoFlowsTab.WORKFLOWS -> {
                    item {
                        Button(
                            onClick = viewModel::openNewFlowEditor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("add_algoflow_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Create AlgoFlow")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Create Custom AppEngine Flow")
                        }
                    }
                    items(uiState.flows, key = { it.id }) { flow ->
                        AlgoFlowCard(
                            flow = flow,
                            isRunning = flow.id in uiState.runningFlowIds,
                            onRun = { viewModel.runFlow(flow) },
                            onToggleEnabled = { viewModel.toggleFlowEnabled(flow) },
                            onEdit = { viewModel.openEditFlowEditor(flow) },
                            onDelete = { viewModel.deleteFlow(flow.id) }
                        )
                    }
                }

                AlgoFlowsTab.RUN_LOGS -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionHeader(
                                title = "Immutable Run Proofs (${uiState.runLogs.size})",
                                subtitle = "Deterministic traces sealed with SHA-256",
                                icon = Icons.Outlined.History
                            )
                            if (uiState.runLogs.isNotEmpty()) {
                                TextButton(onClick = viewModel::clearRunLogs) {
                                    Text("Clear")
                                }
                            }
                        }
                    }
                    if (uiState.runLogs.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = "No AppEngine runs recorded yet. Tap Execute Flow on any pipeline to run telemetry, math evaluation, and SHA-256 attestation.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        }
                    } else {
                        items(uiState.runLogs, key = { it.id }) { run ->
                            AlgoFlowRunCard(run = run)
                        }
                    }
                }
            }
        }
    }

    val draft = uiState.editorDraft
    if (draft != null) {
        AlgoFlowEditorDialog(
            draft = draft,
            formulaPreview = uiState.editorFormulaPreview,
            errorMessage = uiState.editorError,
            onUpdate = viewModel::updateDraft,
            onDismiss = viewModel::dismissEditor,
            onSave = viewModel::saveDraft
        )
    }
}

@Composable
private fun AppEngineControlCard(
    uiState: AlgoFlowsUiState,
    viewModel: AlgoFlowsViewModel
) {
    val activeCount = uiState.flows.count { it.isEnabled }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                    Text("Engine Scheduler ($activeCount active flows)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Runs AUTO_60S / AUTO_300S pipelines & emits Inbox proofs",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = uiState.autoSchedulerEnabled,
                    onCheckedChange = viewModel::toggleAutoScheduler,
                    modifier = Modifier.testTag("algoflows_scheduler_switch")
                )
            }
            OutlinedButton(
                onClick = viewModel::runAllEnabledFlows,
                enabled = activeCount > 0 && uiState.runningFlowIds.isEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("algoflows_run_all_button")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Run all enabled flows")
                Spacer(modifier = Modifier.width(6.dp))
                Text("Run All Active Pipelines Now")
            }
            uiState.lastBannerMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlgoFlowCard(
    flow: AlgoFlowEntity,
    isRunning: Boolean,
    onRun: () -> Unit,
    onToggleEnabled: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val ext = CoreLensTheme.extendedColors
    val statusColor = when (flow.lastRunStatus) {
        "SUCCESS" -> ext.valid
        "FAILED" -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.testTag("algoflow_card_${flow.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(flow.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${flow.category} · ${flow.triggerMode} · Runs: ${flow.executionCount}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Switch(
                    checked = flow.isEnabled,
                    onCheckedChange = { onToggleEnabled() }
                )
            }

            Text(
                text = flow.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StatusPill(
                    label = flow.lastRunStatus,
                    color = statusColor,
                    containerColor = statusColor.copy(alpha = 0.14f)
                )
                flow.stepsCsv.split(",").filter { it.isNotBlank() }.forEach { step ->
                    StatusPill(
                        label = step.trim(),
                        color = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    )
                }
            }

            CopyableMonoBlock(
                label = "AppEngine Formula",
                value = flow.mathFormula,
                testTag = "algoflow_formula_${flow.id}",
                maxLines = 2
            )

            if (flow.lastOutputSummary.isNotBlank()) {
                Text(
                    text = "Last Output: ${flow.lastOutputSummary}",
                    style = MonoTextStyle,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (flow.lastSha256Proof.isNotBlank()) {
                CopyableMonoBlock(
                    label = "Last SHA-256 Attestation",
                    value = flow.lastSha256Proof,
                    testTag = "algoflow_proof_${flow.id}",
                    maxLines = 2
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onRun,
                    enabled = !isRunning,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("run_algoflow_${flow.id}")
                ) {
                    if (isRunning) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Execute flow")
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isRunning) "Executing…" else "Execute Flow")
                }
                IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Edit flow")
                }
                IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete flow", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun AlgoFlowRunCard(run: AlgoFlowRunEntity) {
    val ext = CoreLensTheme.extendedColors
    val isOk = run.status == "SUCCESS"
    val color = if (isOk) ext.valid else MaterialTheme.colorScheme.error

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(run.flowName, style = MaterialTheme.typography.titleSmall)
                StatusPill(
                    label = "${run.status} · ${run.durationMs}ms",
                    color = color,
                    containerColor = color.copy(alpha = 0.14f)
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            CopyableMonoBlock(
                label = "Step Execution Trace",
                value = run.stepTraceText,
                testTag = "algorun_trace_${run.id}",
                maxLines = 6
            )
            CopyableMonoBlock(
                label = "SHA-256 Proof",
                value = run.digestSha256,
                testTag = "algorun_sha_${run.id}",
                maxLines = 2
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlgoFlowEditorDialog(
    draft: AlgoFlowDraft,
    formulaPreview: String?,
    errorMessage: String?,
    onUpdate: ((AlgoFlowDraft) -> AlgoFlowDraft) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (draft.id == 0L) "New AlgoFlow Pipeline" else "Edit AlgoFlow")
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close dialog")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft.name,
                    onValueChange = { v -> onUpdate { it.copy(name = v) } },
                    label = { Text("Pipeline Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("algoflow_editor_name")
                )
                OutlinedTextField(
                    value = draft.description,
                    onValueChange = { v -> onUpdate { it.copy(description = v) } },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Trigger Mode", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("MANUAL", "AUTO_60S", "AUTO_300S").forEach { mode ->
                        FilterChip(
                            selected = draft.triggerMode == mode,
                            onClick = { onUpdate { it.copy(triggerMode = mode) } },
                            label = { Text(mode) }
                        )
                    }
                }
                Text("Pipeline Steps", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AlgoStepType.entries.forEach { step ->
                        val selected = step in draft.selectedSteps
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onUpdate { d ->
                                    val next = if (selected) d.selectedSteps - step else d.selectedSteps + step
                                    d.copy(selectedSteps = next)
                                }
                            },
                            label = { Text(step.title) }
                        )
                    }
                }
                OutlinedTextField(
                    value = draft.mathFormula,
                    onValueChange = { v -> onUpdate { it.copy(mathFormula = v) } },
                    label = { Text("Math Formula (e.g. watchlist_btc_total * btc_usd)") },
                    textStyle = MonoTextStyle,
                    modifier = Modifier.fillMaxWidth().testTag("algoflow_editor_formula")
                )
                if (formulaPreview != null) {
                    Text(
                        text = formulaPreview,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                OutlinedTextField(
                    value = draft.webhookTargetUrl,
                    onValueChange = { v -> onUpdate { it.copy(webhookTargetUrl = v) } },
                    label = { Text("Optional Webhook URL (if WEBHOOK_POST step active)") },
                    singleLine = true,
                    textStyle = MonoTextStyle,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Log result to Dispatch Inbox", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = draft.dispatchToInbox,
                        onCheckedChange = { v -> onUpdate { it.copy(dispatchToInbox = v) } }
                    )
                }
                if (errorMessage != null) {
                    Text(errorMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSave,
                modifier = Modifier.testTag("algoflow_editor_save_button")
            ) {
                Text("Save Flow")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
