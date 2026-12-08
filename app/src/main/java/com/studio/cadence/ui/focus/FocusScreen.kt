package com.studio.cadence.ui.focus

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.CadenceMotion
import com.example.ui.theme.CadenceNumericTextStyles
import com.example.ui.theme.tabular
import com.studio.cadence.data.local.entity.AmbientSoundscape
import com.studio.cadence.data.local.entity.FocusSessionType
import com.studio.cadence.data.local.entity.TaskEntity
import com.studio.cadence.ui.tasks.PomodoroPips
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FocusScreen(
    viewModel: FocusViewModel,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    var showTaskPickerSheet by remember { mutableStateOf(false) }
    var showSoundscapeSheet by remember { mutableStateOf(false) }
    var showStrictModeSheet by remember { mutableStateOf(false) }

    // Keep screen awake via FLAG_KEEP_SCREEN_ON while timer is active and setting enabled
    val keepAwake = state.isRunning && state.preferences.keepScreenAwake
    DisposableEffect(context, keepAwake) {
        val window = context.findActivity()?.window
        if (keepAwake) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Flip-Phone Accelerometer Sensor Detection (face-down Z < -7.5 m/s^2)
    val flipEnabled = state.preferences.flipToFocusEnabled
    DisposableEffect(context, flipEnabled) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = if (flipEnabled && accelerometer != null) {
            object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val z = event.values.getOrNull(2) ?: 0f
                    viewModel.onFaceDownSensorChanged(z < -7.5f)
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
            }.also {
                sensorManager.registerListener(it, accelerometer, SensorManager.SENSOR_DELAY_NORMAL)
            }
        } else {
            null
        }
        onDispose {
            if (listener != null) {
                sensorManager?.unregisterListener(listener)
            }
        }
    }

    val isStopwatch = state.sessionType == FocusSessionType.STOPWATCH
    val displayedSeconds = if (isStopwatch) state.elapsedSeconds else state.remainingSeconds
    val formattedClock = formatFocusClock(displayedSeconds)

    val rawProgress = if (isStopwatch) {
        (state.elapsedSeconds % 3600).toFloat() / 3600f
    } else if (state.targetSeconds > 0) {
        state.remainingSeconds.toFloat() / state.targetSeconds.toFloat()
    } else {
        0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress.coerceIn(0f, 1f),
        animationSpec = CadenceMotion.FloatSpring,
        label = "focus_ring_progress",
    )

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = "Focus",
                    style = MaterialTheme.typography.headlineSmall,
                )
            },
            actions = {
                IconButton(
                    onClick = { showSoundscapeSheet = true },
                    modifier = Modifier.testTag("focus_soundscape_sheet_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "Ambient soundscapes",
                        tint = if (state.preferences.selectedSoundscape != AmbientSoundscape.NONE) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                IconButton(
                    onClick = { showStrictModeSheet = true },
                    modifier = Modifier.testTag("focus_strict_mode_sheet_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Strict focus mode",
                        tint = if (state.preferences.strictModeEnabled) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("focus_settings_button"),
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Active Task Selector Pill
            item(key = "active_task_selector_pill") {
                val pinned = state.pinnedTask
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = if (pinned != null) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .clickable { showTaskPickerSheet = true }
                        .testTag("focus_task_selector_pill"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TaskAlt,
                            contentDescription = null,
                            tint = if (pinned != null) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(20.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = pinned?.title ?: "Free Focus Session",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (pinned != null) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (pinned != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    PomodoroPips(
                                        completed = pinned.completedPomodoros,
                                        estimated = pinned.estimatedPomodoros,
                                    )
                                    Text(
                                        text = "${pinned.completedPomodoros}/${pinned.estimatedPomodoros}",
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
                                    )
                                }
                            } else {
                                Text(
                                    text = "Tap to pin a pending task",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (pinned != null) {
                            IconButton(
                                onClick = { viewModel.selectPinnedTask(null) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Unpin task",
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 4-Mode Switcher: Pomodoro | Short Break | Long Break | Stopwatch
            item(key = "mode_switcher") {
                val modes = listOf(
                    FocusSessionType.POMODORO to "Focus",
                    FocusSessionType.SHORT_BREAK to "Short",
                    FocusSessionType.LONG_BREAK to "Long",
                    FocusSessionType.STOPWATCH to "Watch",
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    modes.forEachIndexed { index, (type, label) ->
                        SegmentedButton(
                            selected = state.sessionType == type,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.selectSessionType(type)
                            },
                            shape = SegmentedButtonDefaults.itemShape(index, modes.size),
                            modifier = Modifier.testTag("focus_mode_${type.name.lowercase()}"),
                        ) {
                            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            // Completion toast banner
            if (state.lastCompletedMessage != null) {
                item(key = "completed_banner") {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = state.lastCompletedMessage.orEmpty(),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = viewModel::dismissCompletedBanner,
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Dismiss message",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Circular Tabular Countdown Ring
            item(key = "timer_ring") {
                val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                val activeColor = when (state.sessionType) {
                    FocusSessionType.POMODORO -> MaterialTheme.colorScheme.tertiary
                    FocusSessionType.STOPWATCH -> MaterialTheme.colorScheme.primary
                    FocusSessionType.SHORT_BREAK,
                    FocusSessionType.LONG_BREAK,
                    -> MaterialTheme.colorScheme.secondary
                }

                Box(
                    modifier = Modifier
                        .widthIn(max = 272.dp)
                        .fillMaxWidth(0.75f)
                        .aspectRatio(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 12.dp.toPx()
                        val inset = strokePx / 2f
                        val arcSize = Size(size.width - strokePx, size.height - strokePx)
                        val topLeft = Offset(inset, inset)

                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round),
                        )

                        drawArc(
                            color = activeColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round),
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = when (state.sessionType) {
                                FocusSessionType.POMODORO -> "DEEP WORK"
                                FocusSessionType.SHORT_BREAK -> "SHORT BREAK"
                                FocusSessionType.LONG_BREAK -> "LONG BREAK"
                                FocusSessionType.STOPWATCH -> "STOPWATCH"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = activeColor,
                        )
                        Text(
                            text = formattedClock,
                            style = CadenceNumericTextStyles.TimerHero,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("focus_timer_display"),
                        )
                        if (state.completedPomodorosInCycle > 0) {
                            Text(
                                text = "Cycle ${state.completedPomodorosInCycle % 4}/4",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Quick Pomodoro Duration Presets
            if (state.sessionType == FocusSessionType.POMODORO) {
                item(key = "presets") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        listOf(15, 25, 45, 60).forEach { mins ->
                            FilterChip(
                                selected = state.targetSeconds == mins * 60,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.selectPomodoroPresetMinutes(mins)
                                },
                                label = {
                                    Text("${mins}m", style = MaterialTheme.typography.labelMedium.tabular())
                                },
                                modifier = Modifier.testTag("focus_preset_${mins}m"),
                            )
                        }
                    }
                }
            }

            // Start / Pause / Reset / Skip / Log Controls
            item(key = "controls") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilledTonalIconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.resetTimer()
                        },
                        modifier = Modifier
                            .size(50.dp)
                            .testTag("focus_reset_button"),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reset timer")
                    }

                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.toggleRunning()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary,
                        ),
                        modifier = Modifier
                            .height(52.dp)
                            .widthIn(min = 148.dp)
                            .testTag("focus_start_pause_button"),
                    ) {
                        Icon(
                            imageVector = if (state.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (state.isRunning) "Pause" else "Start")
                    }

                    FilledTonalIconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.skipPhase()
                        },
                        modifier = Modifier
                            .size(50.dp)
                            .testTag("focus_skip_button"),
                    ) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Skip phase")
                    }
                }
            }

            if (state.elapsedSeconds > 0) {
                item(key = "log_early_btn") {
                    OutlinedButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.logCurrentSessionAndComplete()
                        },
                        modifier = Modifier.testTag("focus_log_session_button"),
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Finish & Log Session")
                    }
                }
            }

            // Quick Action Row: Soundscape Sheet + Strict Mode Sheet + Continuous Mode Toggle
            item(key = "focus_feature_cards") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .weight(1f)
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { showSoundscapeSheet = true }
                                .testTag("focus_open_soundscapes_card"),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text("Soundscape", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = state.preferences.selectedSoundscape.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .weight(1f)
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { showStrictModeSheet = true }
                                .testTag("focus_open_strict_card"),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = if (state.preferences.strictModeEnabled) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                                Text("Strict Mode", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = if (state.preferences.strictModeEnabled) {
                                        "Active • ${state.distractionCount} alerts"
                                    } else {
                                        "Off • Configure"
                                    },
                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AllInclusive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Continuous Auto-Advance", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Automatically flow between Focus and Break cycles",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = state.preferences.continuousPomodoroMode,
                                onCheckedChange = viewModel::setContinuousMode,
                                modifier = Modifier.testTag("focus_continuous_switch"),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTaskPickerSheet) {
        TaskPickerModalSheet(
            pendingTasks = state.pendingTasks,
            selectedTaskId = state.pinnedTask?.id,
            onSelectTask = { taskId ->
                viewModel.selectPinnedTask(taskId)
                showTaskPickerSheet = false
            },
            onDismiss = { showTaskPickerSheet = false },
        )
    }

    if (showSoundscapeSheet) {
        AmbientSoundscapeModalSheet(
            selected = state.preferences.selectedSoundscape,
            isPreviewPlaying = state.isSoundPreviewActive || state.isRunning,
            onSelect = viewModel::selectSoundscape,
            onTogglePreview = viewModel::toggleSoundPreview,
            onDismiss = { showSoundscapeSheet = false },
        )
    }

    if (showStrictModeSheet) {
        StrictFocusModeModalSheet(
            strictModeEnabled = state.preferences.strictModeEnabled,
            keepScreenAwake = state.preferences.keepScreenAwake,
            exitWarningEnabled = state.preferences.strictExitWarningEnabled,
            flipToFocusEnabled = state.preferences.flipToFocusEnabled,
            isFaceDown = state.isDeviceFaceDown,
            distractionCount = state.distractionCount,
            onToggleStrict = viewModel::setStrictModeEnabled,
            onToggleKeepAwake = viewModel::setKeepScreenAwake,
            onToggleExitWarning = viewModel::setStrictExitWarningEnabled,
            onToggleFlipToFocus = viewModel::setFlipToFocusEnabled,
            onResetDistractions = viewModel::resetDistractionCounter,
            onDismiss = { showStrictModeSheet = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskPickerModalSheet(
    pendingTasks: List<TaskEntity>,
    selectedTaskId: String?,
    onSelectTask: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Pin Focus Task", style = MaterialTheme.typography.titleLarge)

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = if (selectedTaskId == null) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable { onSelectTask(null) },
            ) {
                Text(
                    text = "Free Focus Session (unlinked)",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(14.dp),
                )
            }

            if (pendingTasks.isEmpty()) {
                Text(
                    text = "No pending tasks available.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.height(280.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(pendingTasks, key = { it.id }) { task ->
                        val selected = task.id == selectedTaskId
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = if (selected) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onSelectTask(task.id) },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${task.emoji?.let { "$it " } ?: ""}${task.title}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${task.completedPomodoros}/${task.estimatedPomodoros}",
                                    style = MaterialTheme.typography.labelMedium.tabular(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AmbientSoundscapeModalSheet(
    selected: AmbientSoundscape,
    isPreviewPlaying: Boolean,
    onSelect: (AmbientSoundscape) -> Unit,
    onTogglePreview: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text("Ambient Soundscapes", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "100% offline procedural audio engine",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (selected != AmbientSoundscape.NONE) {
                    FilledTonalButton(
                        onClick = onTogglePreview,
                        modifier = Modifier.testTag("soundscape_preview_button"),
                    ) {
                        Text(if (isPreviewPlaying) "Mute" else "Preview")
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp),
            ) {
                items(AmbientSoundscape.entries, key = { it.name }) { soundscape ->
                    val isSelected = selected == soundscape
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { onSelect(soundscape) }
                            .testTag("soundscape_tile_${soundscape.name.lowercase()}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = soundscapeIcon(soundscape),
                                contentDescription = null,
                                tint = if (isSelected) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = soundscape.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StrictFocusModeModalSheet(
    strictModeEnabled: Boolean,
    keepScreenAwake: Boolean,
    exitWarningEnabled: Boolean,
    flipToFocusEnabled: Boolean,
    isFaceDown: Boolean,
    distractionCount: Int,
    onToggleStrict: (Boolean) -> Unit,
    onToggleKeepAwake: (Boolean) -> Unit,
    onToggleExitWarning: (Boolean) -> Unit,
    onToggleFlipToFocus: (Boolean) -> Unit,
    onResetDistractions: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Strict Focus Mode", style = MaterialTheme.typography.titleLarge)

            StrictToggleRow(
                title = "Enable Strict Mode",
                subtitle = "Lock navigation while a deep-work session is active",
                checked = strictModeEnabled,
                onCheckedChange = onToggleStrict,
                testTag = "strict_mode_master_switch",
            )
            StrictToggleRow(
                title = "Keep Screen Awake",
                subtitle = "Prevent display sleep while timer is running",
                checked = keepScreenAwake,
                onCheckedChange = onToggleKeepAwake,
                testTag = "strict_keep_awake_switch",
            )
            StrictToggleRow(
                title = "Exit-Attempt Warning Dialog",
                subtitle = "Require confirmation before leaving Focus mid-session",
                checked = exitWarningEnabled,
                onCheckedChange = onToggleExitWarning,
                testTag = "strict_exit_warning_switch",
            )
            StrictToggleRow(
                title = "Flip-Phone Sensor Trigger",
                subtitle = if (flipToFocusEnabled && isFaceDown) {
                    "Face-down detected — focus engaged"
                } else {
                    "Place phone face-down to start focus via accelerometer"
                },
                checked = flipToFocusEnabled,
                onCheckedChange = onToggleFlipToFocus,
                testTag = "strict_flip_sensor_switch",
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text("Distraction Counter", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "$distractionCount exit/pickup attempts recorded",
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(
                    onClick = onResetDistractions,
                    enabled = distractionCount > 0,
                ) {
                    Text("Reset")
                }
            }
        }
    }
}

@Composable
private fun StrictToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}

private fun soundscapeIcon(soundscape: AmbientSoundscape): ImageVector = when (soundscape) {
    AmbientSoundscape.NONE -> Icons.Rounded.VolumeOff
    AmbientSoundscape.BROWN_NOISE,
    AmbientSoundscape.PINK_NOISE,
    AmbientSoundscape.WHITE_NOISE,
    -> Icons.Rounded.GraphicEq
    AmbientSoundscape.RAIN -> Icons.Rounded.WaterDrop
    AmbientSoundscape.OCEAN_WAVES -> Icons.Rounded.Waves
    AmbientSoundscape.FOREST_WIND -> Icons.Rounded.Air
    AmbientSoundscape.FIREPLACE -> Icons.Rounded.LocalFireDepartment
    AmbientSoundscape.METRONOME -> Icons.Rounded.MusicNote
}

private fun formatFocusClock(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val h = safe / 3600
    val m = (safe % 3600) / 60
    val s = safe % 60
    return if (h > 0) {
        String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%02d:%02d", m, s)
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
