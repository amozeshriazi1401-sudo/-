package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.SleepType
import com.example.ui.SleepViewModel
import com.example.ui.components.SleepEditorSheet
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TodaySleepScreen
import com.example.ui.screens.VerticalTimelineScreen
import com.example.ui.screens.WeeklyStatsScreen
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.SleepIndigo
import com.example.ui.theme.SleepIndigoContainer
import com.example.ui.theme.SleepVioletGlow
import com.example.ui.theme.TealCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.SabteKhabTheme

private const val ROUTE_TODAY = "today"
private const val ROUTE_TIMELINE = "timeline"
private const val ROUTE_WEEKLY_STATS = "weekly_stats"
private const val ROUTE_SETTINGS = "settings"

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SabteKhabTheme {
                SabteKhabApp()
            }
        }
    }
}

@Composable
fun SabteKhabApp(
    viewModel: SleepViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_TODAY
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Refresh usage stats automatically whenever returning from System Usage Access Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshUsage()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.exportBackup(uri)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.importBackup(uri)
        }
    }

    val openUsageSettings: () -> Unit = {
        val pkgIntent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
        try {
            context.startActivity(pkgIntent)
        } catch (_: Exception) {
            try {
                context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            } catch (_: Exception) {
                // Device does not expose standard usage settings activity
            }
        }
    }

    val tabs = remember {
        listOf(
            NavTab(
                route = ROUTE_TODAY,
                label = "امروز",
                selectedIcon = Icons.Rounded.Bedtime,
                unselectedIcon = Icons.Outlined.Bedtime,
                testTag = "tab_today"
            ),
            NavTab(
                route = ROUTE_TIMELINE,
                label = "تایم‌لاین",
                selectedIcon = Icons.Rounded.History,
                unselectedIcon = Icons.Outlined.History,
                testTag = "tab_timeline"
            ),
            NavTab(
                route = ROUTE_WEEKLY_STATS,
                label = "گزارش‌ها",
                selectedIcon = Icons.Rounded.BarChart,
                unselectedIcon = Icons.Outlined.BarChart,
                testTag = "tab_weekly"
            ),
            NavTab(
                route = ROUTE_SETTINGS,
                label = "تنظیمات",
                selectedIcon = Icons.Rounded.Settings,
                unselectedIcon = Icons.Outlined.Settings,
                testTag = "tab_settings"
            )
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MidnightNavy,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            if (currentRoute == ROUTE_TODAY) {
                ExtendedFloatingActionButton(
                    onClick = { viewModel.openNewSleepEditor(SleepType.NIGHT_SLEEP) },
                    containerColor = SleepIndigo,
                    contentColor = TextPrimary,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.testTag("fab_add_sleep")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "ثبت خواب جدید"
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ثبت خواب",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = DeepNavySurface,
                contentColor = TextPrimary,
                windowInsets = WindowInsets.navigationBars
            ) {
                tabs.forEach { tab ->
                    val selected = currentRoute == tab.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (!selected) {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label
                            )
                        },
                        label = {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = TealCyan,
                            selectedTextColor = TealCyan,
                            indicatorColor = SleepIndigoContainer,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary
                        ),
                        modifier = Modifier.testTag(tab.testTag)
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = ROUTE_TODAY,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(top = 8.dp)
        ) {
            composable(ROUTE_TODAY) {
                TodaySleepScreen(
                    state = state,
                    onPreviousDay = viewModel::previousDay,
                    onNextDay = viewModel::nextDay,
                    onGoToday = { viewModel.selectDayOffset(0) },
                    onRefreshUsage = viewModel::refreshUsage,
                    onGrantUsagePermission = openUsageSettings,
                    onQuickConfirmSuggestion = viewModel::quickConfirmSuggestion,
                    onEditSuggestion = viewModel::openEditSuggestion,
                    onDismissSuggestion = viewModel::dismissSuggestion,
                    onAddSleep = viewModel::openNewSleepEditor,
                    onEditSession = viewModel::openEditSession,
                    onDeleteSession = viewModel::deleteSession,
                    onOpenVerticalTimeline = {
                        navController.navigate(ROUTE_TIMELINE) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onEditSchedule = {
                        navController.navigate(ROUTE_SETTINGS) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }

            composable(ROUTE_TIMELINE) {
                VerticalTimelineScreen(
                    state = state,
                    onPreviousDay = viewModel::previousDay,
                    onNextDay = viewModel::nextDay,
                    onGoToday = { viewModel.selectDayOffset(0) },
                    onRefreshUsage = viewModel::refreshUsage,
                    onGrantUsagePermission = openUsageSettings,
                    onToggleAscending = viewModel::setTimelineAscending,
                    onToggleIncludeSleep = viewModel::setTimelineIncludeSleep,
                    onQuickConfirmSuggestion = viewModel::quickConfirmSuggestion
                )
            }

            composable(ROUTE_WEEKLY_STATS) {
                WeeklyStatsScreen(
                    state = state,
                    onPreviousDay = viewModel::previousDay,
                    onNextDay = viewModel::nextDay,
                    onGoToday = { viewModel.selectDayOffset(0) },
                    onSelectDayOffset = viewModel::selectDayOffset,
                    onSelectReportPeriod = viewModel::selectReportPeriod,
                    onEditSchedule = {
                        navController.navigate(ROUTE_SETTINGS) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }

            composable(ROUTE_SETTINGS) {
                SettingsScreen(
                    state = state,
                    onSleepGoalChange = viewModel::updateSleepGoalMinutes,
                    onInactivityThresholdChange = viewModel::updateInactivityThresholdMinutes,
                    onAutoDetectToggle = viewModel::updateAutoDetectEnabled,
                    onSleepOnsetLatencyChange = viewModel::updateSleepOnsetLatencyMinutes,
                    onBriefWakeGraceChange = viewModel::updateBriefWakeGraceMinutes,
                    onWakeBeforePickupChange = viewModel::updateWakeBeforePickupMinutes,
                    onIgnoreAlarmAppsToggle = viewModel::updateIgnoreAlarmAppsEnabled,
                    onTargetScheduleChange = viewModel::updateTargetSchedule,
                    onWindDownBuffersChange = viewModel::updateWindDownBuffers,
                    onOpenUsageAccessSettings = openUsageSettings,
                    onExportJson = { exportLauncher.launch("sabte-khab-backup.json") },
                    onImportJson = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
                )
            }
        }
    }

    val activeEditor = state.editorState
    if (activeEditor != null) {
        SleepEditorSheet(
            state = activeEditor,
            onUpdate = viewModel::updateEditorState,
            onDismiss = viewModel::closeEditor,
            onSave = viewModel::saveEditor,
            onDelete = viewModel::deleteSession
        )
    }
}
