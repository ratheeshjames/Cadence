package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CadenceTheme
import com.studio.cadence.data.local.entity.TaskPriority

@Composable
fun priorityAccentColor(priority: TaskPriority): Color {
    val extended = CadenceTheme.extendedColors
    return when (priority) {
        TaskPriority.HIGH -> extended.priorityP1
        TaskPriority.MEDIUM -> extended.priorityP2
        TaskPriority.LOW -> extended.priorityP3
        TaskPriority.NONE -> extended.priorityP4
    }
}

@Composable
fun priorityContainerColor(priority: TaskPriority): Color {
    val extended = CadenceTheme.extendedColors
    return when (priority) {
        TaskPriority.HIGH -> extended.priorityP1Container
        TaskPriority.MEDIUM -> extended.priorityP2Container
        TaskPriority.LOW -> extended.priorityP3Container
        TaskPriority.NONE -> extended.priorityP4Container
    }
}
