package com.example

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.PreferencesManager
import com.example.core.configureAppCheck
import com.example.data.AiDietPlannerService
import com.example.data.ExternalFoodApiClient
import com.example.data.HairHealthRepository
import com.example.data.NutritionRepository
import com.example.data.PlayerRepository
import com.example.data.WorkoutAndAssistantRepository
import com.example.ui.DashboardUiState
import com.example.ui.HairHealthViewModel
import com.example.ui.NutritionViewModel
import com.example.ui.PlayerViewModel
import com.example.ui.WorkoutAndAssistantViewModel
import com.example.ui.components.HudSystemWindow
import com.example.ui.components.SystemNotificationBanner
import com.example.ui.screens.AiNutritionHubScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CalibrationProfileScreen
import com.example.ui.screens.FoodScannerScreen
import com.example.ui.screens.HairRecoveryHubScreen
import com.example.ui.screens.OnboardingWizardScreen
import com.example.ui.screens.PlayerDashboardScreen
import com.example.ui.screens.QuestsLogScreen
import com.example.ui.theme.NutriLevelTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_AI_NUTRITION = "ai_nutrition"
const val ROUTE_FOOD_SCANNER = "food_scanner"
const val ROUTE_HAIR_RECOVERY = "hair_recovery"
const val ROUTE_QUESTS_LOG = "quests_log"
const val ROUTE_PROFILE = "profile"
const val ROUTE_ONBOARDING = "onboarding"

private data class MainNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val MAIN_NAV_ITEMS = listOf(
    MainNavItem(
        route = ROUTE_DASHBOARD,
        label = "HUD",
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_dashboard"
    ),
    MainNavItem(
        route = ROUTE_AI_NUTRITION,
        label = "Nutrition",
        selectedIcon = Icons.Filled.Restaurant,
        unselectedIcon = Icons.Outlined.Restaurant,
        testTag = "nav_ai_nutrition"
    ),
    MainNavItem(
        route = ROUTE_FOOD_SCANNER,
        label = "Scanner",
        selectedIcon = Icons.Filled.QrCodeScanner,
        unselectedIcon = Icons.Outlined.QrCodeScanner,
        testTag = "nav_food_scanner"
    ),
    MainNavItem(
        route = ROUTE_HAIR_RECOVERY,
        label = "Hair Health",
        selectedIcon = Icons.Filled.Spa,
        unselectedIcon = Icons.Outlined.Spa,
        testTag = "nav_hair_recovery"
    ),
    MainNavItem(
        route = ROUTE_QUESTS_LOG,
        label = "Quests",
        selectedIcon = Icons.Filled.Bolt,
        unselectedIcon = Icons.Outlined.Bolt,
        testTag = "nav_quests_log"
    ),
    MainNavItem(
        route = ROUTE_PROFILE,
        label = "Profile",
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person,
        testTag = "nav_profile"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            NutriLevelTheme {
                NutriLevelApp()
            }
        }
    }
}

@Composable
fun NutriLevelApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferencesManager = remember(context) { PreferencesManager(context.applicationContext) }
    val localReducedMotion by preferencesManager.reducedMotionFlow.collectAsStateWithLifecycle(initialValue = false)

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            reducedMotion = localReducedMotion,
            onToggleReducedMotion = { enabled ->
                scope.launch { preferencesManager.setReducedMotion(enabled) }
            },
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = user.uid
        val displayName = user.displayName ?: "Awakened Player"
        key(uid) {
            AuthenticatedShell(
                currentUserId = uid,
                fallbackDisplayName = displayName,
                preferencesManager = preferencesManager,
                onSignOutRequested = {
                    val credentialManager = CredentialManager.create(context)
                    scope.launch {
                        withContext(NonCancellable) {
                            try {
                                credentialManager.clearCredentialState(ClearCredentialStateRequest())
                            } catch (e: Exception) {
                                Log.w("Auth", "Failed to clear credential state: ${e.message}")
                            } finally {
                                Firebase.auth.signOut()
                            }
                        }
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthenticatedShell(
    currentUserId: String,
    fallbackDisplayName: String,
    preferencesManager: PreferencesManager,
    onSignOutRequested: () -> Unit
) {
    val viewModel: PlayerViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                PlayerViewModel(
                    repository = PlayerRepository(db),
                    preferencesManager = preferencesManager,
                    currentUserId = currentUserId,
                    fallbackDisplayName = fallbackDisplayName
                )
            }
        }
    )

    val nutritionViewModel: NutritionViewModel = viewModel(
        key = "nutrition_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                NutritionViewModel(
                    repository = NutritionRepository(db),
                    externalApiClient = ExternalFoodApiClient(),
                    aiPlannerService = AiDietPlannerService(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val hairViewModel: HairHealthViewModel = viewModel(
        key = "hair_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                HairHealthViewModel(
                    repository = HairHealthRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val workoutViewModel: WorkoutAndAssistantViewModel = viewModel(
        key = "workout_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                WorkoutAndAssistantViewModel(
                    repository = WorkoutAndAssistantRepository(db)
                )
            }
        }
    )

    LaunchedEffect(currentUserId) {
        workoutViewModel.bindUser(currentUserId)
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val nutritionBanner by nutritionViewModel.statusMessage.collectAsStateWithLifecycle()
    val hairBanner by hairViewModel.statusMessage.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val nutritionHubState by nutritionViewModel.hubState.collectAsStateWithLifecycle()
    val hairHubState by hairViewModel.hubState.collectAsStateWithLifecycle()
    val workoutUiState by workoutViewModel.uiState.collectAsStateWithLifecycle()
    val searchQuery by nutritionViewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by nutritionViewModel.selectedCategory.collectAsStateWithLifecycle()
    val selectedSource by nutritionViewModel.selectedSource.collectAsStateWithLifecycle()
    val aiPlannerState by nutritionViewModel.aiPlannerState.collectAsStateWithLifecycle()
    val scannerState by nutritionViewModel.scannerState.collectAsStateWithLifecycle()

    val combinedBanner = workoutUiState.statusBanner ?: hairBanner ?: nutritionBanner ?: statusBanner

    LaunchedEffect(combinedBanner) {
        if (combinedBanner != null) {
            delay(3500)
            viewModel.clearBanner()
            nutritionViewModel.clearStatusMessage()
            hairViewModel.clearStatusMessage()
            workoutViewModel.dismissBanners()
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isOnboardingRoute = currentDestination?.route == ROUTE_ONBOARDING

    var requestedOnboardingStep by remember { mutableIntStateOf(1) }

    fun navigateToTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openOnboardingAt(step: Int) {
        requestedOnboardingStep = step.coerceIn(1, 7)
        navController.navigate(ROUTE_ONBOARDING) {
            launchSingleTop = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "NUTRILEVEL AI",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = when {
                                    isOnboardingRoute -> "SYSTEM CALIBRATION • 7-STEP ONBOARDING"
                                    currentDestination?.route == ROUTE_AI_NUTRITION -> "PHASE 3 • AI NUTRITION & 35-NUTRIENT ENGINE"
                                    currentDestination?.route == ROUTE_FOOD_SCANNER -> "PHASE 4 • MULTIMODAL AI FOOD & BARCODE SCANNER"
                                    currentDestination?.route == ROUTE_HAIR_RECOVERY -> "PHASE 5 • HAIR HEALTH, JOURNAL & TREATMENT TRACKER"
                                    currentDestination?.route == ROUTE_QUESTS_LOG -> "PHASES 6-9 • WORKOUTS, QUESTS, AI ASSISTANT & ANALYTICS / GROCERY"
                                    else -> "ALL 9 SYSTEM MODULES LIVE • PERSONALIZED HEALTH HUD"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            },
            bottomBar = {
                if (!useRail && !isOnboardingRoute) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        MAIN_NAV_ITEMS.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag(item.testTag)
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
                if (useRail && !isOnboardingRoute) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        MAIN_NAV_ITEMS.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    SystemNotificationBanner(
                        message = combinedBanner,
                        onDismiss = {
                            viewModel.clearBanner()
                            nutritionViewModel.clearStatusMessage()
                            hairViewModel.clearStatusMessage()
                            workoutViewModel.dismissBanners()
                        }
                    )

                    when (val state = uiState) {
                        DashboardUiState.Loading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(
                                         color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "SYNCHRONIZING PLAYER HUD...",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        is DashboardUiState.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                HudSystemWindow(
                                    title = "System Sync Error",
                                    accentColor = MaterialTheme.colorScheme.error
                                ) {
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Button(
                                        onClick = { viewModel.retryInitialization() },
                                        modifier = Modifier.testTag("retry_sync_button")
                                    ) {
                                        Text("RETRY SYNC")
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    OutlinedButton(
                                        onClick = onSignOutRequested,
                                        modifier = Modifier.testTag("error_sign_out_button")
                                    ) {
                                        Text("SIGN OUT")
                                    }
                                }
                            }
                        }

                        is DashboardUiState.Ready -> {
                            NavHost(
                                navController = navController,
                                startDestination = ROUTE_DASHBOARD,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                composable(ROUTE_DASHBOARD) {
                                    PlayerDashboardScreen(
                                        fullProfile = state.fullProfile,
                                        levelInfo = state.levelInfo,
                                        todayCheckin = state.todayCheckin,
                                        reducedMotion = state.reducedMotion,
                                        onOpenOnboarding = { step -> openOnboardingAt(step) },
                                        onOpenAiNutrition = { navigateToTopLevel(ROUTE_AI_NUTRITION) },
                                        onOpenHairRecovery = { navigateToTopLevel(ROUTE_HAIR_RECOVERY) },
                                        onOpenWorkoutsAndAssistant = { navigateToTopLevel(ROUTE_QUESTS_LOG) },
                                        onLogWater = { deltaMl ->
                                            viewModel.logWater(deltaMl, state.profile.targetWaterMl)
                                        },
                                        onCompleteReadiness = { sleep, energy ->
                                            viewModel.completeReadinessQuest(sleep, energy)
                                        },
                                        onCompleteHairCheck = {
                                            viewModel.completeHairProtocolCheck()
                                        }
                                    )
                                }

                                composable(ROUTE_AI_NUTRITION) {
                                    AiNutritionHubScreen(
                                        fullProfile = state.fullProfile,
                                        hubState = nutritionHubState,
                                        searchQuery = searchQuery,
                                        selectedCategory = selectedCategory,
                                        selectedSource = selectedSource,
                                        aiPlannerState = aiPlannerState,
                                        nutritionViewModel = nutritionViewModel
                                    )
                                }

                                composable(ROUTE_FOOD_SCANNER) {
                                    FoodScannerScreen(
                                        fullProfile = state.fullProfile,
                                        hubState = nutritionHubState,
                                        scannerState = scannerState,
                                        searchQuery = searchQuery,
                                        nutritionViewModel = nutritionViewModel,
                                        onNavigateToNutritionDashboard = {
                                            navigateToTopLevel(ROUTE_AI_NUTRITION)
                                        }
                                    )
                                }

                                composable(ROUTE_HAIR_RECOVERY) {
                                    HairRecoveryHubScreen(
                                        fullProfile = state.fullProfile,
                                        hairHubState = hairHubState,
                                        nutritionHubState = nutritionHubState,
                                        hairViewModel = hairViewModel,
                                        nutritionViewModel = nutritionViewModel
                                    )
                                }

                                composable(ROUTE_QUESTS_LOG) {
                                    val readyHair = hairHubState as? com.example.ui.HairHubUiState.Ready
                                    val activePlan = (aiPlannerState as? com.example.ui.AiPlannerUiState.Ready)?.plan
                                    QuestsLogScreen(
                                        fullProfile = state.fullProfile,
                                        levelInfo = state.levelInfo,
                                        todayCheckin = state.todayCheckin,
                                        xpEvents = state.xpEvents,
                                        todayEntries = nutritionHubState.todayEntries,
                                        todayAggregated = nutritionHubState.todayAggregated,
                                        sevenDayLogsByDate = nutritionHubState.sevenDayLogsByDate,
                                        hairJournalEntries = readyHair?.journalEntries.orEmpty(),
                                        hairTreatments = readyHair?.treatments.orEmpty(),
                                        workoutUiState = workoutUiState,
                                        workoutViewModel = workoutViewModel,
                                        activeDietPlan = activePlan,
                                        reducedMotion = state.reducedMotion
                                    )
                                }

                                composable(ROUTE_PROFILE) {
                                    CalibrationProfileScreen(
                                        fullProfile = state.fullProfile,
                                        reducedMotion = state.reducedMotion,
                                        onLaunchOnboardingStep = { step -> openOnboardingAt(step) },
                                        onToggleReducedMotion = { enabled ->
                                            viewModel.toggleReducedMotion(enabled)
                                        },
                                        onSignOut = onSignOutRequested
                                    )
                                }

                                composable(ROUTE_ONBOARDING) {
                                    OnboardingWizardScreen(
                                        fullProfile = state.fullProfile,
                                        initialStep = requestedOnboardingStep,
                                        reducedMotion = state.reducedMotion,
                                        isSaving = isSaving,
                                        onSubmitOnboarding = { submission ->
                                            viewModel.saveOnboarding(
                                                existingProfile = state.profile,
                                                submission = submission,
                                                onComplete = {
                                                    if (!navController.popBackStack(ROUTE_DASHBOARD, inclusive = false)) {
                                                        navigateToTopLevel(ROUTE_DASHBOARD)
                                                    }
                                                }
                                            )
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
