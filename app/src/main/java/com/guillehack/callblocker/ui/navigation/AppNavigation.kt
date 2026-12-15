package com.guillehack.callblocker.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.guillehack.callblocker.ui.components.AddBlockedNumberSheet
import com.guillehack.callblocker.ui.screens.BlockedListScreen
import com.guillehack.callblocker.ui.screens.HomeScreen
import com.guillehack.callblocker.ui.screens.LogsScreen
import com.guillehack.callblocker.ui.screens.PermissionsSetupScreen
import com.guillehack.callblocker.ui.screens.SettingsScreen
import com.guillehack.callblocker.ui.viewmodel.MainViewModel

sealed class Screen(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    data object Home : Screen("home", "Inicio", Icons.Rounded.Home)
    data object BlockedList : Screen("blocked", "Bloqueados", Icons.Rounded.Block)
    data object Logs : Screen("logs", "Historial", Icons.Rounded.History)
    data object Permissions : Screen("permissions", "Permisos", Icons.Rounded.Security)
    data object Settings : Screen("settings", "Ajustes", Icons.Rounded.Settings)
}

private val bottomNavItems = listOf(
    Screen.Home,
    Screen.BlockedList,
    Screen.Logs,
    Screen.Permissions,
    Screen.Settings
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigation(
    viewModel: MainViewModel,
    onRequestCallScreening: () -> Unit,
    onOpenNotificationListenerSettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onRequestContactsPermission: () -> Unit,
    onRequestPostNotificationsPermission: () -> Unit = {},
    onExportBlockedList: () -> Unit,
    onImportBlockedList: () -> Unit
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val isMasterEnabled by viewModel.isMasterEnabled.collectAsStateWithLifecycle()
    val activeDisguise by viewModel.activeAppDisguise.collectAsStateWithLifecycle()
    val appLockConfig by viewModel.appLockConfig.collectAsStateWithLifecycle()
    val blockedNumbers by viewModel.blockedNumbers.collectAsStateWithLifecycle()
    val blockedLogs by viewModel.blockedLogs.collectAsStateWithLifecycle()
    val blockedLogsCount by viewModel.blockedLogsCount.collectAsStateWithLifecycle()
    val permissionStatus by viewModel.permissionStatus.collectAsStateWithLifecycle()
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showAddSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.uiMessage.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val currentTitle = bottomNavItems.firstOrNull { it.route == currentRoute }?.label
        ?: "Inicio"

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(currentTitle) }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar {
                bottomNavItems.forEach { screen ->
                    NavigationBarItem(
                        selected = currentRoute == screen.route,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(screen.icon, contentDescription = screen.label) },
                        label = { Text(screen.label, maxLines = 1) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Home.route) {
                HomeScreen(
                    isMasterEnabled = isMasterEnabled,
                    blockedNumbersCount = blockedNumbers.size,
                    blockedLogsCount = blockedLogsCount,
                    recentLogs = blockedLogs,
                    permissionStatus = permissionStatus,
                    onToggleMaster = viewModel::toggleMasterEnabled,
                    onNavigateToPermissions = {
                        navController.navigate(Screen.Permissions.route) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToBlockedList = {
                        navController.navigate(Screen.BlockedList.route) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToLogs = {
                        navController.navigate(Screen.Logs.route) {
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(Screen.BlockedList.route) {
                BlockedListScreen(
                    blockedNumbers = blockedNumbers,
                    onAddClick = { showAddSheet = true },
                    onExportClick = onExportBlockedList,
                    onImportClick = onImportBlockedList,
                    onToggleSource = viewModel::toggleSource,
                    onDelete = viewModel::removeBlockedNumber
                )
            }

            composable(Screen.Logs.route) {
                LogsScreen(
                    logs = blockedLogs,
                    onClearLogs = viewModel::clearLogs
                )
            }

            composable(Screen.Permissions.route) {
                PermissionsSetupScreen(
                    status = permissionStatus,
                    onRequestCallScreening = onRequestCallScreening,
                    onOpenNotificationListenerSettings = onOpenNotificationListenerSettings,
                    onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                    onRequestContactsPermission = onRequestContactsPermission,
                    onRequestPostNotificationsPermission = onRequestPostNotificationsPermission
                )
            }

            composable(Screen.Settings.route) {
                SettingsScreen(
                    activeDisguise = activeDisguise,
                    blockedCount = blockedNumbers.size,
                    appLockConfig = appLockConfig,
                    isBiometricAvailable = viewModel.isBiometricAvailable,
                    onSelectDisguise = viewModel::selectAppDisguise,
                    onExportClick = onExportBlockedList,
                    onImportClick = onImportBlockedList,
                    onSetAppLockPassword = viewModel::setAppLockPassword,
                    onDisableAppLock = viewModel::disableAppLock,
                    onToggleBiometric = viewModel::setBiometricEnabled
                )
            }
        }
    }

    if (showAddSheet) {
        AddBlockedNumberSheet(
            contacts = contacts,
            hasContactsPermission = permissionStatus.isContactsGranted,
            onDismiss = { showAddSheet = false },
            onConfirm = { rawNumber, displayName, enabledSources, appUsernames ->
                viewModel.addBlockedNumber(
                    rawNumber = rawNumber,
                    displayName = displayName,
                    enabledSources = enabledSources,
                    appUsernames = appUsernames,
                    onSuccess = { showAddSheet = false }
                )
            }
        )
    }
}
