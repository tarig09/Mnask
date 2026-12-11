package com.example.ui.navigation

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.i18n.LocalAppStrings
import com.example.i18n.stringsFor
import com.example.ui.ManasikViewModel
import com.example.ui.screens.GroupsScreen
import com.example.ui.screens.GuideAndMazaratsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.theme.ManasikTheme

object Routes {
    const val HOME = "home"
    const val MAP = "map"
    const val GUIDE = "guide"
    const val GROUPS = "groups"
    const val MORE = "more"
}

private data class NavTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun ManasikApp(viewModel: ManasikViewModel) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val locationState by viewModel.locationState.collectAsStateWithLifecycle()
    val azimuth by viewModel.azimuthDegrees.collectAsStateWithLifecycle()
    val guides by viewModel.guides.collectAsStateWithLifecycle()
    val places by viewModel.places.collectAsStateWithLifecycle()
    val geofences by viewModel.geofences.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val pendingActions by viewModel.pendingSyncActions.collectAsStateWithLifecycle()
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val activeGroup by viewModel.activeGroup.collectAsStateWithLifecycle()
    val members by viewModel.activeGroupMembers.collectAsStateWithLifecycle()
    val alerts by viewModel.activeGroupAlerts.collectAsStateWithLifecycle()
    val routeTarget by viewModel.selectedRouteTarget.collectAsStateWithLifecycle()
    val announcements by viewModel.announcements.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
    val cachedTilesCount by viewModel.cachedTilesCount.collectAsStateWithLifecycle()
    val speakingItemId by viewModel.speakingItemId.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val adminReports by viewModel.adminReports.collectAsStateWithLifecycle()

    val strings = remember(prefs.language) { stringsFor(prefs.language) }
    val layoutDir = if (prefs.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            viewModel.startLocationAndSensors()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    DisposableEffect(Unit) {
        viewModel.startLocationAndSensors()
        onDispose { viewModel.stopSensors() }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    var guideOpenMazarats by remember { mutableStateOf(false) }

    CompositionLocalProvider(
        LocalAppStrings provides strings,
        LocalLayoutDirection provides layoutDir
    ) {
        ManasikTheme(
            themeMode = prefs.themeMode,
            elderlyMode = prefs.elderlyMode
        ) {
            val navController = rememberNavController()
            val navBackStack by navController.currentBackStackEntryAsState()
            val currentRoute = navBackStack?.destination?.route ?: Routes.HOME

            val tabs = listOf(
                NavTab(Routes.HOME, strings.navHome, Icons.Default.Home, "nav_home"),
                NavTab(Routes.MAP, strings.navMap, Icons.Default.Map, "nav_map"),
                NavTab(Routes.GUIDE, strings.navGuide, Icons.AutoMirrored.Filled.MenuBook, "nav_guide"),
                NavTab(Routes.GROUPS, strings.navGroups, Icons.Default.Groups, "nav_groups"),
                NavTab(Routes.MORE, strings.navMore, Icons.Default.Tune, "nav_more")
            )

            val navigateTab: (String) -> Unit = { route ->
                navController.navigate(route) {
                    popUpTo(Routes.HOME) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar {
                                tabs.forEach { tab ->
                                    NavigationBarItem(
                                        selected = currentRoute == tab.route,
                                        onClick = { navigateTab(tab.route) },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag(tab.testTag)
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
                            NavigationRail {
                                tabs.forEach { tab ->
                                    NavigationRailItem(
                                        selected = currentRoute == tab.route,
                                        onClick = { navigateTab(tab.route) },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            NavHost(
                                navController = navController,
                                startDestination = Routes.HOME
                            ) {
                                composable(Routes.HOME) {
                                    val now = System.currentTimeMillis()
                                    val nextReminder = reminders.firstOrNull { it.isEnabled && !it.isDone && it.triggerAtMillis >= now }
                                    HomeScreen(
                                        language = prefs.language,
                                        isOnline = isOnline,
                                        locationState = locationState,
                                        azimuthDegrees = azimuth,
                                        elderlyMode = prefs.elderlyMode,
                                        activeGroup = activeGroup,
                                        nextReminder = nextReminder,
                                        announcements = announcements,
                                        places = places,
                                        onRequestLocationPermission = {
                                            locationPermissionLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                                )
                                            )
                                        },
                                        onRequestNotificationPermission = {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                        },
                                        onNavigateToMapWithTarget = { place ->
                                            viewModel.selectRouteTarget(place)
                                            navigateTab(Routes.MAP)
                                        },
                                        onNavigateToGuide = { mazarats ->
                                            guideOpenMazarats = mazarats
                                            navigateTab(Routes.GUIDE)
                                        },
                                        onNavigateToGroups = { navigateTab(Routes.GROUPS) },
                                        onNavigateToMore = { navigateTab(Routes.MORE) }
                                    )
                                }

                                composable(Routes.MAP) {
                                    MapScreen(
                                        language = prefs.language,
                                        locationState = locationState,
                                        azimuthDegrees = azimuth,
                                        places = places,
                                        geofences = geofences,
                                        members = members,
                                        routeTarget = routeTarget,
                                        downloadProgress = downloadProgress,
                                        cachedTilesCount = cachedTilesCount,
                                        tileManager = viewModel.getOfflineTileManager(),
                                        onSelectRouteTarget = { viewModel.selectRouteTarget(it) },
                                        onDownloadRegion = { viewModel.downloadMapRegion(it) },
                                        onAddGeofenceAtPlace = { place ->
                                            viewModel.addCustomGeofence(
                                                name = place.name(prefs.language),
                                                lat = place.latitude,
                                                lon = place.longitude,
                                                radiusMeters = 300.0,
                                                enter = true,
                                                exit = true
                                            )
                                        }
                                    )
                                }

                                composable(Routes.GUIDE) {
                                    GuideAndMazaratsScreen(
                                        language = prefs.language,
                                        initialShowMazarats = guideOpenMazarats,
                                        guides = guides,
                                        places = places,
                                        locationState = locationState,
                                        tawafCount = prefs.tawafLapCount,
                                        saiCount = prefs.saiLapCount,
                                        speakingItemId = speakingItemId,
                                        onIncrementTawaf = viewModel::incrementTawaf,
                                        onResetTawaf = viewModel::resetTawaf,
                                        onIncrementSai = viewModel::incrementSai,
                                        onResetSai = viewModel::resetSai,
                                        onToggleAudio = viewModel::toggleAudio,
                                        onDownloadAllOffline = viewModel::downloadAllGuidesOffline,
                                        onNavigateToPlaceOnMap = { place ->
                                            viewModel.selectRouteTarget(place)
                                            navigateTab(Routes.MAP)
                                        }
                                    )
                                }

                                composable(Routes.GROUPS) {
                                    GroupsScreen(
                                        isSupabaseConfigured = viewModel.isSupabaseConfigured,
                                        isOnline = isOnline,
                                        isBusy = isBusy,
                                        session = prefs.session,
                                        groups = groups,
                                        activeGroup = activeGroup,
                                        members = members,
                                        alerts = alerts,
                                        pendingActions = pendingActions,
                                        locationState = locationState,
                                        onSignIn = viewModel::signIn,
                                        onSignUp = viewModel::signUp,
                                        onSignOut = viewModel::signOut,
                                        onCreateGroup = viewModel::createGroup,
                                        onJoinGroup = viewModel::joinGroup,
                                        onSelectGroup = viewModel::selectActiveGroup,
                                        onShareMyLocationNow = viewModel::shareMyLocationNow,
                                        onSendAlert = viewModel::sendGroupAlert,
                                        onPromoteLeader = viewModel::promoteMember,
                                        onRemoveMember = viewModel::removeMember,
                                        onSetPointsHere = viewModel::setGroupPointsToCurrentGps,
                                        onFlushSync = viewModel::flushSyncQueueNow,
                                        onNavigateToPlace = { place ->
                                            viewModel.selectRouteTarget(place)
                                            navigateTab(Routes.MAP)
                                        }
                                    )
                                }

                                composable(Routes.MORE) {
                                    MoreScreen(
                                        prefs = prefs,
                                        locationState = locationState,
                                        geofences = geofences,
                                        reminders = reminders,
                                        isAdmin = isAdmin,
                                        adminReports = adminReports,
                                        onLanguageSelected = viewModel::setLanguage,
                                        onThemeSelected = viewModel::setThemeMode,
                                        onElderlyModeChanged = viewModel::setElderlyMode,
                                        onGpsIntervalSelected = viewModel::setGpsInterval,
                                        onOfflineGpsOnlyChanged = viewModel::setOfflineGpsOnly,
                                        onToggleGeofence = viewModel::toggleGeofence,
                                        onAddCustomGeofence = viewModel::addCustomGeofence,
                                        onDeleteGeofence = viewModel::deleteGeofence,
                                        onToggleReminder = viewModel::toggleReminder,
                                        onAddCustomReminder = viewModel::addCustomReminder,
                                        onDeleteReminder = viewModel::deleteReminder,
                                        onSyncCloudContent = viewModel::syncCloudContent,
                                        onSubmitReport = viewModel::submitReport,
                                        onRefreshAdmin = viewModel::refreshAdminPanel,
                                        onAdminPublishAnnouncement = viewModel::adminPublishAnnouncement,
                                        onAdminResolveReport = viewModel::adminResolveReport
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
