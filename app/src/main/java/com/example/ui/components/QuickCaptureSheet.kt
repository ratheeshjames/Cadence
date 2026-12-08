package com.example.ui.components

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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddTask
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ui.theme.CadenceMotion
import com.example.ui.theme.tabular
import com.studio.cadence.data.local.entity.TaskPriority
import com.studio.cadence.domain.parser.TaskInputParser
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickCaptureSheet(
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var inputText by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var voiceStatusMessage by remember { mutableStateOf<String?>(null) }

    val parsedDrafts by remember(inputText) {
        derivedStateOf { TaskInputParser.parseAll(inputText) }
    }

    var activeRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            activeRecognizer?.destroy()
            activeRecognizer = null
        }
    }

    val startVoiceCapture: () -> Unit = {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            voiceStatusMessage = context.getString(R.string.quick_capture_voice_unavailable)
        } else {
            voiceStatusMessage = null
            activeRecognizer?.destroy()
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            activeRecognizer = recognizer
            recognizer.setRecognitionListener(
                object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        isListening = true
                    }

                    override fun onBeginningOfSpeech() = Unit
                    override fun onRmsChanged(rmsdB: Float) = Unit
                    override fun onBufferReceived(buffer: ByteArray?) = Unit
                    override fun onEndOfSpeech() {
                        isListening = false
                    }

                    override fun onError(error: Int) {
                        isListening = false
                    }

                    override fun onResults(results: Bundle?) {
                        isListening = false
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val spoken = matches?.firstOrNull()?.trim().orEmpty()
                        if (spoken.isNotEmpty()) {
                            inputText = if (inputText.isBlank()) spoken else "$inputText. $spoken"
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) = Unit
                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                },
            )
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            }
            recognizer.startListening(intent)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            startVoiceCapture()
        } else {
            voiceStatusMessage = context.getString(R.string.quick_capture_mic_denied)
        }
    }

    val handleSubmit = {
        if (parsedDrafts.isNotEmpty()) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onSubmit(inputText.trim())
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .imePadding()
                .animateContentSize(CadenceMotion.SizeSpring),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.quick_capture_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_capture_input"),
                placeholder = {
                    Text(
                        text = stringResource(R.string.quick_capture_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                },
                supportingText = {
                    Text(
                        text = voiceStatusMessage ?: if (isListening) {
                            stringResource(R.string.quick_capture_voice_listening)
                        } else {
                            "Supports dates, times, every day/week, p1–p3, #Project, @Tag, ~3p, and multi-sentence capture"
                        },
                        style = MaterialTheme.typography.bodySmall,
                    )
                },
                singleLine = false,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { handleSubmit() }),
                shape = MaterialTheme.shapes.medium,
            )

            // Live Natural-Language Parse Preview (supports multiple drafted tasks!)
            AnimatedVisibility(visible = parsedDrafts.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    parsedDrafts.take(3).forEach { draft ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = draft.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (draft.priority != TaskPriority.NONE) {
                                        ParsePreviewPill(
                                            icon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.Flag,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(13.dp),
                                                    tint = priorityAccentColor(draft.priority),
                                                )
                                            },
                                            label = draft.priority.flagCode,
                                            containerColor = priorityContainerColor(draft.priority),
                                            contentColor = priorityAccentColor(draft.priority),
                                        )
                                    }
                                    draft.dueDate?.let { date ->
                                        ParsePreviewPill(
                                            icon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.CalendarToday,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(13.dp),
                                                )
                                            },
                                            label = date.toString(),
                                        )
                                    }
                                    draft.dueTimeMinutes?.let { mins ->
                                        ParsePreviewPill(
                                            icon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.Schedule,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(13.dp),
                                                )
                                            },
                                            label = String.format(Locale.US, "%02d:%02d", mins / 60, mins % 60),
                                        )
                                    }
                                    draft.recurrenceRule?.let { rule ->
                                        ParsePreviewPill(
                                            icon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.Repeat,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(13.dp),
                                                )
                                            },
                                            label = rule.removePrefix("FREQ=").lowercase().replace(";interval=1", ""),
                                        )
                                    }
                                    draft.projectName?.let { proj ->
                                        ParsePreviewPill(
                                            icon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.Folder,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(13.dp),
                                                )
                                            },
                                            label = "#$proj",
                                        )
                                    }
                                    draft.tagNames.forEach { tag ->
                                        ParsePreviewPill(
                                            icon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.Label,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(13.dp),
                                                )
                                            },
                                            label = "@$tag",
                                        )
                                    }
                                    if (draft.estimatedPomodoros > 1) {
                                        ParsePreviewPill(
                                            icon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.Timer,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(13.dp),
                                                )
                                            },
                                            label = "~${draft.estimatedPomodoros}p",
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick syntax helpers
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf("today", "tomorrow", "every day", "p1", "#Work", "@focus", "~2p").forEach { token ->
                    AssistChip(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            inputText = if (inputText.isBlank()) "$token " else "${inputText.trimEnd()} $token "
                        },
                        label = {
                            Text(
                                text = token,
                                style = MaterialTheme.typography.labelMedium.tabular(),
                            )
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalIconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (isListening) {
                            activeRecognizer?.stopListening()
                            isListening = false
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                startVoiceCapture()
                            } else {
                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("quick_capture_voice_button"),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = if (isListening) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                    ),
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = stringResource(R.string.quick_capture_voice_cd),
                    )
                }

                Button(
                    onClick = handleSubmit,
                    enabled = parsedDrafts.isNotEmpty(),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("quick_capture_submit_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddTask,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (parsedDrafts.size > 1) {
                            "Add ${parsedDrafts.size} Tasks"
                        } else {
                            stringResource(R.string.quick_capture_add)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ParsePreviewPill(
    icon: @Composable () -> Unit,
    label: String,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            icon()
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.tabular(),
            )
        }
    }
}
