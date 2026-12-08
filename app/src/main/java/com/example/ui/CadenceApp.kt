package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ui.navigation.CadenceTopLevelDestination
import com.example.ui.navigation.CalendarRoute
import com.example.ui.navigation.FocusRoute
import com.example.ui.navigation.HabitsRoute
import com.example.ui.navigation.InsightsRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.TasksRoute
import com.example.ui.theme.CadenceMotion
import com.studio.cadence.ui.calendar.CalendarScreen
import com.studio.cadence.ui.calendar.CalendarViewModel
import com.studio.cadence.ui.focus.FocusScreen
import com.studio.cadence.ui.focus.FocusViewModel
import com.studio.cadence.ui.habits.HabitsScreen
import com.studio.cadence.ui.habits.HabitsViewModel
import com.studio.cadence.ui.insights.InsightsScreen
import com.studio.cadence.ui.insights.InsightsViewModel
import com.studio.cadence.ui.quickcapture.QuickCaptureSheet
import com.studio.cadence.ui.settings.SettingsScreen
import com.studio.cadence.ui.settings.SettingsViewModel
import com.studio.cadence.ui.tasks.TasksScreen
import com.studio.cadence.ui.tasks.TasksViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun CadenceApp(
    viewModel: CadenceViewModel = hiltViewModel(),
    tasksViewModel: TasksViewModel = hiltViewModel(),
    calendarViewModel: CalendarViewModel = hiltViewModel(),
    focusViewModel: FocusViewModel = hiltViewModel(),
    habitsViewModel: HabitsViewModel = hiltViewModel(),
    insightsViewModel: InsightsViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel(),
) {
    val navController = rememberNavController()
    val haptics = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    val focusUiState by focusViewModel.uiState.collectAsStateWithLifecycle()
    val calendarUiState by calendarViewModel.uiState.collectAsStateWithLifecycle()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentNavDestination = navBackStackEntry?.destination
    val isSettingsRoute = currentNavDestination?.hasRoute(SettingsRoute::class) == true

    val activeDestination = CadenceTopLevelDestination.entries.firstOrNull { destination ->
        currentNavDestination?.hasRoute(destination.route::class) == true
    } ?: CadenceTopLevelDestination.TASKS

    var showQuickCapture by remember { mutableStateOf(false) }
    var quickCapturePresetDate by remember { mutableStateOf<LocalDate?>(null) }
    var quickCapturePresetTimeMinutes by remember { mutableStateOf<Int?>(null) }
    var pendingStrictExitDestination by remember { mutableStateOf<CadenceTopLevelDestination?>(null) }

    fun navigateToTopLevel(destination: CadenceTopLevelDestination) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openSettings() {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        navController.navigate(SettingsRoute) {
            launchSingleTop = true
        }
    }

    fun launchFocusForTask(task: com.studio.cadence.data.local.entity.TaskEntity) {
        focusViewModel.startFocusForTask(task)
        navigateToTopLevel(CadenceTopLevelDestination.FOCUS)
    }

    NavigationSuiteScaffold(
        navigationSuiteColors = NavigationSuiteDefaults.colors(
            navigationBarContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            navigationRailContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            navigationDrawerContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        navigationSuiteItems = {
            CadenceTopLevelDestination.entries.forEach { destination ->
                val selected = !isSettingsRoute && activeDestination == destination
                item(
                    selected = selected,
                    onClick = {
                        if (selected) return@item
                        val leavingActiveStrictFocus = !isSettingsRoute &&
                            activeDestination == CadenceTopLevelDestination.FOCUS &&
                            focusUiState.isRunning &&
                            preferences.strictModeEnabled

                        if (leavingActiveStrictFocus) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            focusViewModel.recordDistractionAttempt()
                            if (preferences.strictExitWarningEnabled) {
                                pendingStrictExitDestination = destination
                            } else {
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(
                                        "Strict Mode active — pause or finish focus session to switch tabs.",
                                    )
                                }
                            }
                            return@item
                        }
                        navigateToTopLevel(destination)
                    },
                    icon = {
                        Icon(
                            imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                            contentDescription = stringResource(destination.labelRes),
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(destination.labelRes),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    modifier = Modifier.testTag(destination.testTag),
                )
            }
        },
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.surface,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            floatingActionButton = {
                AnimatedVisibility(
                    visible = !isSettingsRoute && activeDestination.supportsQuickCapture,
                    enter = scaleIn(animationSpec = CadenceMotion.FloatSpring),
                    exit = scaleOut(animationSpec = CadenceMotion.FloatSpring),
                ) {
                    FloatingActionButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            quickCapturePresetDate = if (activeDestination == CadenceTopLevelDestination.CALENDAR) {
                                calendarUiState.selectedDate
                            } else {
                                null
                            }
                            quickCapturePresetTimeMinutes = null
                            showQuickCapture = true
                        },
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.testTag("quick_capture_fab"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.quick_capture_fab_cd),
                        )
                    }
                }
            },
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = TasksRoute,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                composable<TasksRoute> {
                    TasksScreen(
                        viewModel = tasksViewModel,
                        onOpenQuickCapture = {
                            quickCapturePresetDate = null
                            quickCapturePresetTimeMinutes = null
                            showQuickCapture = true
                        },
                        onLaunchFocusForTask = ::launchFocusForTask,
                        onOpenSettings = ::openSettings,
                    )
                }

                composable<CalendarRoute> {
                    CalendarScreen(
                        viewModel = calendarViewModel,
                        onOpenQuickCapture = { date, startTimeMinutes ->
                            quickCapturePresetDate = date
                            quickCapturePresetTimeMinutes = startTimeMinutes
                            showQuickCapture = true
                        },
                        onLaunchFocusForTask = ::launchFocusForTask,
                        onOpenSettings = ::openSettings,
                    )
                }

                composable<FocusRoute> {
                    FocusScreen(
                        viewModel = focusViewModel,
                        onOpenSettings = ::openSettings,
                    )
                }

                composable<HabitsRoute> {
                    HabitsScreen(
                        viewModel = habitsViewModel,
                        onOpenSettings = ::openSettings,
                    )
                }

                composable<InsightsRoute> {
                    InsightsScreen(
                        viewModel = insightsViewModel,
                        onOpenSettings = ::openSettings,
                    )
                }

                composable<SettingsRoute> {
                    SettingsScreen(
                        viewModel = settingsViewModel,
                        onNavigateBack = { navController.popBackStack() },
                    )
                }
            }
        }
    }

    if (showQuickCapture) {
        QuickCaptureSheet(
            projects = projects,
            tags = tags,
            defaultDate = quickCapturePresetDate,
            defaultTimeMinutes = quickCapturePresetTimeMinutes,
            onDismiss = {
                showQuickCapture = false
                quickCapturePresetDate = null
                quickCapturePresetTimeMinutes = null
            },
            onSubmitDrafts = { drafts ->
                if (activeDestination == CadenceTopLevelDestination.TASKS && quickCapturePresetDate == null) {
                    tasksViewModel.submitQuickCaptureDrafts(drafts)
                } else {
                    viewModel.submitQuickCaptureDrafts(
                        drafts = drafts,
                        defaultDate = quickCapturePresetDate,
                    )
                }
            },
        )
    }

    pendingStrictExitDestination?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingStrictExitDestination = null },
            title = { Text("Strict Focus Active") },
            text = {
                Text(
                    "Your focus session is still running (${focusUiState.distractionCount} exit attempt(s) logged). Are you sure you want to leave the Focus screen?",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { pendingStrictExitDestination = null },
                    modifier = Modifier.testTag("strict_stay_focused_button"),
                ) {
                    Text("Stay Focused")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingStrictExitDestination = null
                        navigateToTopLevel(target)
                    },
                    modifier = Modifier.testTag("strict_leave_anyway_button"),
                ) {
                    Text("Leave Anyway")
                }
            },
        )
    }
}
