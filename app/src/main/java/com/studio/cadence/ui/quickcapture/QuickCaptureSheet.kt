package com.studio.cadence.ui.quickcapture

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ui.components.priorityAccentColor
import com.example.ui.components.priorityContainerColor
import com.example.ui.theme.CadenceMotion
import com.example.ui.theme.tabular
import com.studio.cadence.data.local.entity.ProjectEntity
import com.studio.cadence.data.local.entity.TagEntity
import com.studio.cadence.data.local.entity.TaskPriority
import com.studio.cadence.domain.parser.ParsedTaskDraft
import com.studio.cadence.domain.parser.TaskInputParser
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class QuickAccessoryPanel {
    NONE,
    DATE_TIME,
    RECURRENCE,
    PRIORITY,
    PROJECT_TAGS,
    POMODORO,
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickCaptureSheet(
    projects: List<ProjectEntity>,
    tags: List<TagEntity>,
    defaultDate: LocalDate? = null,
    defaultTimeMinutes: Int? = null,
    onDismiss: () -> Unit,
    onSubmitDrafts: (List<ParsedTaskDraft>) -> Unit,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusRequester = remember { FocusRequester() }
    val zoneId = remember { ZoneId.systemDefault() }

    var rawText by remember { mutableStateOf("") }
    var activePanel by remember { mutableStateOf(QuickAccessoryPanel.NONE) }
    var showDatePicker by remember { mutableStateOf(false) }

    // Manual accessory overrides layered onto parsed drafts
    var overrideDate by remember { mutableStateOf<LocalDate?>(defaultDate) }
    var overrideTimeMinutes by remember { mutableStateOf<Int?>(defaultTimeMinutes) }
    var overrideRecurrenceRule by remember { mutableStateOf<String?>(null) }
    var overrideRepeatFromCompletion by remember { mutableStateOf(false) }
    var overridePriority by remember { mutableStateOf<TaskPriority?>(null) }
    var overrideUrgent by remember { mutableStateOf<Boolean?>(null) }
    var overrideImportant by remember { mutableStateOf<Boolean?>(null) }
    var overrideProjectName by remember { mutableStateOf<String?>(null) }
    var overrideTags by remember { mutableStateOf<Set<String>>(emptySet()) }
    var overridePomodoros by remember { mutableStateOf<Int?>(null) }
    var customTagInput by remember { mutableStateOf("") }

    // Voice dictation state
    var isVoiceMode by remember { mutableStateOf(false) }
    var isListening by remember { mutableStateOf(false) }
    var voicePartialText by remember { mutableStateOf("") }
    var voiceStatusMessage by remember { mutableStateOf<String?>(null) }
    val amplitudeHistory = remember { mutableStateListOf<Float>().apply { repeat(28) { add(0.12f) } } }
    var excludedDraftIndices by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var voiceSessionGeneration by remember { mutableIntStateOf(0) }

    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else {
            null
        }
    }

    fun startSpeechListening() {
        val recognizer = speechRecognizer ?: run {
            voiceStatusMessage = "Speech recognition service is unavailable on this device."
            isVoiceMode = false
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        voiceStatusMessage = "Listening — speak one or more tasks separated by pauses."
        isListening = true
        runCatching { recognizer.startListening(intent) }.onFailure {
            isListening = false
            voiceStatusMessage = "Unable to start microphone capture."
        }
    }

    fun stopSpeechListening() {
        isListening = false
        isVoiceMode = false
        voicePartialText = ""
        runCatching { speechRecognizer?.stopListening() }
    }

    DisposableEffect(speechRecognizer) {
        speechRecognizer?.setRecognitionListener(
            object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListening = true
                    voiceStatusMessage = "Listening… speak naturally"
                }

                override fun onBeginningOfSpeech() {}

                override fun onRmsChanged(rmsdB: Float) {
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.10f, 1.0f)
                    if (amplitudeHistory.size >= 28) {
                        amplitudeHistory.removeAt(0)
                    }
                    amplitudeHistory.add(normalized)
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    isListening = false
                }

                override fun onError(error: Int) {
                    isListening = false
                    if (isVoiceMode && (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)) {
                        // Continuous multi-sentence dictation: restart seamlessly while voice mode is active
                        voiceSessionGeneration += 1
                    } else if (error != SpeechRecognizer.ERROR_CLIENT) {
                        voiceStatusMessage = "Voice capture paused (code $error). Tap mic to resume."
                        isVoiceMode = false
                    }
                }

                override fun onResults(results: Bundle?) {
                    isListening = false
                    val spoken = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    voicePartialText = ""
                    if (spoken.isNotEmpty()) {
                        rawText = if (rawText.isBlank()) {
                            spoken
                        } else {
                            val sep = if (rawText.trimEnd().endsWith(".")) " " else ". "
                            rawText.trimEnd() + sep + spoken
                        }
                        excludedDraftIndices = emptySet()
                    }
                    if (isVoiceMode) {
                        voiceSessionGeneration += 1
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    voicePartialText = partial
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            },
        )
        onDispose {
            runCatching { speechRecognizer?.destroy() }
        }
    }

    LaunchedEffect(voiceSessionGeneration) {
        if (voiceSessionGeneration > 0 && isVoiceMode) {
            startSpeechListening()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            isVoiceMode = true
            startSpeechListening()
        } else {
            voiceStatusMessage = "Microphone permission is required for voice dictation."
        }
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    // Parse raw input in real time and layer manual accessory overrides
    val rawParsedDrafts by remember(
        rawText,
        overrideDate,
        overrideTimeMinutes,
        overrideRecurrenceRule,
        overrideRepeatFromCompletion,
        overridePriority,
        overrideUrgent,
        overrideImportant,
        overrideProjectName,
        overrideTags,
        overridePomodoros,
    ) {
        derivedStateOf {
            TaskInputParser.parseAll(rawText).map { draft ->
                val finalDate = draft.dueDate ?: overrideDate
                val finalDateMillis = draft.dueDateEpochMillis
                    ?: finalDate?.atStartOfDay(zoneId)?.toInstant()?.toEpochMilli()
                val finalPriority = if (draft.priority != TaskPriority.NONE) {
                    draft.priority
                } else {
                    overridePriority ?: TaskPriority.NONE
                }
                val finalUrgent = overrideUrgent ?: finalPriority.defaultUrgent()
                val finalImportant = overrideImportant ?: finalPriority.defaultImportant()
                val finalRecurrence = draft.recurrenceRule ?: overrideRecurrenceRule
                val finalRepeatCompletion = draft.repeatFromCompletion || overrideRepeatFromCompletion
                val finalProject = draft.projectName ?: overrideProjectName
                val finalTags = (draft.tagNames + overrideTags).distinct()
                val finalPomodoros = if (draft.estimatedPomodoros > 1) {
                    draft.estimatedPomodoros
                } else {
                    overridePomodoros ?: draft.estimatedPomodoros
                }
                draft.copy(
                    priority = finalPriority,
                    isUrgent = finalUrgent,
                    isImportant = finalImportant,
                    dueDate = finalDate,
                    dueDateEpochMillis = finalDateMillis,
                    dueTimeMinutes = draft.dueTimeMinutes ?: overrideTimeMinutes,
                    recurrenceRule = finalRecurrence,
                    repeatFromCompletion = finalRepeatCompletion,
                    projectName = finalProject,
                    tagNames = finalTags,
                    estimatedPomodoros = finalPomodoros,
                )
            }
        }
    }

    val activeDrafts = remember(rawParsedDrafts, excludedDraftIndices) {
        rawParsedDrafts.filterIndexed { index, _ -> index !in excludedDraftIndices }
    }

    fun submitAll() {
        if (activeDrafts.isEmpty()) return
        stopSpeechListening()
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        onSubmitDrafts(activeDrafts)
        onDismiss()
    }

    ModalBottomSheet(
        onDismissRequest = {
            stopSpeechListening()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .imePadding()
                .navigationBarsPadding()
                .animateContentSize(CadenceMotion.SizeSpring),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header row with title + Voice Dictation toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Quick Capture",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                FilledTonalIconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (isVoiceMode || isListening) {
                            stopSpeechListening()
                        } else {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) {
                                isVoiceMode = true
                                startSpeechListening()
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = if (isVoiceMode) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        contentColor = if (isVoiceMode) {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                    ),
                    modifier = Modifier.testTag("quick_capture_voice_button"),
                ) {
                    Icon(
                        imageVector = if (isVoiceMode) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = if (isVoiceMode) "Stop voice dictation" else "Start voice dictation",
                    )
                }
            }

            // Live Audio Amplitude Waveform Bar when voice dictation is active
            AnimatedVisibility(visible = isVoiceMode || voiceStatusMessage != null) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (isVoiceMode) {
                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = voicePartialText.ifBlank {
                                    voiceStatusMessage ?: "Listening..."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        if (isVoiceMode) {
                            VoiceWaveformBar(
                                amplitudes = amplitudeHistory,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                                    .testTag("voice_waveform_bar"),
                            )
                        }
                    }
                }
            }

            // Auto-focused NL Input Field
            OutlinedTextField(
                value = rawText,
                onValueChange = {
                    rawText = it
                    excludedDraftIndices = emptySet()
                },
                placeholder = {
                    Text("e.g. Ship v2 release tomorrow at 4pm p1 #Launch @android ~3p")
                },
                minLines = 2,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submitAll() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .testTag("quick_capture_input"),
            )

            // Live Token Highlight Pills for primary draft
            val previewDraft = activeDrafts.firstOrNull()
            if (previewDraft != null) {
                LiveTokenHighlightRow(draft = previewDraft)
            }

            // Multi-sentence reviewable cards when capturing multiple tasks
            if (rawParsedDrafts.size > 1) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Review ${activeDrafts.size} captured tasks",
                        style = MaterialTheme.typography.labelLarge.tabular(),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    rawParsedDrafts.forEachIndexed { index, draft ->
                        if (index !in excludedDraftIndices) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = draft.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val summaryParts = buildList {
                                            draft.dueDate?.let { add(it.format(DateTimeFormatter.ofPattern("MMM d"))) }
                                            draft.dueTimeMinutes?.let { add(formatMinutes(it)) }
                                            if (draft.priority != TaskPriority.NONE) add(draft.priority.flagCode)
                                            draft.projectName?.let { add("#$it") }
                                            if (draft.estimatedPomodoros > 1) add("~${draft.estimatedPomodoros}p")
                                        }
                                        if (summaryParts.isNotEmpty()) {
                                            Text(
                                                text = summaryParts.joinToString(" • "),
                                                style = MaterialTheme.typography.labelSmall.tabular(),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { excludedDraftIndices = excludedDraftIndices + index },
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove captured task",
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick-Tap Accessory Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
            ) {
                item(key = "acc_date") {
                    FilterChip(
                        selected = activePanel == QuickAccessoryPanel.DATE_TIME || overrideDate != null || overrideTimeMinutes != null,
                        onClick = {
                            activePanel = if (activePanel == QuickAccessoryPanel.DATE_TIME) QuickAccessoryPanel.NONE else QuickAccessoryPanel.DATE_TIME
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = {
                            Text(
                                text = overrideDate?.format(DateTimeFormatter.ofPattern("MMM d"))
                                    ?: "Date & Time",
                                style = MaterialTheme.typography.labelMedium.tabular(),
                            )
                        },
                        modifier = Modifier.testTag("accessory_date_chip"),
                    )
                }

                item(key = "acc_repeat") {
                    FilterChip(
                        selected = activePanel == QuickAccessoryPanel.RECURRENCE || overrideRecurrenceRule != null,
                        onClick = {
                            activePanel = if (activePanel == QuickAccessoryPanel.RECURRENCE) QuickAccessoryPanel.NONE else QuickAccessoryPanel.RECURRENCE
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Repeat, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = {
                            Text(overrideRecurrenceRule?.let { formatRecurrenceShort(it) } ?: "Repeat")
                        },
                        modifier = Modifier.testTag("accessory_repeat_chip"),
                    )
                }

                item(key = "acc_priority") {
                    FilterChip(
                        selected = activePanel == QuickAccessoryPanel.PRIORITY || overridePriority != null,
                        onClick = {
                            activePanel = if (activePanel == QuickAccessoryPanel.PRIORITY) QuickAccessoryPanel.NONE else QuickAccessoryPanel.PRIORITY
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(overridePriority?.flagCode ?: "Priority") },
                        modifier = Modifier.testTag("accessory_priority_chip"),
                    )
                }

                item(key = "acc_project") {
                    FilterChip(
                        selected = activePanel == QuickAccessoryPanel.PROJECT_TAGS || overrideProjectName != null || overrideTags.isNotEmpty(),
                        onClick = {
                            activePanel = if (activePanel == QuickAccessoryPanel.PROJECT_TAGS) QuickAccessoryPanel.NONE else QuickAccessoryPanel.PROJECT_TAGS
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(overrideProjectName?.let { "#$it" } ?: "Project & Tags") },
                        modifier = Modifier.testTag("accessory_project_chip"),
                    )
                }

                item(key = "acc_pomodoro") {
                    FilterChip(
                        selected = activePanel == QuickAccessoryPanel.POMODORO || overridePomodoros != null,
                        onClick = {
                            activePanel = if (activePanel == QuickAccessoryPanel.POMODORO) QuickAccessoryPanel.NONE else QuickAccessoryPanel.POMODORO
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = {
                            Text(
                                text = "~${overridePomodoros ?: 1}p",
                                style = MaterialTheme.typography.labelMedium.tabular(),
                            )
                        },
                        modifier = Modifier.testTag("accessory_pomodoro_chip"),
                    )
                }
            }

            // Expandable Accessory Panel Content
            AnimatedVisibility(visible = activePanel != QuickAccessoryPanel.NONE) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        when (activePanel) {
                            QuickAccessoryPanel.DATE_TIME -> {
                                val today = LocalDate.now()
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = overrideDate == today,
                                        onClick = { overrideDate = today },
                                        label = { Text("Today") },
                                    )
                                    FilterChip(
                                        selected = overrideDate == today.plusDays(1),
                                        onClick = { overrideDate = today.plusDays(1) },
                                        label = { Text("Tomorrow") },
                                    )
                                    FilterChip(
                                        selected = overrideDate == today.plusWeeks(1),
                                        onClick = { overrideDate = today.plusWeeks(1) },
                                        label = { Text("Next Week") },
                                    )
                                    AssistChip(
                                        onClick = { showDatePicker = true },
                                        label = { Text("Pick Date...") },
                                    )
                                    if (overrideDate != null) {
                                        TextButton(onClick = { overrideDate = null }) { Text("Clear") }
                                    }
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(9 * 60 to "09:00", 13 * 60 to "13:00", 17 * 60 to "17:00", 20 * 60 to "20:00").forEach { (mins, label) ->
                                        FilterChip(
                                            selected = overrideTimeMinutes == mins,
                                            onClick = {
                                                overrideTimeMinutes = if (overrideTimeMinutes == mins) null else mins
                                            },
                                            label = { Text(label, style = MaterialTheme.typography.labelMedium.tabular()) },
                                        )
                                    }
                                }
                            }

                            QuickAccessoryPanel.RECURRENCE -> {
                                val rules = listOf(
                                    null to "None",
                                    "FREQ=DAILY;INTERVAL=1" to "Daily",
                                    "FREQ=WEEKLY;INTERVAL=1;BYDAY=MO,TU,WE,TH,FR" to "Weekdays",
                                    "FREQ=WEEKLY;INTERVAL=1" to "Weekly",
                                    "FREQ=WEEKLY;INTERVAL=2" to "Every 2 Weeks",
                                    "FREQ=MONTHLY;INTERVAL=1" to "Monthly",
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    rules.forEach { (rule, label) ->
                                        FilterChip(
                                            selected = overrideRecurrenceRule == rule,
                                            onClick = { overrideRecurrenceRule = rule },
                                            label = { Text(label) },
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Repeat from completion date",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    Switch(
                                        checked = overrideRepeatFromCompletion,
                                        onCheckedChange = { overrideRepeatFromCompletion = it },
                                    )
                                }
                            }

                            QuickAccessoryPanel.PRIORITY -> {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TaskPriority.entries.forEach { prio ->
                                        FilterChip(
                                            selected = overridePriority == prio,
                                            onClick = {
                                                overridePriority = prio
                                                overrideUrgent = prio.defaultUrgent()
                                                overrideImportant = prio.defaultImportant()
                                            },
                                            label = { Text("${prio.flagCode} ${prio.label}") },
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    FilterChip(
                                        selected = overrideUrgent == true,
                                        onClick = { overrideUrgent = !(overrideUrgent ?: false) },
                                        label = { Text("Urgent") },
                                    )
                                    FilterChip(
                                        selected = overrideImportant == true,
                                        onClick = { overrideImportant = !(overrideImportant ?: false) },
                                        label = { Text("Important") },
                                    )
                                }
                            }

                            QuickAccessoryPanel.PROJECT_TAGS -> {
                                Text("Project", style = MaterialTheme.typography.labelMedium)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    projects.forEach { proj ->
                                        FilterChip(
                                            selected = overrideProjectName.equals(proj.name, ignoreCase = true),
                                            onClick = {
                                                overrideProjectName = if (overrideProjectName.equals(proj.name, ignoreCase = true)) null else proj.name
                                            },
                                            label = { Text("${proj.emoji?.let { "$it " } ?: ""}${proj.name}") },
                                        )
                                    }
                                }
                                Text("Tags", style = MaterialTheme.typography.labelMedium)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    tags.forEach { tag ->
                                        val selected = tag.name in overrideTags
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                overrideTags = if (selected) overrideTags - tag.name else overrideTags + tag.name
                                            },
                                            label = { Text("@${tag.name}") },
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedTextField(
                                        value = customTagInput,
                                        onValueChange = { customTagInput = it },
                                        singleLine = true,
                                        placeholder = { Text("Add @tag") },
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(
                                        onClick = {
                                            val clean = customTagInput.trim().removePrefix("@")
                                            if (clean.isNotEmpty()) {
                                                overrideTags = overrideTags + clean
                                                customTagInput = ""
                                            }
                                        },
                                    ) {
                                        Text("Add")
                                    }
                                }
                            }

                            QuickAccessoryPanel.POMODORO -> {
                                val current = overridePomodoros ?: 1
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Pomodoro sessions",
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        FilledTonalIconButton(
                                            onClick = { overridePomodoros = (current - 1).coerceAtLeast(1) },
                                            modifier = Modifier.size(40.dp),
                                        ) {
                                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease pomodoros")
                                        }
                                        Text(
                                            text = "$current",
                                            style = MaterialTheme.typography.titleMedium.tabular(),
                                        )
                                        FilledTonalIconButton(
                                            onClick = { overridePomodoros = (current + 1).coerceAtMost(12) },
                                            modifier = Modifier.size(40.dp),
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = "Increase pomodoros")
                                        }
                                    }
                                }
                            }

                            QuickAccessoryPanel.NONE -> Unit
                        }
                    }
                }
            }

            // Bottom Actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        stopSpeechListening()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Cancel")
                }

                Button(
                    onClick = { submitAll() },
                    enabled = activeDrafts.isNotEmpty(),
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("quick_capture_submit_button"),
                ) {
                    val label = if (activeDrafts.size > 1) {
                        "Save ${activeDrafts.size} Tasks"
                    } else {
                        "Add Task"
                    }
                    Text(label)
                }
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = (overrideDate ?: LocalDate.now())
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            overrideDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        showDatePicker = false
                    },
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiveTokenHighlightRow(draft: ParsedTaskDraft) {
    val hasAny = draft.dueDate != null ||
        draft.dueTimeMinutes != null ||
        draft.recurrenceRule != null ||
        draft.priority != TaskPriority.NONE ||
        draft.projectName != null ||
        draft.tagNames.isNotEmpty() ||
        draft.estimatedPomodoros > 1 ||
        draft.isDateIndependent

    if (!hasAny) return

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quick_capture_token_pills"),
    ) {
        draft.dueDate?.let { date ->
            TokenPill(
                text = date.format(DateTimeFormatter.ofPattern("EEE, MMM d")),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        if (draft.isDateIndependent) {
            TokenPill(
                text = "Undated",
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        draft.dueTimeMinutes?.let { mins ->
            TokenPill(
                text = formatMinutes(mins),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        draft.recurrenceRule?.let { rule ->
            val suffix = if (draft.repeatFromCompletion) " (after done)" else ""
            TokenPill(
                text = formatRecurrenceShort(rule) + suffix,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
        if (draft.priority != TaskPriority.NONE) {
            TokenPill(
                text = "${draft.priority.flagCode} ${draft.priority.label}",
                containerColor = priorityContainerColor(draft.priority),
                contentColor = priorityAccentColor(draft.priority),
            )
        }
        draft.projectName?.let { project ->
            TokenPill(
                text = "#$project",
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
        draft.tagNames.forEach { tag ->
            TokenPill(
                text = "@$tag",
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurface,
            )
        }
        if (draft.estimatedPomodoros > 1) {
            TokenPill(
                text = "~${draft.estimatedPomodoros} pomodoros",
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }
    }
}

@Composable
private fun TokenPill(
    text: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = containerColor,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.tabular(),
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun VoiceWaveformBar(
    amplitudes: List<Float>,
    modifier: Modifier = Modifier,
) {
    val barColor = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.18f)

    Canvas(modifier = modifier) {
        val count = amplitudes.size.coerceAtLeast(1)
        val gap = 4.dp.toPx()
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2.dp.toPx())
        val centerY = size.height / 2f

        amplitudes.forEachIndexed { idx, amp ->
            val h = (size.height * amp.coerceIn(0.12f, 1.0f)).coerceAtLeast(4.dp.toPx())
            val x = idx * (barWidth + gap)
            drawRoundRect(
                color = if (amp > 0.2f) barColor else trackColor,
                topLeft = Offset(x, centerY - h / 2f),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

private fun formatMinutes(minutes: Int): String {
    val h = (minutes / 60).coerceIn(0, 23)
    val m = (minutes % 60).coerceIn(0, 59)
    return String.format(Locale.US, "%02d:%02d", h, m)
}

private fun formatRecurrenceShort(rule: String): String = when {
    rule.contains("FREQ=DAILY") -> "Daily"
    rule.contains("BYDAY=MO,TU,WE,TH,FR") -> "Weekdays"
    rule.contains("FREQ=WEEKLY;INTERVAL=2") -> "Bi-weekly"
    rule.contains("FREQ=WEEKLY") -> "Weekly"
    rule.contains("FREQ=MONTHLY") -> "Monthly"
    else -> "Recurring"
}
