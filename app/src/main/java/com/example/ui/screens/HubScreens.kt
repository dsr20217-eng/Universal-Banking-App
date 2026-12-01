package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.CoreLensEnvironmentPreset
import com.example.data.local.AutoSavedSettings
import com.example.ui.viewmodel.ChainSpecsUiState
import com.example.ui.viewmodel.ChainSpecsViewModel
import com.example.ui.viewmodel.CodecUiState
import com.example.ui.viewmodel.CodecViewModel
import com.example.ui.viewmodel.DispatchUiState
import com.example.ui.viewmodel.DispatchViewModel
import com.example.ui.viewmodel.DomainRegistryUiState
import com.example.ui.viewmodel.DomainRegistryViewModel
import com.example.ui.viewmodel.NodeUiState
import com.example.ui.viewmodel.NodeViewModel
import com.example.ui.viewmodel.RelaysUiState
import com.example.ui.viewmodel.RelaysViewModel
import com.example.ui.viewmodel.TxInspectorUiState
import com.example.ui.viewmodel.TxInspectorViewModel

@Composable
fun NodeRelaysHubScreen(
    nodeState: NodeUiState,
    nodeViewModel: NodeViewModel,
    relaysState: RelaysUiState,
    relaysViewModel: RelaysViewModel,
    settings: AutoSavedSettings,
    watchAddressCount: Int,
    marketQuoteCount: Int,
    algoFlowCount: Int,
    dispatchCount: Int,
    attachedSourceCount: Int,
    historyCount: Int,
    onApplyPreset: (CoreLensEnvironmentPreset) -> Unit,
    onToggleAutoSaveHistory: (Boolean) -> Unit,
    onToggleBiometricOnLaunch: (Boolean) -> Unit = {},
    onLockDashboardNow: () -> Unit = {},
    onJumpToRoute: (String) -> Unit = {},
    onOpenWalkthrough: () -> Unit = {},
    onOpenCloudSyncAi: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) }
    BackHandler(enabled = selectedSubTab != 0) {
        selectedSubTab = 0
    }

    val systemTabLabel = stringResource(id = R.string.system_hub_tab_label)
    val tabs = listOf("Node RPC", "Relays A–Z", "Environments", systemTabLabel)
    Column(modifier = modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("node_relays_hub_tabs")
        ) {
            tabs.forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = selectedSubTab == idx,
                    onClick = { selectedSubTab = idx },
                    shape = SegmentedButtonDefaults.itemShape(idx, tabs.size),
                    modifier = Modifier.testTag("node_hub_tab_$idx")
                ) {
                    Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        when (selectedSubTab) {
            0 -> NodeScreen(
                uiState = nodeState,
                viewModel = nodeViewModel,
                onOpenWalkthrough = onOpenWalkthrough,
                onOpenCloudSyncAi = onOpenCloudSyncAi,
                modifier = Modifier.weight(1f)
            )
            1 -> RelaysScreen(
                uiState = relaysState,
                viewModel = relaysViewModel,
                onAutopilotSeedAndProbe = {
                    relaysViewModel.autopilotSeedAndProbeAll(nodeState.autopilotConfig)
                },
                modifier = Modifier.weight(1f)
            )
            2 -> EnvironmentsScreen(
                activeEnvironmentId = nodeState.activeEnvironmentId,
                settings = settings,
                relayCount = relaysState.savedRelays.size,
                watchAddressCount = watchAddressCount,
                marketQuoteCount = marketQuoteCount,
                algoFlowCount = algoFlowCount,
                dispatchCount = dispatchCount,
                attachedSourceCount = attachedSourceCount,
                historyCount = historyCount,
                onApplyPreset = { preset ->
                    onApplyPreset(preset)
                    selectedSubTab = 0
                },
                onToggleAutoSaveHistory = onToggleAutoSaveHistory,
                onToggleBiometricOnLaunch = onToggleBiometricOnLaunch,
                onLockDashboardNow = onLockDashboardNow,
                onOpenCloudSyncAi = onOpenCloudSyncAi,
                modifier = Modifier.weight(1f)
            )
            else -> SystemHardwareScreen(
                settings = settings,
                activeEnvironmentId = nodeState.activeEnvironmentId,
                onToggleBiometricOnLaunch = onToggleBiometricOnLaunch,
                onLockDashboardNow = onLockDashboardNow,
                onJumpToRoute = onJumpToRoute,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun CodecInspectHubScreen(
    codecState: CodecUiState,
    codecViewModel: CodecViewModel,
    txState: TxInspectorUiState,
    txViewModel: TxInspectorViewModel,
    chainSpecsState: ChainSpecsUiState,
    chainSpecsViewModel: ChainSpecsViewModel,
    selectedSubTab: Int,
    onSelectSubTab: (Int) -> Unit,
    onWatchAddress: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = selectedSubTab != 0) {
        onSelectSubTab(0)
    }

    val tabs = listOf("Codec Lab", "Tx Hex", "Chain Specs")
    Column(modifier = modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("codec_inspect_hub_tabs")
        ) {
            tabs.forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = selectedSubTab == idx,
                    onClick = { onSelectSubTab(idx) },
                    shape = SegmentedButtonDefaults.itemShape(idx, tabs.size),
                    modifier = Modifier.testTag("codec_hub_tab_$idx")
                ) {
                    Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        when (selectedSubTab) {
            0 -> CodecScreen(
                uiState = codecState,
                viewModel = codecViewModel,
                onWatchAddress = onWatchAddress,
                modifier = Modifier.weight(1f)
            )
            1 -> TxInspectorScreen(
                uiState = txState,
                viewModel = txViewModel,
                onInspectAddressInCodec = { addr ->
                    codecViewModel.inspectAddressFromExternal(addr)
                    onSelectSubTab(0)
                },
                onWatchAddress = onWatchAddress,
                modifier = Modifier.weight(1f)
            )
            else -> ChainSpecsScreen(
                uiState = chainSpecsState,
                viewModel = chainSpecsViewModel,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun DispatchRegistryHubScreen(
    dispatchState: DispatchUiState,
    dispatchViewModel: DispatchViewModel,
    domainState: DomainRegistryUiState,
    domainViewModel: DomainRegistryViewModel,
    modifier: Modifier = Modifier
) {
    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) }
    BackHandler(enabled = selectedSubTab != 0) {
        selectedSubTab = 0
    }

    val tabs = listOf("Inbox / Outbox / SAF", "Domain WHOIS")
    Column(modifier = modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("dispatch_hub_tabs")
        ) {
            tabs.forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = selectedSubTab == idx,
                    onClick = { selectedSubTab = idx },
                    shape = SegmentedButtonDefaults.itemShape(idx, tabs.size),
                    modifier = Modifier.testTag("dispatch_hub_tab_$idx")
                ) {
                    Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        if (selectedSubTab == 0) {
            DispatchScreen(
                uiState = dispatchState,
                viewModel = dispatchViewModel,
                modifier = Modifier.weight(1f)
            )
        } else {
            DomainRegistryScreen(
                uiState = domainState,
                viewModel = domainViewModel,
                onApplyDomainToDispatch = { domain ->
                    dispatchViewModel.updateDomainRouting(
                        domain = domain,
                        sender = "dispatch@$domain",
                        recipient = dispatchState.recipientEmail
                    )
                    selectedSubTab = 0
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}
