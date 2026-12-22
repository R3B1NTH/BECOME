package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.configureAppCheck
import com.example.data.BecomeRepository
import com.example.data.PreferencesStore
import com.example.notifications.BecomeNotificationHelper
import com.example.ui.BecomeViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.screens.*
import com.example.ui.theme.BecomeTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private data class NavTab(val label: String, val iconSelected: ImageVector, val iconUnselected: ImageVector)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)
        BecomeNotificationHelper.ensureChannels(this)
        enableEdgeToEdge()

        val preferencesStore = PreferencesStore(applicationContext)

        setContent {
            val prefs by preferencesStore.state.collectAsStateWithLifecycle(
                initialValue = com.example.data.LocalPrefsState()
            )
            BecomeTheme(themeMode = prefs.themeMode) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    BecomeAppRoot(preferencesStore = preferencesStore)
                }
            }
        }
    }
}

@Composable
private fun BecomeAppRoot(preferencesStore: PreferencesStore) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            val context = LocalContext.current
            val vm: BecomeViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val db = FirebaseFirestore.getInstance(
                            context.applicationContext.getString(R.string.firestore_database_id)
                        )
                        BecomeViewModel(
                            appContext = context.applicationContext,
                            repository = BecomeRepository(db),
                            preferencesStore = preferencesStore
                        )
                    }
                }
            )
            BecomeMainShell(viewModel = vm)
        }
    }
}

@Composable
private fun BecomeMainShell(viewModel: BecomeViewModel) {
    val tabs = remember {
        listOf(
            NavTab("Home", Icons.Filled.Home, Icons.Outlined.Home),
            NavTab("Growth", Icons.Filled.Flag, Icons.Outlined.Flag),
            NavTab("Wellness", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
            NavTab("Planner", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
            NavTab("More", Icons.Filled.GridView, Icons.Outlined.GridView)
        )
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var activeModule by remember { mutableStateOf<String?>(null) }
    var showOnboarding by remember { mutableStateOf(false) }

    val toast by viewModel.toastMessage.collectAsStateWithLifecycle()
    val dataError by viewModel.dataError.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toast) {
        toast?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearToast()
        }
    }
    LaunchedEffect(dataError) {
        dataError?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearDataError()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (activeModule == null) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    tabs.forEachIndexed { idx, tab ->
                        val selected = selectedTab == idx
                        NavigationBarItem(
                            selected = selected,
                            onClick = { selectedTab = idx },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.iconSelected else tab.iconUnselected,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.testTag("nav_tab_${tab.label.lowercase()}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (activeModule) {
                "CYBER" -> CybersecurityHqScreen(viewModel) { activeModule = null }
                "COACH" -> BecomeCoachScreen(viewModel) { activeModule = null }
                "SPIRIT" -> SpiritualityScreen(viewModel) { activeModule = null }
                "FAMILY" -> FamilyRelationshipsScreen(viewModel) { activeModule = null }
                "JOURNAL" -> PrivateJournalScreen(viewModel) { activeModule = null }
                "ANALYTICS" -> AnalyticsAndReviewScreen(viewModel) { activeModule = null }
                "NOTIFICATIONS" -> NotificationsScreen(viewModel) { activeModule = null }
                "SETTINGS" -> SettingsScreen(viewModel) { activeModule = null }
                else -> when (selectedTab) {
                    0 -> HomeDashboardScreen(
                        viewModel = viewModel,
                        onNavigateTab = { selectedTab = it },
                        onOpenModule = { activeModule = it },
                        onOpenOnboarding = { showOnboarding = true }
                    )
                    1 -> GoalsAndHabitsScreen(viewModel)
                    2 -> WellnessAndFinanceScreen(viewModel)
                    3 -> PlannerAndFocusScreen(viewModel)
                    else -> MoreHubScreen(viewModel) { activeModule = it }
                }
            }
        }
    }

    if (showOnboarding) {
        OnboardingDialog(viewModel) { showOnboarding = false }
    }
}
