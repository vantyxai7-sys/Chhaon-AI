package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.PreferencesManager
import com.example.core.authStateFlow
import com.example.core.configureAppCheck
import com.example.core.localizedStrings
import com.example.core.signOut
import com.example.data.local.ChhaonDatabase
import com.example.data.remote.ChhaonRepository
import com.example.domain.ShadeReport
import com.example.domain.TreePassport
import com.example.domain.UiState
import com.example.ui.screens.ActivityScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CopilotScreen
import com.example.ui.screens.CreateProjectScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.LearningCentreScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RegisterTreeScreen
import com.example.ui.screens.ReportDetailDialog
import com.example.ui.screens.ReportShadeGapScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TreeGuideScreen
import com.example.ui.screens.TreePassportScreen
import com.example.ui.theme.ChhaonTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.ChhaonViewModel
import com.example.ui.viewmodel.CopilotViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // App Check MUST run with launch intent before Compose UI, ViewModels, or Firebase operations.
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            ChhaonRootApp()
        }
    }
}

private enum class MainTab {
    HOME, EXPLORE, ACTIVITY, PROFILE
}

private sealed interface SubScreen {
    data object None : SubScreen
    data object ReportForm : SubScreen
    data object TreeForm : SubScreen
    data object ProjectForm : SubScreen
    data class TreePassportDetail(val tree: TreePassport) : SubScreen
    data object Copilot : SubScreen
    data object TreeGuide : SubScreen
    data object Insights : SubScreen
    data object Learning : SubScreen
    data object Notifications : SubScreen
    data object Settings : SubScreen
}

@Composable
private fun ChhaonRootApp() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val context = LocalContext.current
    val prefsManager = remember(context) { PreferencesManager(context.applicationContext) }
    val globalPrefs by prefsManager.preferences.collectAsStateWithLifecycle(
        initialValue = com.example.core.UserPreferences()
    )

    ChhaonTheme(themeMode = globalPrefs.themeMode) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            val user = currentUser
            if (user == null) {
                AuthScreen(onAuthSuccess = {})
            } else {
                key(user.uid) {
                    val displayName = user.displayName?.takeIf { it.isNotBlank() }
                        ?: user.email?.substringBefore("@")
                        ?: "Community Member"
                    ChhaonAuthenticatedShell(
                        currentUserId = user.uid,
                        userDisplayName = displayName
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChhaonAuthenticatedShell(
    currentUserId: String,
    userDisplayName: String
) {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val chhaonVm: ChhaonViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val dbId = app.getString(R.string.firestore_database_id)
                val firestore = FirebaseFirestore.getInstance(dbId)
                val room = ChhaonDatabase.getInstance(app)
                ChhaonViewModel(
                    repository = ChhaonRepository(firestore),
                    draftDao = room.draftDao(),
                    prefsManager = PreferencesManager(app),
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName
                )
            }
        }
    )

    val copilotVm: CopilotViewModel = viewModel(
        key = "copilot_$currentUserId",
        factory = viewModelFactory {
            initializer { CopilotViewModel() }
        }
    )

    val prefs by chhaonVm.preferences.collectAsStateWithLifecycle()
    val strings = remember(prefs.languageCode) { localizedStrings(prefs.languageCode) }
    val myReportsState by chhaonVm.myReports.collectAsStateWithLifecycle()
    val publicReportsState by chhaonVm.publicReports.collectAsStateWithLifecycle()
    val myTreesState by chhaonVm.myTrees.collectAsStateWithLifecycle()
    val publicTreesState by chhaonVm.publicTrees.collectAsStateWithLifecycle()
    val projectsState by chhaonVm.projects.collectAsStateWithLifecycle()
    val membershipsState by chhaonVm.memberships.collectAsStateWithLifecycle()
    val savedItemsState by chhaonVm.savedItems.collectAsStateWithLifecycle()
    val notificationsState by chhaonVm.notifications.collectAsStateWithLifecycle()
    val offlineDrafts by chhaonVm.offlineDrafts.collectAsStateWithLifecycle()
    val careLogsState by chhaonVm.selectedTreeLogs.collectAsStateWithLifecycle()
    val feedback by chhaonVm.feedback.collectAsStateWithLifecycle()
    val isBusy by chhaonVm.isBusy.collectAsStateWithLifecycle()

    val copilotMessages by copilotVm.messages.collectAsStateWithLifecycle()
    val copilotStatus by copilotVm.status.collectAsStateWithLifecycle()
    val copilotMode by copilotVm.selectedMode.collectAsStateWithLifecycle()
    val copilotSearchGrounding by copilotVm.useSearchGrounding.collectAsStateWithLifecycle()
    val copilotMapsGrounding by copilotVm.useMapsGrounding.collectAsStateWithLifecycle()
    val copilotVoiceState by copilotVm.voiceState.collectAsStateWithLifecycle()

    val joinedProjectIds = remember(membershipsState) {
        ((membershipsState as? UiState.Success)?.data.orEmpty()).map { it.projectId }.toSet()
    }

    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var activityTab by remember { mutableIntStateOf(0) }
    var subScreen by remember { mutableStateOf<SubScreen>(SubScreen.None) }
    var showAddSheet by remember { mutableStateOf(false) }
    var activeReportDialog by remember { mutableStateOf<ShadeReport?>(null) }
    var copilotInitialPrompt by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it.message)
            chhaonVm.clearFeedback()
        }
    }

    // Contextual Add Bottom Sheet
    if (showAddSheet) {
        ModalBottomSheet(onDismissRequest = { showAddSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Take Environmental Action",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                AddActionOption(Icons.Rounded.ReportProblem, strings.reportShadeGap, "Map heat-exposed spots with deterministic scoring") {
                    showAddSheet = false
                    subScreen = SubScreen.ReportForm
                }
                AddActionOption(Icons.Rounded.Park, strings.registerTree, "Create a digital passport & track watering logs") {
                    showAddSheet = false
                    subScreen = SubScreen.TreeForm
                }
                AddActionOption(Icons.Rounded.Groups, strings.startProject, "Coordinate volunteers for a neighborhood drive") {
                    showAddSheet = false
                    subScreen = SubScreen.ProjectForm
                }
                AddActionOption(Icons.Rounded.AutoAwesome, strings.askCopilot, "Get native species tips & draft request letters") {
                    showAddSheet = false
                    subScreen = SubScreen.Copilot
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Report Detail Dialog
    activeReportDialog?.let { report ->
        ReportDetailDialog(
            report = report,
            currentUserId = currentUserId,
            onDismiss = { activeReportDialog = null },
            onDelete = { id ->
                chhaonVm.deleteReport(id) { activeReportDialog = null }
            },
            onDraftLetterWithCopilot = { prompt ->
                activeReportDialog = null
                copilotInitialPrompt = prompt
                subScreen = SubScreen.Copilot
            }
        )
    }

    // Sub-screens overlay full-screen with proper BackHandler
    when (val screen = subScreen) {
        is SubScreen.ReportForm -> {
            ReportShadeGapScreen(
                preferences = prefs,
                isBusy = isBusy,
                onBack = { subScreen = SubScreen.None },
                onSubmit = { title, desc, cat, loc, city, cc, lat, lng, exp, sun, shade, water, vis ->
                    chhaonVm.submitReport(
                        title, desc, cat, loc, city, cc, lat, lng, exp, sun, shade, water, vis
                    ) {
                        subScreen = SubScreen.None
                        activeTab = MainTab.ACTIVITY
                        activityTab = 0
                    }
                },
                onSaveDraft = { title, desc, cat, loc, city, cc, lat, lng, exp, sun, shade, water, vis, photo ->
                    chhaonVm.saveOfflineDraft(
                        title, desc, cat, loc, city, cc, lat, lng, exp, sun, shade, water, vis, photo
                    ) {
                        subScreen = SubScreen.None
                        activeTab = MainTab.ACTIVITY
                        activityTab = 3
                    }
                }
            )
            return
        }
        is SubScreen.TreeForm -> {
            RegisterTreeScreen(
                preferences = prefs,
                isBusy = isBusy,
                onBack = { subScreen = SubScreen.None },
                onSubmit = { spId, common, sci, loc, city, cc, lat, lng, h, c, health, notes, vis ->
                    chhaonVm.registerTree(spId, common, sci, loc, city, cc, lat, lng, h, c, health, notes, vis) {
                        subScreen = SubScreen.None
                        activeTab = MainTab.ACTIVITY
                        activityTab = 1
                    }
                }
            )
            return
        }
        is SubScreen.ProjectForm -> {
            CreateProjectScreen(
                preferences = prefs,
                isBusy = isBusy,
                onBack = { subScreen = SubScreen.None },
                onSubmit = { name, org, city, cc, desc, maint, lat, lng, target, date ->
                    chhaonVm.createProject(name, org, city, cc, desc, maint, lat, lng, target, date) {
                        subScreen = SubScreen.None
                        activeTab = MainTab.ACTIVITY
                        activityTab = 2
                    }
                }
            )
            return
        }
        is SubScreen.TreePassportDetail -> {
            val latestTree = ((myTreesState as? UiState.Success)?.data.orEmpty() +
                (publicTreesState as? UiState.Success)?.data.orEmpty())
                .firstOrNull { it.id == screen.tree.id } ?: screen.tree
            TreePassportScreen(
                tree = latestTree,
                currentUserId = currentUserId,
                unitSystem = prefs.unitSystem,
                careLogsState = careLogsState,
                isBusy = isBusy,
                onLoadLogs = { chhaonVm.loadCareLogsForTree(it) },
                onAddCareLog = { action, health, note, done ->
                    chhaonVm.addCareLog(latestTree, action, health, note, done)
                },
                onDeleteTree = { id ->
                    chhaonVm.deleteTree(id) { subScreen = SubScreen.None }
                },
                onBack = { subScreen = SubScreen.None }
            )
            return
        }
        is SubScreen.Copilot -> {
            CopilotScreen(
                cityLabel = "${prefs.city}, ${prefs.countryCode}",
                messages = copilotMessages,
                status = copilotStatus,
                selectedMode = copilotMode,
                useSearchGrounding = copilotSearchGrounding,
                useMapsGrounding = copilotMapsGrounding,
                voiceState = copilotVoiceState,
                initialPrompt = copilotInitialPrompt,
                onClearInitialPrompt = { copilotInitialPrompt = null },
                onSelectMode = { copilotVm.setMode(it) },
                onToggleSearchGrounding = { copilotVm.toggleSearchGrounding() },
                onToggleMapsGrounding = { copilotVm.toggleMapsGrounding() },
                onSendMessage = {
                    copilotVm.sendMessage(
                        userPrompt = it,
                        cityName = prefs.city,
                        countryCode = prefs.countryCode,
                        languageCode = prefs.languageCode
                    )
                },
                onStartVoice = {
                    copilotVm.startVoiceConversation(
                        cityLabel = "${prefs.city}, ${prefs.countryCode}",
                        languageCode = prefs.languageCode
                    )
                },
                onStopVoice = { copilotVm.stopVoiceConversation() },
                onDismissVoiceError = { copilotVm.dismissVoiceError() },
                onReset = { copilotVm.resetConversation() },
                onDismissError = { copilotVm.clearError() },
                onBack = { subScreen = SubScreen.None }
            )
            return
        }
        is SubScreen.TreeGuide -> {
            TreeGuideScreen(
                strings = strings,
                savedItemsState = savedItemsState,
                onToggleSave = { type, id, title, sub, saved ->
                    chhaonVm.toggleSaveItem(type, id, title, sub, saved)
                },
                onBack = { subScreen = SubScreen.None }
            )
            return
        }
        is SubScreen.Insights -> {
            InsightsScreen(
                strings = strings,
                reportsState = publicReportsState,
                treesState = publicTreesState,
                onBack = { subScreen = SubScreen.None }
            )
            return
        }
        is SubScreen.Learning -> {
            LearningCentreScreen(strings = strings, onBack = { subScreen = SubScreen.None })
            return
        }
        is SubScreen.Notifications -> {
            NotificationsScreen(
                notificationsState = notificationsState,
                onMarkRead = { chhaonVm.markNotificationRead(it) },
                onBack = { subScreen = SubScreen.None }
            )
            return
        }
        is SubScreen.Settings -> {
            SettingsScreen(
                preferences = prefs,
                strings = strings,
                onSelectTheme = { mode: ThemeMode -> chhaonVm.setThemeMode(mode) },
                onSelectLanguage = { chhaonVm.setLanguage(it) },
                onSelectUnit = { chhaonVm.setUnitSystem(it) },
                onSelectCity = { cc, city -> chhaonVm.setCity(cc, city) },
                onBack = { subScreen = SubScreen.None }
            )
            return
        }
        SubScreen.None -> Unit
    }

    // Main Adaptive Navigation Shell (NavigationBar on Compact, NavigationRail on Medium/Expanded)
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.statusBars,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
                        NavigationBarItem(
                            selected = activeTab == MainTab.HOME,
                            onClick = { activeTab = MainTab.HOME },
                            icon = { Icon(if (activeTab == MainTab.HOME) Icons.Rounded.Home else Icons.Outlined.Home, contentDescription = strings.navHome) },
                            label = { Text(strings.navHome, maxLines = 1) },
                            modifier = Modifier.testTag("nav_home")
                        )
                        NavigationBarItem(
                            selected = activeTab == MainTab.EXPLORE,
                            onClick = { activeTab = MainTab.EXPLORE },
                            icon = { Icon(if (activeTab == MainTab.EXPLORE) Icons.Rounded.Explore else Icons.Outlined.Explore, contentDescription = strings.navExplore) },
                            label = { Text(strings.navExplore, maxLines = 1) },
                            modifier = Modifier.testTag("nav_explore")
                        )
                        NavigationBarItem(
                            selected = false,
                            onClick = { showAddSheet = true },
                            icon = {
                                Icon(
                                    Icons.Rounded.AddCircle,
                                    contentDescription = strings.navAdd,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(30.dp)
                                )
                            },
                            label = { Text(strings.navAdd, maxLines = 1) },
                            modifier = Modifier.testTag("nav_add")
                        )
                        NavigationBarItem(
                            selected = activeTab == MainTab.ACTIVITY,
                            onClick = { activeTab = MainTab.ACTIVITY },
                            icon = { Icon(if (activeTab == MainTab.ACTIVITY) Icons.Rounded.Assignment else Icons.Outlined.Assignment, contentDescription = strings.navActivity) },
                            label = { Text(strings.navActivity, maxLines = 1) },
                            modifier = Modifier.testTag("nav_activity")
                        )
                        NavigationBarItem(
                            selected = activeTab == MainTab.PROFILE,
                            onClick = { activeTab = MainTab.PROFILE },
                            icon = { Icon(if (activeTab == MainTab.PROFILE) Icons.Rounded.Person else Icons.Outlined.Person, contentDescription = strings.navProfile) },
                            label = { Text(strings.navProfile, maxLines = 1) },
                            modifier = Modifier.testTag("nav_profile")
                        )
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
                    NavigationRail(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                        Spacer(modifier = Modifier.height(12.dp))
                        NavigationRailItem(
                            selected = activeTab == MainTab.HOME,
                            onClick = { activeTab = MainTab.HOME },
                            icon = { Icon(Icons.Rounded.Home, contentDescription = strings.navHome) },
                            label = { Text(strings.navHome) }
                        )
                        NavigationRailItem(
                            selected = activeTab == MainTab.EXPLORE,
                            onClick = { activeTab = MainTab.EXPLORE },
                            icon = { Icon(Icons.Rounded.Explore, contentDescription = strings.navExplore) },
                            label = { Text(strings.navExplore) }
                        )
                        NavigationRailItem(
                            selected = false,
                            onClick = { showAddSheet = true },
                            icon = { Icon(Icons.Rounded.AddCircle, contentDescription = strings.navAdd, tint = MaterialTheme.colorScheme.primary) },
                            label = { Text(strings.navAdd) }
                        )
                        NavigationRailItem(
                            selected = activeTab == MainTab.ACTIVITY,
                            onClick = { activeTab = MainTab.ACTIVITY },
                            icon = { Icon(Icons.Rounded.Assignment, contentDescription = strings.navActivity) },
                            label = { Text(strings.navActivity) }
                        )
                        NavigationRailItem(
                            selected = activeTab == MainTab.PROFILE,
                            onClick = { activeTab = MainTab.PROFILE },
                            icon = { Icon(Icons.Rounded.Person, contentDescription = strings.navProfile) },
                            label = { Text(strings.navProfile) }
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (activeTab) {
                        MainTab.HOME -> HomeScreen(
                            displayName = userDisplayName,
                            preferences = prefs,
                            strings = strings,
                            myReportsState = myReportsState,
                            publicReportsState = publicReportsState,
                            myTreesState = myTreesState,
                            projectsState = projectsState,
                            notificationsState = notificationsState,
                            joinedProjectIds = joinedProjectIds,
                            offlineDrafts = offlineDrafts,
                            onSelectCity = { cc, city -> chhaonVm.setCity(cc, city) },
                            onOpenReportForm = { subScreen = SubScreen.ReportForm },
                            onOpenTreeForm = { subScreen = SubScreen.TreeForm },
                            onOpenProjectForm = { subScreen = SubScreen.ProjectForm },
                            onOpenCopilot = { subScreen = SubScreen.Copilot },
                            onOpenActivityTab = { idx ->
                                activityTab = idx
                                activeTab = MainTab.ACTIVITY
                            },
                            onOpenNotifications = { subScreen = SubScreen.Notifications },
                            onOpenLearning = { subScreen = SubScreen.Learning },
                            onToggleJoinProject = { proj, joined -> chhaonVm.toggleJoinProject(proj, joined) },
                            onOpenReportDetail = { activeReportDialog = it },
                            onOpenExplore = { activeTab = MainTab.EXPLORE }
                        )
                        MainTab.EXPLORE -> {
                            val mergedReportsState = remember(myReportsState, publicReportsState) {
                                when {
                                    myReportsState is UiState.Success || publicReportsState is UiState.Success -> {
                                        val combined = ((publicReportsState as? UiState.Success)?.data.orEmpty() +
                                            (myReportsState as? UiState.Success)?.data.orEmpty())
                                            .distinctBy { it.id }
                                        UiState.Success(combined)
                                    }
                                    publicReportsState is UiState.Error -> publicReportsState
                                    myReportsState is UiState.Error -> myReportsState
                                    else -> UiState.Loading
                                }
                            }
                            val mergedTreesState = remember(myTreesState, publicTreesState) {
                                when {
                                    myTreesState is UiState.Success || publicTreesState is UiState.Success -> {
                                        val combined = ((publicTreesState as? UiState.Success)?.data.orEmpty() +
                                            (myTreesState as? UiState.Success)?.data.orEmpty())
                                            .distinctBy { it.id }
                                        UiState.Success(combined)
                                    }
                                    publicTreesState is UiState.Error -> publicTreesState
                                    myTreesState is UiState.Error -> myTreesState
                                    else -> UiState.Loading
                                }
                            }
                            ExploreScreen(
                                preferences = prefs,
                                reportsState = mergedReportsState,
                                treesState = mergedTreesState,
                                projectsState = projectsState,
                                onSelectCity = { cc, city -> chhaonVm.setCity(cc, city) },
                                onOpenReportDetail = { activeReportDialog = it },
                                onOpenTreePassport = { subScreen = SubScreen.TreePassportDetail(it) },
                                onOpenReportForm = { subScreen = SubScreen.ReportForm },
                                onJoinProject = { proj ->
                                    chhaonVm.toggleJoinProject(proj, proj.id in joinedProjectIds)
                                },
                                onAnalyzeWithCopilotMaps = { prompt ->
                                    copilotVm.enableMapsGrounding()
                                    copilotInitialPrompt = prompt
                                    subScreen = SubScreen.Copilot
                                }
                            )
                        }
                        MainTab.ACTIVITY -> ActivityScreen(
                            selectedTab = activityTab,
                            onSelectTab = { activityTab = it },
                            strings = strings,
                            unitSystem = prefs.unitSystem,
                            myReportsState = myReportsState,
                            myTreesState = myTreesState,
                            projectsState = projectsState,
                            joinedProjectIds = joinedProjectIds,
                            offlineDrafts = offlineDrafts,
                            isBusy = isBusy,
                            onOpenReportForm = { subScreen = SubScreen.ReportForm },
                            onOpenTreeForm = { subScreen = SubScreen.TreeForm },
                            onOpenProjectForm = { subScreen = SubScreen.ProjectForm },
                            onOpenReportDetail = { activeReportDialog = it },
                            onOpenTreePassport = { subScreen = SubScreen.TreePassportDetail(it) },
                            onToggleJoinProject = { proj, joined -> chhaonVm.toggleJoinProject(proj, joined) },
                            onPublishDraft = { chhaonVm.publishDraft(it) },
                            onDeleteDraft = { chhaonVm.deleteDraft(it) }
                        )
                        MainTab.PROFILE -> ProfileScreen(
                            displayName = userDisplayName,
                            preferences = prefs,
                            strings = strings,
                            onOpenTreeGuide = { subScreen = SubScreen.TreeGuide },
                            onOpenInsights = { subScreen = SubScreen.Insights },
                            onOpenLearning = { subScreen = SubScreen.Learning },
                            onOpenNotifications = { subScreen = SubScreen.Notifications },
                            onOpenCopilot = { subScreen = SubScreen.Copilot },
                            onOpenSettings = { subScreen = SubScreen.Settings },
                            onSignOut = {
                                signOut(credentialManager = credentialManager, scope = scope)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddActionOption(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
