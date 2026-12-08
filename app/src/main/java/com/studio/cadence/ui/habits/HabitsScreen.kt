package com.studio.cadence.ui.habits

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.CadenceMotion
import com.example.ui.theme.tabular
import com.studio.cadence.data.local.entity.HabitEntity
import com.studio.cadence.platform.CadenceReminderScheduler
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitsScreen(
    viewModel: HabitsViewModel,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var showCreateEditSheet by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = "Habits",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = state.selectedDate.format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.US)),
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            actions = {
                IconButton(
                    onClick = {
                        editingHabit = null
                        showCreateEditSheet = true
                    },
                    modifier = Modifier.testTag("habits_add_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Create new habit")
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("habits_settings_button"),
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        )

        // Interactive 7-Day Calendar Strip for inspection & back-fill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            state.weekDays.forEach { dayStatus ->
                val isSelected = dayStatus.date == state.selectedDate
                val isToday = dayStatus.date == LocalDate.now()
                val allDone = dayStatus.scheduledCount > 0 && dayStatus.completedCount >= dayStatus.scheduledCount
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = when {
                        isSelected -> MaterialTheme.colorScheme.primary
                        isToday -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    modifier = Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.medium)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.selectDate(dayStatus.date)
                        }
                        .testTag("habit_day_${dayStatus.date}"),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = dayStatus.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US).take(3),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                        Text(
                            text = dayStatus.date.dayOfMonth.toString(),
                            style = MaterialTheme.typography.titleSmall.tabular(),
                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        allDone -> if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.tertiary
                                        dayStatus.completedCount > 0 -> if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.6f) else MaterialTheme.colorScheme.primary
                                        else -> Color.Transparent
                                    },
                                ),
                        )
                    }
                }
            }
        }

        if (state.totalHabits == 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 360.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.size(64.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Repeat,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                    Text(
                        text = "Build durable daily rituals",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = "Track simple check-ins or quantitative goals like water cups, pages read, or mobility minutes.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = {
                            editingHabit = null
                            showCreateEditSheet = true
                        },
                        modifier = Modifier.testTag("habits_empty_create_cta"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Create First Habit")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .align(Alignment.CenterHorizontally),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                state.groups.forEach { group ->
                    item(key = "cat_${group.category}") {
                        Text(
                            text = group.category,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                        )
                    }

                    items(group.items, key = { it.habit.id }) { cardItem ->
                        HabitTrackerCard(
                            item = cardItem,
                            onEdit = {
                                editingHabit = cardItem.habit
                                showCreateEditSheet = true
                            },
                            onToggleSingle = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.toggleSingleHabit(cardItem)
                            },
                            onIncrement = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.incrementHabit(cardItem.habit, 1f)
                            },
                            onDecrement = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.incrementHabit(cardItem.habit, -1f)
                            },
                        )
                    }
                }
            }
        }
    }

    if (showCreateEditSheet) {
        CreateEditHabitSheet(
            initial = editingHabit,
            onDismiss = { showCreateEditSheet = false },
            onSave = { saved ->
                viewModel.saveHabit(saved)
                val reqCode = 5000 + (saved.id.hashCode() and 0x0FFF)
                if (saved.reminderTimeMinutes != null) {
                    CadenceReminderScheduler.scheduleDailyReminder(
                        context = context,
                        minutesOfDay = saved.reminderTimeMinutes,
                        title = "${saved.emoji.ifBlank { "✨" }} ${saved.title}",
                        body = "Time to log your habit in Cadence.",
                        requestCode = reqCode,
                    )
                } else {
                    CadenceReminderScheduler.cancelReminder(context, reqCode)
                }
                showCreateEditSheet = false
            },
            onDelete = editingHabit?.let { toDelete ->
                {
                    val reqCode = 5000 + (toDelete.id.hashCode() and 0x0FFF)
                    CadenceReminderScheduler.cancelReminder(context, reqCode)
                    viewModel.deleteHabit(toDelete.id)
                    showCreateEditSheet = false
                }
            },
        )
    }
}

@Composable
private fun HabitTrackerCard(
    item: HabitCardItem,
    onEdit: () -> Unit,
    onToggleSingle: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
) {
    val habit = item.habit
    val accentColor = remember(habit.colorHex) {
        runCatching { Color(android.graphics.Color.parseColor(habit.colorHex)) }
            .getOrElse { Color(0xFF2B3A67) }
    }
    val progress = (item.recordedValue / habit.targetValue.coerceAtLeast(1f)).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = CadenceMotion.FloatSpring,
        label = "habit_progress",
    )
    val isQuantitative = habit.targetValue > 1f || habit.unitLabel.isNotBlank()

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onEdit)
            .testTag("habit_card_${habit.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Custom Emoji Badge
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.16f),
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = habit.emoji.ifBlank { "✨" },
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = habit.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = if (item.currentStreak > 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "${item.currentStreak}d streak",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "${item.totalCompletedDays} total",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = MaterialTheme.colorScheme.outline,
                        )
                        if (!item.isScheduledOnSelectedDate) {
                            Text(
                                text = "Rest day",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline,
                            )
                        }
                    }
                }

                if (isQuantitative) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (item.recordedValue > 0f) {
                            FilledTonalIconButton(
                                onClick = onDecrement,
                                modifier = Modifier.size(38.dp),
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease ${habit.title}", modifier = Modifier.size(18.dp))
                            }
                        }
                        FilledTonalIconButton(
                            onClick = onIncrement,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("habit_increment_${habit.id}"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increment ${habit.title}")
                        }
                    }
                } else {
                    // Single-Tap Completion Ring
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onToggleSingle)
                            .testTag("habit_ring_${habit.id}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                        Canvas(modifier = Modifier.size(38.dp)) {
                            val stroke = 3.5.dp.toPx()
                            drawArc(
                                color = trackColor,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = stroke, cap = StrokeCap.Round),
                            )
                            drawArc(
                                color = accentColor,
                                startAngle = -90f,
                                sweepAngle = 360f * animatedProgress,
                                useCenter = false,
                                style = Stroke(width = stroke, cap = StrokeCap.Round),
                            )
                        }
                        if (item.isCompletedOnSelectedDate) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Completed ${habit.title}",
                                tint = accentColor,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            if (isQuantitative) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        val unitSuffix = if (habit.unitLabel.isNotBlank()) " ${habit.unitLabel}" else ""
                        Text(
                            text = "${formatQty(item.recordedValue)} / ${formatQty(habit.targetValue)}$unitSuffix",
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = if (item.isCompletedOnSelectedDate) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "${(progress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        color = accentColor,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CreateEditHabitSheet(
    initial: HabitEntity?,
    onDismiss: () -> Unit,
    onSave: (HabitEntity) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val emojiOptions = remember { listOf("💧", "📖", "🏃", "🧘", "💪", "🌿", "✍️", "🛌", "🎯", "🧠") }
    val colorOptions = remember {
        listOf("#2B3A67", "#C2593B", "#2E7D32", "#00695C", "#6A1B9A", "#B71C1C", "#EF6C00", "#1565C0")
    }
    val categoryPresets = remember { listOf("Health", "Mindfulness", "Learning", "Fitness", "General") }

    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var emoji by remember(initial) { mutableStateOf(initial?.emoji?.ifBlank { "💧" } ?: "💧") }
    var colorHex by remember(initial) { mutableStateOf(initial?.colorHex ?: "#2B3A67") }
    var category by remember(initial) { mutableStateOf(initial?.category ?: "General") }
    var targetText by remember(initial) { mutableStateOf(formatQty(initial?.targetValue ?: 1f)) }
    var unitLabel by remember(initial) { mutableStateOf(initial?.unitLabel.orEmpty()) }
    var daysMask by remember(initial) { mutableIntStateOf(initial?.frequencyDaysMask ?: HabitEntity.ALL_DAYS_MASK) }
    var reminderMinutes by remember(initial) { mutableStateOf(initial?.reminderTimeMinutes) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .imePadding()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (initial == null) "New Habit" else "Edit Habit",
                    style = MaterialTheme.typography.headlineSmall,
                )
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete habit",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Habit title") },
                placeholder = { Text("e.g. Drink Water, Read Non-Fiction") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("habit_title_input"),
            )

            Text("Emoji", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(emojiOptions) { item ->
                    FilterChip(
                        selected = emoji == item,
                        onClick = { emoji = item },
                        label = { Text(item) },
                    )
                }
            }

            Text("Accent Color", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                colorOptions.forEach { hex ->
                    val swatch = remember(hex) { Color(android.graphics.Color.parseColor(hex)) }
                    val selected = colorHex.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .then(
                                if (selected) {
                                    Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                } else {
                                    Modifier
                                },
                            )
                            .clickable { colorHex = hex },
                    )
                }
            }

            Text("Category", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                categoryPresets.forEach { preset ->
                    FilterChip(
                        selected = category.equals(preset, ignoreCase = true),
                        onClick = { category = preset },
                        label = { Text(preset) },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Daily Target") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("habit_target_input"),
                )
                OutlinedTextField(
                    value = unitLabel,
                    onValueChange = { unitLabel = it },
                    label = { Text("Unit (optional)") },
                    placeholder = { Text("Cups, Pages") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("habit_unit_input"),
                )
            }

            Text("Active Weekdays", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            val weekdays = listOf(
                HabitEntity.MONDAY_BIT to "M",
                HabitEntity.TUESDAY_BIT to "T",
                HabitEntity.WEDNESDAY_BIT to "W",
                HabitEntity.THURSDAY_BIT to "T",
                HabitEntity.FRIDAY_BIT to "F",
                HabitEntity.SATURDAY_BIT to "S",
                HabitEntity.SUNDAY_BIT to "S",
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                weekdays.forEach { (bit, label) ->
                    val enabled = (daysMask and bit) != 0
                    Surface(
                        shape = CircleShape,
                        color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(CircleShape)
                            .clickable {
                                val next = if (enabled) daysMask and bit.inv() else daysMask or bit
                                if (next != 0) daysMask = next
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (enabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Text("Daily Reminder", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val times = listOf(
                    null to "Off",
                    8 * 60 to "08:00",
                    12 * 60 to "12:00",
                    18 * 60 to "18:00",
                    21 * 60 to "21:00",
                )
                times.forEach { (mins, label) ->
                    FilterChip(
                        selected = reminderMinutes == mins,
                        onClick = { reminderMinutes = mins },
                        leadingIcon = if (mins != null && reminderMinutes == mins) {
                            { Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(15.dp)) }
                        } else {
                            null
                        },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium.tabular()) },
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                ) { Text("Cancel") }

                Button(
                    onClick = {
                        val target = targetText.toFloatOrNull()?.coerceAtLeast(1f) ?: 1f
                        val entity = (initial ?: HabitEntity(title = title.trim())).copy(
                            title = title.trim(),
                            emoji = emoji,
                            colorHex = colorHex,
                            category = category,
                            targetValue = target,
                            unitLabel = unitLabel.trim(),
                            frequencyDaysMask = daysMask,
                            reminderTimeMinutes = reminderMinutes,
                        )
                        onSave(entity)
                    },
                    enabled = title.isNotBlank(),
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("habit_save_button"),
                ) { Text("Save Habit") }
            }
        }
    }
}

private fun formatQty(value: Float): String =
    if (value % 1f == 0f) value.toInt().toString() else String.format(Locale.US, "%.1f", value)
