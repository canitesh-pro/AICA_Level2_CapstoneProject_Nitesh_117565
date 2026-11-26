package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AppThemeMode
import com.example.data.model.CurrencyCode
import com.example.data.model.UiState
import com.example.data.model.UserRole
import com.example.data.repository.AiAnalystRepository
import com.example.data.repository.MisRepository
import com.example.security.configureAppCheck
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.screens.AdminAndReportsSheet
import com.example.ui.screens.AiAnalystScreen
import com.example.ui.screens.ExecutiveDashboardScreen
import com.example.ui.screens.FinancialsHubScreen
import com.example.ui.screens.PortfolioHubScreen
import com.example.ui.screens.SimulatorAndClosingScreen
import com.example.ui.theme.RealEstate360Theme
import com.example.ui.viewmodel.MisViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import androidx.compose.runtime.withFrameNanos
import com.example.ui.theme.NavyBg
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class NavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    EXECUTIVE("Executive", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    FINANCIALS("Financials", Icons.Filled.AccountBalance, Icons.Outlined.AccountBalance),
    PORTFOLIO("Portfolio", Icons.Filled.Apartment, Icons.Outlined.Apartment),
    SIMULATOR("Sim & Close", Icons.Filled.VerifiedUser, Icons.Outlined.VerifiedUser),
    AI_ANALYST("AI Analyst", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome)
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Initialize FirebaseApp and App Check BEFORE any Firebase.auth/firestore/ai call
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        val repository = MisRepository(applicationContext)
        val aiRepository = AiAnalystRepository()

        setContent {
            var isBootstrapped by remember { mutableStateOf(false) }
            var initialTheme by remember { mutableStateOf(AppThemeMode.EXECUTIVE_NAVY_GOLD) }

            LaunchedEffect(Unit) {
                // Commit Frame 1 immediately so WindowManager SurfaceSyncGroup never times out
                withFrameNanos { }
                initialTheme = withContext(Dispatchers.IO) {
                    repository.warmUp()
                }
                isBootstrapped = true
            }

            if (!isBootstrapped) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(NavyBg)
                )
            } else {
                val currentUser by Firebase.auth.authStateFlow()
                    .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
                val savedTheme by repository.localThemeFlow
                    .collectAsStateWithLifecycle(initialValue = initialTheme)

                if (currentUser == null) {
                    RealEstate360Theme(themeMode = savedTheme) {
                        AuthScreen(onAuthSuccess = {})
                    }
                } else {
                    val user = currentUser!!
                    key(user.uid) {
                        RealEstate360App(
                            currentUserId = user.uid,
                            userEmail = user.email,
                            repository = repository,
                            aiRepository = aiRepository
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RealEstate360App(
    currentUserId: String,
    userEmail: String?,
    repository: MisRepository,
    aiRepository: AiAnalystRepository
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MisViewModel = viewModel(
        key = currentUserId,
        factory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                return MisViewModel(repository, aiRepository, currentUserId) as T
            }
        }
    )

    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
    val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()
    val filteredProjects by viewModel.filteredProjects.collectAsStateWithLifecycle()
    val summary by viewModel.consolidatedSummary.collectAsStateWithLifecycle()
    val glMappingsState by viewModel.glMappingsState.collectAsStateWithLifecycle()
    val tbUploadsState by viewModel.tbUploadsState.collectAsStateWithLifecycle()
    val exceptionsState by viewModel.exceptionsState.collectAsStateWithLifecycle()
    val closingPeriodsState by viewModel.closingPeriodsState.collectAsStateWithLifecycle()
    val aiCommentariesState by viewModel.aiCommentariesState.collectAsStateWithLifecycle()

    val selectedEntity by viewModel.selectedEntity.collectAsStateWithLifecycle()
    val includeCompleted by viewModel.includeCompletedProjects.collectAsStateWithLifecycle()
    val scenarioInput by viewModel.scenarioInput.collectAsStateWithLifecycle()
    val scenarioResult by viewModel.scenarioResult.collectAsStateWithLifecycle()
    val lastTbValidation by viewModel.lastTbValidation.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val lastAiPrompt by viewModel.lastAiPrompt.collectAsStateWithLifecycle()
    val actionBanner by viewModel.actionBanner.collectAsStateWithLifecycle()

    val activeTheme = AppThemeMode.safeValueOf(settings.themeId)
    val currency = CurrencyCode.safeValueOf(settings.currencyCode)
    val role = UserRole.safeValueOf(settings.activeRole)

    var selectedTab by rememberSaveable { mutableStateOf(NavTab.EXECUTIVE) }
    var financialsSubTab by rememberSaveable { mutableIntStateOf(0) }
    var portfolioSubTab by rememberSaveable { mutableIntStateOf(0) }
    var simulatorSubTab by rememberSaveable { mutableIntStateOf(0) }
    var showAdminSheet by rememberSaveable { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(actionBanner) {
        val message = actionBanner
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearBanner()
        }
    }

    BackHandler(enabled = selectedTab != NavTab.EXECUTIVE) {
        selectedTab = NavTab.EXECUTIVE
    }

    val navigateDrillDown: (String) -> Unit = { target ->
        when (target.uppercase()) {
            "PORTFOLIO" -> {
                portfolioSubTab = 0
                selectedTab = NavTab.PORTFOLIO
            }
            "SALES" -> {
                portfolioSubTab = 1
                selectedTab = NavTab.PORTFOLIO
            }
            "COLLECTIONS" -> {
                portfolioSubTab = 2
                selectedTab = NavTab.PORTFOLIO
            }
            "TREASURY" -> {
                financialsSubTab = 1
                selectedTab = NavTab.FINANCIALS
            }
            "FINANCIALS", "DATA_CENTRE" -> {
                financialsSubTab = if (target.uppercase() == "DATA_CENTRE") 2 else 0
                selectedTab = NavTab.FINANCIALS
            }
            "SIMULATOR" -> {
                simulatorSubTab = 0
                selectedTab = NavTab.SIMULATOR
            }
            "CLOSING" -> {
                simulatorSubTab = 2
                selectedTab = NavTab.SIMULATOR
            }
            else -> {
                selectedTab = NavTab.PORTFOLIO
            }
        }
    }

    val simulateProject: (String) -> Unit = { projectId ->
        viewModel.updateScenarioInput { it.copy(projectId = projectId) }
        simulatorSubTab = 0
        selectedTab = NavTab.SIMULATOR
    }

    RealEstate360Theme(themeMode = activeTheme) {
        if (showAdminSheet) {
            val allProjects = (projectsState as? UiState.Success)?.data.orEmpty()
            AdminAndReportsSheet(
                userEmail = userEmail,
                settings = settings,
                projects = allProjects,
                summary = summary,
                onSelectTheme = viewModel::setTheme,
                onSelectCurrency = viewModel::setCurrency,
                onSelectScale = viewModel::setDisplayScale,
                onSelectPeriod = viewModel::setActivePeriod,
                onSelectRole = viewModel::setActiveRole,
                onToggleConfidential = viewModel::toggleConfidentialMode,
                onResetSampleData = viewModel::resetSampleData,
                onClearSampleData = viewModel::clearSampleData,
                onExportStatusMessage = { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                },
                onSignOut = {
                    signOut(credentialManager = credentialManager, scope = scope)
                },
                onDismiss = { showAdminSheet = false }
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        title = {
                            Column {
                                Text(
                                    text = "RealEstate 360",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${settings.activePeriod} · ${currency.symbol} · ${role.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = viewModel::toggleConfidentialMode,
                                modifier = Modifier.testTag("toggle_confidential_button")
                            ) {
                                Icon(
                                    imageVector = if (settings.confidentialMode) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (settings.confidentialMode) "Disable Confidentiality Mask" else "Enable Confidentiality Mask",
                                    tint = if (settings.confidentialMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { showAdminSheet = true },
                                modifier = Modifier.testTag("open_admin_sheet_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = "Administration, Themes & MIS Packs",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            NavTab.entries.forEach { tab ->
                                val isSelected = selectedTab == tab
                                NavigationBarItem(
                                    selected = isSelected,
                                    onClick = { selectedTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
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
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(vertical = 12.dp)
                            ) {
                                NavTab.entries.forEach { tab ->
                                    val isSelected = selectedTab == tab
                                    NavigationRailItem(
                                        selected = isSelected,
                                        onClick = { selectedTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (selectedTab) {
                            NavTab.EXECUTIVE -> ExecutiveDashboardScreen(
                                settings = settings,
                                projectsState = projectsState,
                                filteredProjects = filteredProjects,
                                summary = summary,
                                exceptionsState = exceptionsState,
                                selectedEntity = selectedEntity,
                                includeCompleted = includeCompleted,
                                onSelectEntity = viewModel::setEntityFilter,
                                onToggleIncludeCompleted = viewModel::setIncludeCompleted,
                                onNavigateModule = navigateDrillDown,
                                onSimulateProject = simulateProject
                            )

                            NavTab.FINANCIALS -> FinancialsHubScreen(
                                initialSubTab = financialsSubTab,
                                settings = settings,
                                projects = (projectsState as? UiState.Success)?.data.orEmpty(),
                                summary = summary,
                                glMappingsState = glMappingsState,
                                tbUploadsState = tbUploadsState,
                                lastTbValidation = lastTbValidation,
                                onUploadTrialBalance = viewModel::processTrialBalanceCsv,
                                onApproveGlMapping = viewModel::approveGlMapping,
                                onUpdateLiveProjectMetrics = viewModel::updateLiveProjectMetrics
                            )

                            NavTab.PORTFOLIO -> PortfolioHubScreen(
                                initialSubTab = portfolioSubTab,
                                settings = settings,
                                projects = filteredProjects,
                                summary = summary,
                                onSimulateProject = simulateProject
                            )

                            NavTab.SIMULATOR -> SimulatorAndClosingScreen(
                                initialSubTab = simulatorSubTab,
                                settings = settings,
                                projects = (projectsState as? UiState.Success)?.data.orEmpty(),
                                scenarioInput = scenarioInput,
                                scenarioResult = scenarioResult,
                                exceptionsState = exceptionsState,
                                closingPeriodsState = closingPeriodsState,
                                onUpdateScenario = viewModel::updateScenarioInput,
                                onResetScenario = viewModel::resetScenario,
                                onUpdateException = viewModel::updateExceptionStatus,
                                onUpdateClosingWorkflow = viewModel::updateClosingWorkflow
                            )

                            NavTab.AI_ANALYST -> AiAnalystScreen(
                                settings = settings,
                                aiState = aiState,
                                lastPrompt = lastAiPrompt,
                                aiCommentariesState = aiCommentariesState,
                                onAskAi = viewModel::askAiAnalyst,
                                onSaveCommentary = viewModel::saveGeneratedCommentary,
                                onUpdateCommentaryApproval = viewModel::updateCommentaryApproval
                            )
                        }
                    }
                }
            }
        }
    }
}
