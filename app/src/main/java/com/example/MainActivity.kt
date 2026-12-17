package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.auth.GoogleAuthHelper
import com.example.data.firebase.ClubRepository
import com.example.data.local.ClubPreferencesDataStore
import com.example.data.model.ClubDesignConfig
import com.example.ui.ClubViewModel
import com.example.ui.UiState
import com.example.ui.components.AdminStatusBadge
import com.example.ui.screens.AboutClubScreen
import com.example.ui.screens.AdminAiStudioScreen
import com.example.ui.screens.AdminLoginScreen
import com.example.ui.screens.AnnouncementsScreen
import com.example.ui.screens.ContactUsScreen
import com.example.ui.screens.FixturesScreen
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.GamesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MembersScreen
import com.example.ui.screens.MoneyCollectionScreen
import com.example.ui.screens.MoreInfoScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.SDYCTheme
import com.example.util.ClubNotificationHelper
import com.example.util.NetworkMonitor
import com.example.util.configureAppCheck
import kotlinx.coroutines.launch

object ClubRoutes {
    const val HOME = "home"
    const val MEMBERS = "members"
    const val GAMES = "games"
    const val MONEY = "money"
    const val FIXTURES = "fixtures"
    const val GALLERY = "gallery"
    const val ANNOUNCEMENTS = "announcements"
    const val CONTACT = "contact"
    const val MORE_INFO = "more_info"
    const val ABOUT = "about"
    const val ADMIN_LOGIN = "admin_login"
    const val AI_STUDIO = "ai_studio"
    const val SETTINGS = "settings"
}

private data class DrawerMenuItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            SDYCUparsholiApp()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SDYCUparsholiApp() {
    val context = LocalContext.current
    val viewModel: ClubViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = ClubRepository.createConfiguredFirestore(databaseId)
                ClubViewModel(
                    repository = ClubRepository(db),
                    prefs = ClubPreferencesDataStore(app),
                    networkMonitor = NetworkMonitor(app),
                    notificationHelper = ClubNotificationHelper(app)
                )
            }
        }
    )

    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val isAdminUnlocked by viewModel.isAdminUnlocked.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val membersState by viewModel.membersState.collectAsStateWithLifecycle()
    val gamesState by viewModel.gamesState.collectAsStateWithLifecycle()
    val fixturesState by viewModel.fixturesState.collectAsStateWithLifecycle()
    val moneyRecordsState by viewModel.moneyRecordsState.collectAsStateWithLifecycle()
    val moneySummary by viewModel.moneySummaryState.collectAsStateWithLifecycle()
    val galleryState by viewModel.galleryState.collectAsStateWithLifecycle()
    val announcementsState by viewModel.announcementsState.collectAsStateWithLifecycle()
    val clubInfoState by viewModel.clubInfoState.collectAsStateWithLifecycle()
    val clubDesignState by viewModel.clubDesignState.collectAsStateWithLifecycle()
    val aiUiState by viewModel.aiUiState.collectAsStateWithLifecycle()

    val designConfig = (clubDesignState as? UiState.Success)?.data ?: ClubDesignConfig()

    val notificationHelper = remember(context) { ClubNotificationHelper(context) }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationHelper.hasNotificationPermission()) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ClubRoutes.HOME

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val menuItems = remember(isAdminUnlocked) {
        buildList {
            add(DrawerMenuItem(ClubRoutes.HOME, "Home", Icons.Filled.Home))
            add(DrawerMenuItem(ClubRoutes.MEMBERS, "Members", Icons.Filled.Groups))
            add(DrawerMenuItem(ClubRoutes.GAMES, "All Games", Icons.Filled.SportsSoccer))
            add(DrawerMenuItem(ClubRoutes.MONEY, "Money Collection", Icons.Filled.AccountBalanceWallet))
            add(DrawerMenuItem(ClubRoutes.FIXTURES, "All Fixtures", Icons.Filled.CalendarMonth))
            add(DrawerMenuItem(ClubRoutes.GALLERY, "Gallery / Photos", Icons.Filled.PhotoLibrary))
            add(DrawerMenuItem(ClubRoutes.ANNOUNCEMENTS, "Announcements", Icons.Filled.Campaign))
            add(DrawerMenuItem(ClubRoutes.CONTACT, "Contact Us", Icons.Filled.ContactPhone))
            add(DrawerMenuItem(ClubRoutes.MORE_INFO, "More Information", Icons.Filled.MoreHoriz))
            add(DrawerMenuItem(ClubRoutes.ABOUT, "About Our Club", Icons.Filled.Info))
            add(DrawerMenuItem(ClubRoutes.ADMIN_LOGIN, "Admin Login", Icons.Filled.AdminPanelSettings))
            if (isAdminUnlocked) {
                add(DrawerMenuItem(ClubRoutes.AI_STUDIO, "AI Design Studio", Icons.Filled.AutoAwesome))
            }
            add(DrawerMenuItem(ClubRoutes.SETTINGS, "Settings", Icons.Filled.Settings))
        }
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val screenTitle = when (currentRoute) {
        ClubRoutes.HOME -> "S.D.Y.C Uparsholi"
        ClubRoutes.MEMBERS -> "Squad Members"
        ClubRoutes.GAMES -> "All Games"
        ClubRoutes.MONEY -> "Money Collection"
        ClubRoutes.FIXTURES -> "All Fixtures"
        ClubRoutes.GALLERY -> "Gallery / Photos"
        ClubRoutes.ANNOUNCEMENTS -> "Announcements"
        ClubRoutes.CONTACT -> "Contact Us"
        ClubRoutes.MORE_INFO -> "More Information"
        ClubRoutes.ABOUT -> "About Our Club"
        ClubRoutes.ADMIN_LOGIN -> "Admin Login"
        ClubRoutes.AI_STUDIO -> "Admin AI Studio"
        ClubRoutes.SETTINGS -> "Settings"
        else -> "S.D.Y.C Uparsholi"
    }

    SDYCTheme(
        darkTheme = settings.darkMode,
        designConfig = designConfig
    ) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet(
                    drawerContainerColor = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_club_logo_1797511546368),
                                contentDescription = "S.D.Y.C Uparsholi Logo",
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Column {
                                Text(
                                    text = "S.D.Y.C Uparsholi",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isAdminUnlocked) "Admin Panel Unlocked" else "Member View-Only",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(bottom = 8.dp))

                        menuItems.forEach { item ->
                            NavigationDrawerItem(
                                label = { Text(item.label) },
                                selected = currentRoute == item.route,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    navigateTo(item.route)
                                },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                modifier = Modifier
                                    .padding(NavigationDrawerItemDefaults.ItemPadding)
                                    .testTag("drawer_item_${item.route}")
                            )
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                        NavigationDrawerItem(
                            label = { Text("Logout") },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                viewModel.lockAdminSession()
                                GoogleAuthHelper.signOut(credentialManager, scope) {
                                    viewModel.emitMessage("Logged out to Member view-only mode")
                                }
                                navigateTo(ClubRoutes.HOME)
                            },
                            icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Logout") },
                            modifier = Modifier
                                .padding(NavigationDrawerItemDefaults.ItemPadding)
                                .testTag("drawer_item_logout")
                        )
                    }
                }
            }
        ) {
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = screenTitle,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier.testTag("open_drawer_button")
                            ) {
                                Icon(Icons.Filled.Menu, contentDescription = "Open Menu")
                            }
                        },
                        actions = {
                            Row(
                                modifier = Modifier
                                    .padding(end = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AdminStatusBadge(
                                    isAdminUnlocked = isAdminUnlocked,
                                    modifier = Modifier.padding(end = 4.dp)
                                )
                                if (isAdminUnlocked) {
                                    IconButton(
                                        onClick = { navigateTo(ClubRoutes.AI_STUDIO) },
                                        modifier = Modifier.testTag("topbar_ai_studio_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = "AI Design Studio"
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { navigateTo(ClubRoutes.ADMIN_LOGIN) },
                                    modifier = Modifier.testTag("topbar_admin_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AdminPanelSettings,
                                        contentDescription = "Admin Login"
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            titleContentColor = MaterialTheme.colorScheme.onBackground
                        )
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ClubRoutes.HOME
                    ) {
                        composable(ClubRoutes.HOME) {
                            HomeScreen(
                                clubInfoState = clubInfoState,
                                membersState = membersState,
                                gamesState = gamesState,
                                fixturesState = fixturesState,
                                moneySummary = moneySummary,
                                announcementsState = announcementsState,
                                syncStatus = syncStatus,
                                onNavigateToMembers = { navigateTo(ClubRoutes.MEMBERS) },
                                onNavigateToGames = { navigateTo(ClubRoutes.GAMES) },
                                onNavigateToMoney = { navigateTo(ClubRoutes.MONEY) },
                                onNavigateToFixtures = { navigateTo(ClubRoutes.FIXTURES) },
                                onNavigateToAnnouncements = { navigateTo(ClubRoutes.ANNOUNCEMENTS) },
                                onNavigateToGallery = { navigateTo(ClubRoutes.GALLERY) },
                                onRemindFixture = viewModel::sendFixtureReminder
                            )
                        }
                        composable(ClubRoutes.MEMBERS) {
                            MembersScreen(
                                membersState = membersState,
                                isAdminUnlocked = isAdminUnlocked,
                                onSaveMember = viewModel::saveMember,
                                onDeleteMember = viewModel::deleteMember
                            )
                        }
                        composable(ClubRoutes.GAMES) {
                            GamesScreen(
                                gamesState = gamesState,
                                isAdminUnlocked = isAdminUnlocked,
                                onSaveGame = viewModel::saveGame,
                                onDeleteGame = viewModel::deleteGame
                            )
                        }
                        composable(ClubRoutes.MONEY) {
                            MoneyCollectionScreen(
                                moneyRecordsState = moneyRecordsState,
                                moneySummary = moneySummary,
                                membersState = membersState,
                                isAdminUnlocked = isAdminUnlocked,
                                onSaveRecord = viewModel::saveMoneyRecord,
                                onDeleteRecord = viewModel::deleteMoneyRecord
                            )
                        }
                        composable(ClubRoutes.FIXTURES) {
                            FixturesScreen(
                                fixturesState = fixturesState,
                                isAdminUnlocked = isAdminUnlocked,
                                onSaveFixture = viewModel::saveFixture,
                                onDeleteFixture = viewModel::deleteFixture,
                                onRemindFixture = viewModel::sendFixtureReminder
                            )
                        }
                        composable(ClubRoutes.GALLERY) {
                            GalleryScreen(
                                galleryState = galleryState,
                                isAdminUnlocked = isAdminUnlocked,
                                onSavePhoto = viewModel::saveGalleryPhoto,
                                onDeletePhoto = viewModel::deleteGalleryPhoto,
                                onDownloadPhoto = { photo -> viewModel.downloadGalleryPhoto(context, photo) }
                            )
                        }
                        composable(ClubRoutes.ANNOUNCEMENTS) {
                            AnnouncementsScreen(
                                announcementsState = announcementsState,
                                isAdminUnlocked = isAdminUnlocked,
                                onSaveAnnouncement = viewModel::saveAnnouncement,
                                onDeleteAnnouncement = viewModel::deleteAnnouncement
                            )
                        }
                        composable(ClubRoutes.CONTACT) {
                            ContactUsScreen(
                                clubInfoState = clubInfoState,
                                isAdminUnlocked = isAdminUnlocked,
                                onSaveClubInfo = viewModel::saveClubInfo,
                                onMessage = viewModel::emitMessage
                            )
                        }
                        composable(ClubRoutes.MORE_INFO) {
                            MoreInfoScreen(
                                clubInfoState = clubInfoState,
                                isAdminUnlocked = isAdminUnlocked,
                                onSaveClubInfo = viewModel::saveClubInfo
                            )
                        }
                        composable(ClubRoutes.ABOUT) {
                            AboutClubScreen(
                                clubInfoState = clubInfoState,
                                isAdminUnlocked = isAdminUnlocked,
                                onSaveClubInfo = viewModel::saveClubInfo
                            )
                        }
                        composable(ClubRoutes.ADMIN_LOGIN) {
                            AdminLoginScreen(
                                currentUser = currentUser,
                                isAdminUnlocked = isAdminUnlocked,
                                isBusy = isBusy,
                                onUnlockWithPassword = viewModel::unlockAdminWithPassword,
                                onChangePassword = viewModel::changeAdminPassword,
                                onExportBackup = viewModel::exportBackup,
                                onLockAdmin = {
                                    viewModel.lockAdminSession()
                                    viewModel.emitMessage("Admin session locked")
                                },
                                onSignOut = {
                                    viewModel.lockAdminSession()
                                    GoogleAuthHelper.signOut(credentialManager, scope) {
                                        viewModel.emitMessage("Signed out")
                                    }
                                },
                                onMessage = viewModel::emitMessage,
                                onOpenAiStudio = { navigateTo(ClubRoutes.AI_STUDIO) }
                            )
                        }
                        composable(ClubRoutes.AI_STUDIO) {
                            AdminAiStudioScreen(
                                isAdminUnlocked = isAdminUnlocked,
                                clubDesignState = clubDesignState,
                                aiUiState = aiUiState,
                                isBusy = isBusy,
                                onRunDesignBuilder = viewModel::runAiDesignBuilder,
                                onRunAdvisorChat = viewModel::runAiAdvisorChat,
                                onApplyProposal = viewModel::applyAiProposal,
                                onResetDesign = viewModel::resetClubDesignToDefault,
                                onClearAiState = viewModel::clearAiState,
                                onNavigateToAdminLogin = { navigateTo(ClubRoutes.ADMIN_LOGIN) }
                            )
                        }
                        composable(ClubRoutes.SETTINGS) {
                            SettingsScreen(
                                settings = settings,
                                syncStatus = syncStatus,
                                isAdminUnlocked = isAdminUnlocked,
                                hasNotificationPermission = notificationHelper.hasNotificationPermission(),
                                onToggleDarkMode = viewModel::setDarkMode,
                                onToggleNotifyMatches = viewModel::setNotifyMatches,
                                onToggleNotifyFixtures = viewModel::setNotifyFixtures,
                                onToggleNotifyGallery = viewModel::setNotifyGallery,
                                onToggleNotifyNotices = viewModel::setNotifyNotices,
                                onToggleNotifyFinance = viewModel::setNotifyFinance,
                                onChangePassword = viewModel::changeAdminPassword,
                                onMessage = viewModel::emitMessage
                            )
                        }
                    }
                }
            }
        }
    }
}
