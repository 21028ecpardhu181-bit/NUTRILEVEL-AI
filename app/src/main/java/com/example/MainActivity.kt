package com.example

import android.content.Intent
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
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import com.example.ui.icons.FitnessCenter
import com.example.ui.icons.QrCodeScanner
import com.example.ui.icons.Restaurant
import com.example.ui.icons.Spa
import com.example.ui.icons.outlined.FitnessCenter
import com.example.ui.icons.outlined.NotificationsNone
import com.example.ui.icons.outlined.QrCodeScanner
import com.example.ui.icons.outlined.Restaurant
import com.example.ui.icons.outlined.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.screens.NutritionSectionTab
import com.example.ui.screens.OnboardingWizardScreen
import com.example.ui.screens.PlayerDashboardScreen
import com.example.ui.screens.QuestsLogScreen
import com.example.ui.screens.RemindersSettingsDialog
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
    val testTag: String,
    val questsSubTab: Int? = null
)

// Mobile: 5-item bottom navigation bar (Home, Nutrition, Activity, Hair, Profile)
private val MOBILE_NAV_ITEMS = listOf(
    MainNavItem(
        route = ROUTE_DASHBOARD,
        label = "Home",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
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
        route = ROUTE_QUESTS_LOG,
        label = "Activity",
        selectedIcon = Icons.Filled.FitnessCenter,
        unselectedIcon = Icons.Outlined.FitnessCenter,
        testTag = "nav_quests_log",
        questsSubTab = 0
    ),
    MainNavItem(
        route = ROUTE_HAIR_RECOVERY,
        label = "Hair",
        selectedIcon = Icons.Filled.Spa,
        unselectedIcon = Icons.Outlined.Spa,
        testTag = "nav_hair_recovery"
    ),
    MainNavItem(
        route = ROUTE_PROFILE,
        label = "Profile",
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person,
        testTag = "nav_profile"
    )
)

// Desktop / Tablet: 6-item clean left sidebar
private val DESKTOP_SIDEBAR_ITEMS = listOf(
    MainNavItem(
        route = ROUTE_DASHBOARD,
        label = "Home",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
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
        label = "Food Scanner",
        selectedIcon = Icons.Filled.QrCodeScanner,
        unselectedIcon = Icons.Outlined.QrCodeScanner,
        testTag = "nav_food_scanner"
    ),
    MainNavItem(
        route = ROUTE_QUESTS_LOG,
        label = "Activity",
        selectedIcon = Icons.Filled.FitnessCenter,
        unselectedIcon = Icons.Outlined.FitnessCenter,
        testTag = "nav_quests_log",
        questsSubTab = 0
    ),
    MainNavItem(
        route = ROUTE_HAIR_RECOVERY,
        label = "Hair Health",
        selectedIcon = Icons.Filled.Spa,
        unselectedIcon = Icons.Outlined.Spa,
        testTag = "nav_hair_recovery"
    ),
    MainNavItem(
        route = ROUTE_PROFILE,
        label = "Settings",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_profile"
    )
)

class MainActivity : ComponentActivity() {
    private var pendingDeepLinkRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)
        com.example.core.HealthReminderNotificationHelper.ensureChannelRegistered(this)
        pendingDeepLinkRoute = intent?.getStringExtra(com.example.core.DailyReminderScheduler.EXTRA_NAV_ROUTE)

        enableEdgeToEdge()
        setContent {
            NutriLevelTheme {
                NutriLevelApp(
                    pendingDeepLinkRoute = pendingDeepLinkRoute,
                    onConsumeDeepLinkRoute = { pendingDeepLinkRoute = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val route = intent.getStringExtra(com.example.core.DailyReminderScheduler.EXTRA_NAV_ROUTE)
        if (!route.isNullOrBlank()) {
            pendingDeepLinkRoute = route
        }
    }
}

@Composable
fun NutriLevelApp(
    pendingDeepLinkRoute: String? = null,
    onConsumeDeepLinkRoute: () -> Unit = {}
) {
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
        val displayName = user.displayName ?: "Member"
        key(uid) {
            AuthenticatedShell(
                currentUserId = uid,
                fallbackDisplayName = displayName,
                preferencesManager = preferencesManager,
                pendingDeepLinkRoute = pendingDeepLinkRoute,
                onConsumeDeepLinkRoute = onConsumeDeepLinkRoute,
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
    pendingDeepLinkRoute: String? = null,
    onConsumeDeepLinkRoute: () -> Unit = {},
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
                    preferencesManager = preferencesManager,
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
    val scannerState by nutritionViewModel.scannerState.collectAsStateWithLifecycle()
    val exerciseOverrides by preferencesManager.exerciseOverridesFlow.collectAsStateWithLifecycle(initialValue = emptyMap())
    val exactReminderSchedule by preferencesManager.exactReminderScheduleFlow.collectAsStateWithLifecycle(
        initialValue = com.example.core.ExactReminderSchedule()
    )
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
    val appContext = androidx.compose.ui.platform.LocalContext.current

    val activeHairTreatmentNames = remember(hairHubState) {
        val readyHair = hairHubState as? com.example.ui.HairHubUiState.Ready
        readyHair?.treatments.orEmpty().map { it.productName }.filter { it.isNotBlank() }
    }

    LaunchedEffect(workoutUiState.notificationPrefs, exactReminderSchedule, activeHairTreatmentNames) {
        val treatmentsSummary = activeHairTreatmentNames.take(3).joinToString(", ")
        val syncedSchedule = if (treatmentsSummary.isNotBlank()) {
            exactReminderSchedule.copy(activeHairTreatmentsSummary = treatmentsSummary)
        } else {
            exactReminderSchedule
        }
        preferencesManager.syncReminderRuntimeCache(
            masterEnabled = workoutUiState.notificationPrefs.masterRemindersEnabled,
            mealEnabled = workoutUiState.notificationPrefs.mealRemindersEnabled,
            workoutEnabled = workoutUiState.notificationPrefs.workoutRemindersEnabled,
            treatmentEnabled = workoutUiState.notificationPrefs.treatmentRemindersEnabled,
            hydrationEnabled = workoutUiState.notificationPrefs.hydrationRemindersEnabled,
            activeTreatmentsSummary = syncedSchedule.activeHairTreatmentsSummary
        )
        com.example.core.DailyReminderScheduler.scheduleAll(
            context = appContext,
            prefs = workoutUiState.notificationPrefs,
            schedule = syncedSchedule
        )
    }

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
    var requestedNutritionTab by remember { mutableStateOf(NutritionSectionTab.DIET_PLAN) }
    var showRemindersDialog by remember { mutableStateOf(false) }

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

    LaunchedEffect(pendingDeepLinkRoute, uiState) {
        val target = pendingDeepLinkRoute
        if (!target.isNullOrBlank() && uiState is DashboardUiState.Ready) {
            when (target) {
                ROUTE_AI_NUTRITION -> {
                    requestedNutritionTab = NutritionSectionTab.DIET_PLAN
                    navigateToTopLevel(ROUTE_AI_NUTRITION)
                }
                ROUTE_QUESTS_LOG -> {
                    workoutViewModel.selectTab(0)
                    navigateToTopLevel(ROUTE_QUESTS_LOG)
                }
                ROUTE_HAIR_RECOVERY -> navigateToTopLevel(ROUTE_HAIR_RECOVERY)
                ROUTE_DASHBOARD -> navigateToTopLevel(ROUTE_DASHBOARD)
            }
            onConsumeDeepLinkRoute()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Column {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "NutriLevel",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = when {
                                        isOnboardingRoute -> "  •  Profile Setup"
                                        currentDestination?.route == ROUTE_AI_NUTRITION -> "  •  Nutrition"
                                        currentDestination?.route == ROUTE_FOOD_SCANNER -> "  •  Food Scanner"
                                        currentDestination?.route == ROUTE_HAIR_RECOVERY -> "  •  Hair Health"
                                        currentDestination?.route == ROUTE_QUESTS_LOG -> "  •  Activity"
                                        currentDestination?.route == ROUTE_PROFILE -> "  •  Profile & Settings"
                                        else -> ""
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        actions = {
                            if (!isOnboardingRoute) {
                                IconButton(
                                    onClick = { showRemindersDialog = true },
                                    modifier = Modifier.testTag("top_bar_reminders_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.NotificationsNone,
                                        contentDescription = "Daily Push Reminders",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (!useRail && !isOnboardingRoute) {
                                IconButton(
                                    onClick = { navigateToTopLevel(ROUTE_FOOD_SCANNER) },
                                    modifier = Modifier.testTag("nav_food_scanner")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.QrCodeScanner,
                                        contentDescription = "Scan Food",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                    )
                }
            },
            bottomBar = {
                if (!useRail && !isOnboardingRoute) {
                    Column {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                        )
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            MOBILE_NAV_ITEMS.forEach { item ->
                                val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (item.route == ROUTE_AI_NUTRITION) {
                                            requestedNutritionTab = NutritionSectionTab.DIET_PLAN
                                        }
                                        item.questsSubTab?.let { workoutViewModel.selectTab(it) }
                                        navigateToTopLevel(item.route)
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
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
                        Spacer(modifier = Modifier.height(8.dp))
                        DESKTOP_SIDEBAR_ITEMS.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (item.route == ROUTE_AI_NUTRITION) {
                                        requestedNutritionTab = NutritionSectionTab.DIET_PLAN
                                    }
                                    item.questsSubTab?.let { workoutViewModel.selectTab(it) }
                                    navigateToTopLevel(item.route)
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                    VerticalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                    )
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
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "Loading your health dashboard...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                    title = "Unable to Load Data",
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
                                        Text("Try Again")
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    OutlinedButton(
                                        onClick = onSignOutRequested,
                                        modifier = Modifier.testTag("error_sign_out_button")
                                    ) {
                                        Text("Sign Out")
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
                                    val todayWorkouts = remember(workoutUiState.workoutLogs, state.todayCheckin.dateKey) {
                                        workoutUiState.workoutLogs.filter { it.dateKey == state.todayCheckin.dateKey }
                                    }
                                    PlayerDashboardScreen(
                                        fullProfile = state.fullProfile,
                                        levelInfo = state.levelInfo,
                                        todayCheckin = state.todayCheckin,
                                        reducedMotion = state.reducedMotion,
                                        onOpenOnboarding = { step -> openOnboardingAt(step) },
                                        onOpenAiNutrition = {
                                            requestedNutritionTab = NutritionSectionTab.FOOD_LOG
                                            navigateToTopLevel(ROUTE_AI_NUTRITION)
                                        },
                                        onOpenHairRecovery = { navigateToTopLevel(ROUTE_HAIR_RECOVERY) },
                                        onOpenWorkoutsAndAssistant = {
                                            workoutViewModel.selectTab(3)
                                            navigateToTopLevel(ROUTE_QUESTS_LOG)
                                        },
                                        onLogWater = { deltaMl ->
                                            viewModel.logWater(deltaMl, state.profile.targetWaterMl)
                                        },
                                        onCompleteReadiness = { sleep, energy ->
                                            viewModel.completeReadinessQuest(sleep, energy)
                                        },
                                        onCompleteHairCheck = {
                                            viewModel.completeHairProtocolCheck()
                                        },
                                        todayAggregated = nutritionHubState.todayAggregated,
                                        todayEntries = nutritionHubState.todayEntries,
                                        sevenDayLogsByDate = nutritionHubState.sevenDayLogsByDate,
                                        todayWorkouts = todayWorkouts,
                                        onOpenFoodScanner = { navigateToTopLevel(ROUTE_FOOD_SCANNER) },
                                        onOpenProgress = {
                                            requestedNutritionTab = NutritionSectionTab.SUMMARY
                                            navigateToTopLevel(ROUTE_AI_NUTRITION)
                                        },
                                        onOpenNotifications = { showRemindersDialog = true },
                                        onOpenProfile = { navigateToTopLevel(ROUTE_PROFILE) }
                                    )
                                }

                                composable(ROUTE_AI_NUTRITION) {
                                    val readyHair = hairHubState as? com.example.ui.HairHubUiState.Ready
                                    AiNutritionHubScreen(
                                        fullProfile = state.fullProfile,
                                        hubState = nutritionHubState,
                                        searchQuery = searchQuery,
                                        selectedCategory = selectedCategory,
                                        selectedSource = selectedSource,
                                        nutritionViewModel = nutritionViewModel,
                                        workoutUiState = workoutUiState,
                                        workoutViewModel = workoutViewModel,
                                        todayCheckin = state.todayCheckin,
                                        hairJournalEntries = readyHair?.journalEntries.orEmpty(),
                                        hairTreatments = readyHair?.treatments.orEmpty(),
                                        initialTab = requestedNutritionTab,
                                        onOpenFoodScanner = { navigateToTopLevel(ROUTE_FOOD_SCANNER) },
                                        onUpdateNutritionTargets = { cal, prot, fat, carbs, fib, budget ->
                                            viewModel.updateCustomNutritionTargets(cal, prot, fat, carbs, fib, budget)
                                        }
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
                                            requestedNutritionTab = NutritionSectionTab.FOOD_LOG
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
                                        nutritionViewModel = nutritionViewModel,
                                        workoutUiState = workoutUiState,
                                        workoutViewModel = workoutViewModel,
                                        todayCheckin = state.todayCheckin
                                    )
                                }

                                composable(ROUTE_QUESTS_LOG) {
                                    QuestsLogScreen(
                                        fullProfile = state.fullProfile,
                                        workoutUiState = workoutUiState,
                                        workoutViewModel = workoutViewModel,
                                        exerciseOverrides = exerciseOverrides,
                                        onSaveExerciseOverride = { exId, weight, reps ->
                                            coroutineScope.launch {
                                                preferencesManager.setExerciseTargetOverride(exId, weight, reps)
                                            }
                                            workoutViewModel.postNotificationFeedback(
                                                "Updated target weight & reps",
                                                isError = false
                                            )
                                        }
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
                                        onSignOut = onSignOutRequested,
                                        levelInfo = state.levelInfo,
                                        onOpenNotifications = { showRemindersDialog = true },
                                        onUpdateNutritionTargets = { cal, prot, fat, carbs, fib, budget ->
                                            viewModel.updateCustomNutritionTargets(cal, prot, fat, carbs, fib, budget)
                                        }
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

        if (showRemindersDialog) {
            RemindersSettingsDialog(
                preferences = workoutUiState.notificationPrefs,
                exactSchedule = exactReminderSchedule,
                activeHairTreatments = activeHairTreatmentNames,
                onDismiss = { showRemindersDialog = false },
                onSave = { updated ->
                    workoutViewModel.updateNotificationPreferences(updated)
                    showRemindersDialog = false
                },
                onSaveExactSchedule = { schedule ->
                    coroutineScope.launch {
                        preferencesManager.saveExactReminderSchedule(schedule)
                    }
                },
                onFeedbackMessage = { msg, isErr ->
                    workoutViewModel.postNotificationFeedback(msg, isError = isErr)
                }
            )
        }
    }
}
