package com.example.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R
import kotlinx.serialization.Serializable

@Serializable
data object TasksRoute

@Serializable
data object CalendarRoute

@Serializable
data object FocusRoute

@Serializable
data object HabitsRoute

@Serializable
data object InsightsRoute

@Serializable
data object SettingsRoute

enum class CadenceTopLevelDestination(
    val route: Any,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val supportsQuickCapture: Boolean = false,
) {
    TASKS(
        route = TasksRoute,
        labelRes = R.string.nav_tasks,
        selectedIcon = Icons.Filled.CheckCircle,
        unselectedIcon = Icons.Outlined.CheckCircle,
        testTag = "nav_tasks",
        supportsQuickCapture = true,
    ),
    CALENDAR(
        route = CalendarRoute,
        labelRes = R.string.nav_calendar,
        selectedIcon = Icons.Filled.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth,
        testTag = "nav_calendar",
        supportsQuickCapture = true,
    ),
    FOCUS(
        route = FocusRoute,
        labelRes = R.string.nav_focus,
        selectedIcon = Icons.Filled.Timer,
        unselectedIcon = Icons.Outlined.Timer,
        testTag = "nav_focus",
    ),
    HABITS(
        route = HabitsRoute,
        labelRes = R.string.nav_habits,
        selectedIcon = Icons.Filled.Repeat,
        unselectedIcon = Icons.Outlined.Repeat,
        testTag = "nav_habits",
    ),
    INSIGHTS(
        route = InsightsRoute,
        labelRes = R.string.nav_insights,
        selectedIcon = Icons.Filled.Insights,
        unselectedIcon = Icons.Outlined.Insights,
        testTag = "nav_insights",
    ),
}
