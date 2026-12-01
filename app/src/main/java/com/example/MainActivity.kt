package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.CandlestickChart
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.configureAppCheck
import com.example.data.local.AutoSavedSettings
import com.example.data.local.CoreLensDatabase
import com.example.data.local.CoreLensPreferences
import com.example.data.local.CoreLensRepository
import com.example.data.remote.CoreLensFirestoreRepository
import com.example.ui.auth.signOut
import com.example.ui.components.WalkthroughDialog
import com.example.ui.screens.AlgoFlowsScreen
import com.example.ui.screens.BiometricAuthScreen
import com.example.ui.screens.CloudSyncAiDialog
import com.example.ui.screens.CodecInspectHubScreen
import com.example.ui.screens.DispatchRegistryHubScreen
import com.example.ui.screens.FirebaseAuthScreen
import com.example.ui.screens.MarketPortfolioScreen
import com.example.ui.screens.NodeRelaysHubScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.CoreLensTheme
import com.example.ui.viewmodel.AlgoFlowsViewModel
import com.example.ui.viewmodel.ChainSpecsViewModel
import com.example.ui.viewmodel.CodecViewModel
import com.example.ui.viewmodel.DispatchViewModel
import com.example.ui.viewmodel.DomainRegistryViewModel
import com.example.ui.viewmodel.FirebaseBackendViewModel
import com.example.ui.viewmodel.NodeViewModel
import com.example.ui.viewmodel.PortfolioMarketViewModel
import com.example.ui.viewmodel.RelaysViewModel
import com.example.ui.viewmodel.TxInspectorViewModel
import com.example.ui.viewmodel.WalletViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

const val ROUTE_NODE = "node"
const val ROUTE_WALLET = "wallet"
const val ROUTE_MARKET = "market"
const val ROUTE_FLOWS = "flows"
const val ROUTE_CODEC = "codec"
const val ROUTE_DISPATCH = "dispatch"

private data class TopLevelDestination(
    val route: String,
    val labelResId: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topLevelDestinations = listOf(
    TopLevelDestination(
        route = ROUTE_NODE,
        labelResId = R.string.nav_node,
        selectedIcon = Icons.Filled.Hub,
        unselectedIcon = Icons.Outlined.Hub,
        testTag = "nav_tab_node"
    ),
    TopLevelDestination(
        route = ROUTE_WALLET,
        labelResId = R.string.nav_wallet,
        selectedIcon = Icons.Filled.AccountBalanceWallet,
        unselectedIcon = Icons.Outlined.AccountBalanceWallet,
        testTag = "nav_tab_wallet"
    ),
    TopLevelDestination(
        route = ROUTE_MARKET,
        labelResId = R.string.nav_market,
        selectedIcon = Icons.Filled.CandlestickChart,
        unselectedIcon = Icons.Outlined.CandlestickChart,
        testTag = "nav_tab_market"
    ),
    TopLevelDestination(
        route = ROUTE_FLOWS,
        labelResId = R.string.nav_flows,
        selectedIcon = Icons.Filled.AccountTree,
        unselectedIcon = Icons.Outlined.AccountTree,
        testTag = "nav_tab_flows"
    ),
    TopLevelDestination(
        route = ROUTE_CODEC,
        labelResId = R.string.nav_codec,
        selectedIcon = Icons.Filled.Code,
        unselectedIcon = Icons.Outlined.Code,
        testTag = "nav_tab_codec"
    ),
    TopLevelDestination(
        route = ROUTE_DISPATCH,
        labelResId = R.string.nav_dispatch,
        selectedIcon = Icons.Filled.Inbox,
        unselectedIcon = Icons.Outlined.Inbox,
        testTag = "nav_tab_dispatch"
    )
)

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            CoreLensTheme {
                CoreLensApp()
            }
        }
    }
}

@Composable
fun CoreLensApp() {
    val context = LocalContext.current.applicationContext
    val repository = remember {
        CoreLensRepository(
            db = CoreLensDatabase.getInstance(context),
            preferences = CoreLensPreferences(context)
        )
    }

    val loadedSettings by repository.preferences.settingsFlow.collectAsStateWithLifecycle(
        initialValue = null
    )
    val settings = loadedSettings ?: AutoSavedSettings()
    var isDashboardUnlocked by rememberSaveable { mutableStateOf(false) }

    val firebaseAuth = remember { Firebase.auth }
    var currentUser by remember { mutableStateOf(firebaseAuth.currentUser) }
    DisposableEffect(firebaseAuth) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        firebaseAuth.addAuthStateListener(listener)
        onDispose {
            firebaseAuth.removeAuthStateListener(listener)
        }
    }

    if (loadedSettings == null) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {}
        return
    }

    if (settings.requireBiometricOnLaunch && !isDashboardUnlocked) {
        BiometricAuthScreen(
            settings = settings,
            onAuthenticated = { isDashboardUnlocked = true }
        )
        return
    }

    val signedInUser = currentUser
    if (signedInUser == null) {
        FirebaseAuthScreen(
            onAuthSuccess = { currentUser = firebaseAuth.currentUser }
        )
        return
    }

    key(signedInUser.uid) {
        AuthenticatedCoreLensDashboard(
            userId = signedInUser.uid,
            repository = repository,
            settings = settings,
            hasCompletedWalkthrough = loadedSettings?.hasCompletedWalkthrough == true,
            onLockDashboard = { isDashboardUnlocked = false }
        )
    }
}

@Composable
private fun AuthenticatedCoreLensDashboard(
    userId: String,
    repository: CoreLensRepository,
    settings: AutoSavedSettings,
    hasCompletedWalkthrough: Boolean,
    onLockDashboard: () -> Unit
) {
    val context = LocalContext.current.applicationContext
    val activityContext = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember(activityContext) { CredentialManager.create(activityContext) }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_NODE
    var codecHubSubTab by rememberSaveable { mutableIntStateOf(0) }

    val firebaseBackendViewModel: FirebaseBackendViewModel = viewModel(
        key = userId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                FirebaseBackendViewModel(
                    firestoreRepository = CoreLensFirestoreRepository(
                        db = FirebaseFirestore.getInstance(dbId)
                    ),
                    localRepository = repository,
                    currentUserId = userId
                )
            }
        }
    )

    val nodeViewModel: NodeViewModel = viewModel(factory = NodeViewModel.Factory(repository, context))
    val relaysViewModel: RelaysViewModel = viewModel(factory = RelaysViewModel.Factory(repository, context))
    val portfolioMarketViewModel: PortfolioMarketViewModel =
        viewModel(factory = PortfolioMarketViewModel.Factory(repository))
    val algoFlowsViewModel: AlgoFlowsViewModel =
        viewModel(factory = AlgoFlowsViewModel.Factory(repository))
    val dispatchViewModel: DispatchViewModel = viewModel(factory = DispatchViewModel.Factory(repository))
    val domainRegistryViewModel: DomainRegistryViewModel = viewModel()
    val codecViewModel: CodecViewModel = viewModel(factory = CodecViewModel.Factory(repository))
    val txViewModel: TxInspectorViewModel = viewModel(factory = TxInspectorViewModel.Factory(repository))
    val chainSpecsViewModel: ChainSpecsViewModel = viewModel()
    val walletViewModel: WalletViewModel = viewModel(factory = WalletViewModel.Factory(repository))

    val firebaseActionStatus by firebaseBackendViewModel.actionStatus.collectAsStateWithLifecycle()
    val nodeState by nodeViewModel.uiState.collectAsStateWithLifecycle()
    val relaysState by relaysViewModel.uiState.collectAsStateWithLifecycle()
    val marketState by portfolioMarketViewModel.uiState.collectAsStateWithLifecycle()
    val algoFlowsState by algoFlowsViewModel.uiState.collectAsStateWithLifecycle()
    val dispatchState by dispatchViewModel.uiState.collectAsStateWithLifecycle()
    val domainState by domainRegistryViewModel.uiState.collectAsStateWithLifecycle()
    val codecState by codecViewModel.uiState.collectAsStateWithLifecycle()
    val txState by txViewModel.uiState.collectAsStateWithLifecycle()
    val chainSpecsState by chainSpecsViewModel.uiState.collectAsStateWithLifecycle()
    val walletState by walletViewModel.uiState.collectAsStateWithLifecycle()

    var showWalkthroughManual by rememberSaveable { mutableStateOf(false) }
    var dismissedWalkthroughThisSession by rememberSaveable { mutableStateOf(false) }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val label = stringResource(id = dest.labelResId)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label, maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                                alwaysShowLabel = true,
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val label = stringResource(id = dest.labelResId)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_NODE,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_NODE) {
                        NodeRelaysHubScreen(
                            nodeState = nodeState,
                            nodeViewModel = nodeViewModel,
                            relaysState = relaysState,
                            relaysViewModel = relaysViewModel,
                            settings = settings,
                            watchAddressCount = marketState.watchAddresses.size,
                            marketQuoteCount = marketState.marketQuotes.size,
                            algoFlowCount = algoFlowsState.flows.size,
                            dispatchCount = dispatchState.messages.size,
                            attachedSourceCount = dispatchState.attachedSources.size,
                            historyCount = codecState.history.size + txState.history.size,
                            onApplyPreset = { preset ->
                                nodeViewModel.applyEnvironmentPreset(preset)
                            },
                            onToggleAutoSaveHistory = { enabled ->
                                coroutineScope.launch {
                                    repository.preferences.setAutoSaveHistory(enabled)
                                }
                            },
                            onToggleBiometricOnLaunch = { enabled ->
                                coroutineScope.launch {
                                    repository.preferences.setRequireBiometricOnLaunch(enabled)
                                }
                            },
                            onLockDashboardNow = {
                                coroutineScope.launch {
                                    repository.preferences.setRequireBiometricOnLaunch(true)
                                    onLockDashboard()
                                }
                            },
                            onJumpToRoute = { route ->
                                navigateTopLevel(route)
                            },
                            onOpenWalkthrough = { showWalkthroughManual = true },
                            onOpenCloudSyncAi = { firebaseBackendViewModel.setCloudAiDialogVisible(true) }
                        )
                    }
                    composable(ROUTE_WALLET) {
                        WalletScreen(
                            uiState = walletState,
                            viewModel = walletViewModel,
                            onInspectTxHex = { hex ->
                                txViewModel.updateHexInput(hex, recordIfValid = false)
                                codecHubSubTab = 1
                                navigateTopLevel(ROUTE_CODEC)
                            }
                        )
                    }
                    composable(ROUTE_MARKET) {
                        MarketPortfolioScreen(
                            uiState = marketState,
                            viewModel = portfolioMarketViewModel,
                            onInspectAddressInCodec = { address ->
                                codecViewModel.inspectAddressFromExternal(address)
                                codecHubSubTab = 0
                                navigateTopLevel(ROUTE_CODEC)
                            }
                        )
                    }
                    composable(ROUTE_FLOWS) {
                        AlgoFlowsScreen(
                            uiState = algoFlowsState,
                            viewModel = algoFlowsViewModel
                        )
                    }
                    composable(ROUTE_CODEC) {
                        CodecInspectHubScreen(
                            codecState = codecState,
                            codecViewModel = codecViewModel,
                            txState = txState,
                            txViewModel = txViewModel,
                            chainSpecsState = chainSpecsState,
                            chainSpecsViewModel = chainSpecsViewModel,
                            selectedSubTab = codecHubSubTab,
                            onSelectSubTab = { codecHubSubTab = it },
                            onWatchAddress = { address ->
                                portfolioMarketViewModel.openAddWatchAddress(prefillAddress = address)
                                navigateTopLevel(ROUTE_MARKET)
                            }
                        )
                    }
                    composable(ROUTE_DISPATCH) {
                        DispatchRegistryHubScreen(
                            dispatchState = dispatchState,
                            dispatchViewModel = dispatchViewModel,
                            domainState = domainState,
                            domainViewModel = domainRegistryViewModel
                        )
                    }
                }
            }
        }
    }

    if (firebaseActionStatus.showCloudAiDialog) {
        CloudSyncAiDialog(
            viewModel = firebaseBackendViewModel,
            onSignOut = {
                signOut(
                    credentialManager = credentialManager,
                    scope = coroutineScope
                )
            },
            onDismiss = { firebaseBackendViewModel.setCloudAiDialogVisible(false) }
        )
    }

    val shouldShowFirstRunWalkthrough =
        !hasCompletedWalkthrough && !dismissedWalkthroughThisSession
    if (showWalkthroughManual || shouldShowFirstRunWalkthrough) {
        val markWalkthroughDone = {
            showWalkthroughManual = false
            dismissedWalkthroughThisSession = true
            coroutineScope.launch {
                repository.preferences.setWalkthroughCompleted(true)
            }
        }
        WalkthroughDialog(
            nodeState = nodeState,
            marketState = marketState,
            onApplyPreset = { preset -> nodeViewModel.applyEnvironmentPreset(preset) },
            onSaveRpcEndpoint = { host, port, user, pass, autoAuth ->
                nodeViewModel.updateConnectionConfig(
                    hostUrl = host,
                    portText = port,
                    username = user,
                    password = pass,
                    chain = nodeState.config.chain,
                    autopilotAutoAuth = autoAuth
                )
            },
            onAutopilotAll = { nodeViewModel.autopilotAllConnections() },
            onOpenJsonEditor = {
                nodeViewModel.openJsonConfigDialog(true)
                navigateTopLevel(ROUTE_NODE)
            },
            onRunScript = { script ->
                nodeViewModel.applyPreconfiguredScript(script, executeNow = true)
                markWalkthroughDone()
                navigateTopLevel(ROUTE_NODE)
            },
            onCreateLiveWallet = {
                walletViewModel.setDialogState(create = true)
                navigateTopLevel(ROUTE_WALLET)
            },
            onProbePlaidLive = {
                portfolioMarketViewModel.probePlaidLiveDirectory()
            },
            onSyncMarketOracle = { portfolioMarketViewModel.refreshLiveMarketOracle() },
            onJumpToMarketCalculator = {
                portfolioMarketViewModel.openConverterView()
                navigateTopLevel(ROUTE_MARKET)
            },
            onJumpToFlows = { navigateTopLevel(ROUTE_FLOWS) },
            onJumpToCodec = {
                codecHubSubTab = 0
                navigateTopLevel(ROUTE_CODEC)
            },
            onCompleteWalkthrough = { markWalkthroughDone() },
            onDismiss = { markWalkthroughDone() }
        )
    }
}

