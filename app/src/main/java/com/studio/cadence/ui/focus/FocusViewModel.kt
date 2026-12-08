package com.studio.cadence.ui.focus

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studio.cadence.data.local.entity.AmbientSoundscape
import com.studio.cadence.data.local.entity.FocusSessionType
import com.studio.cadence.data.local.entity.TaskEntity
import com.studio.cadence.data.preferences.UserPreferences
import com.studio.cadence.data.preferences.UserPreferencesRepository
import com.studio.cadence.data.repository.FocusRepository
import com.studio.cadence.data.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FocusUiState(
    val sessionType: FocusSessionType = FocusSessionType.POMODORO,
    val isRunning: Boolean = false,
    val targetSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val elapsedSeconds: Int = 0,
    val sessionStartEpochMillis: Long? = null,
    val completedPomodorosInCycle: Int = 0,
    val pinnedTask: TaskEntity? = null,
    val pendingTasks: List<TaskEntity> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val distractionCount: Int = 0,
    val isDeviceFaceDown: Boolean = false,
    val isSoundPreviewActive: Boolean = false,
    val lastCompletedMessage: String? = null,
)

private data class FocusTimerRuntime(
    val sessionType: FocusSessionType = FocusSessionType.POMODORO,
    val isRunning: Boolean = false,
    val targetSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val elapsedSeconds: Int = 0,
    val sessionStartEpochMillis: Long? = null,
    val completedPomodorosInCycle: Int = 0,
    val pinnedTaskId: String? = null,
    val distractionCount: Int = 0,
    val isDeviceFaceDown: Boolean = false,
    val isSoundPreviewActive: Boolean = false,
    val lastCompletedMessage: String? = null,
)

@HiltViewModel
class FocusViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val focusRepository: FocusRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val soundEngine: AmbientSoundEngine,
) : ViewModel() {

    private val runtime = MutableStateFlow(FocusTimerRuntime())
    private var timerJob: Job? = null

    val uiState: StateFlow<FocusUiState> = combine(
        runtime,
        taskRepository.observeAllTasks(),
        preferencesRepository.preferencesFlow,
    ) { rt, allTasks, prefs ->
        val pending = allTasks.filter { !it.isCompleted && it.parentTaskId == null }
        val pinned = rt.pinnedTaskId?.let { id -> allTasks.firstOrNull { it.id == id } }
        FocusUiState(
            sessionType = rt.sessionType,
            isRunning = rt.isRunning,
            targetSeconds = rt.targetSeconds,
            remainingSeconds = rt.remainingSeconds,
            elapsedSeconds = rt.elapsedSeconds,
            sessionStartEpochMillis = rt.sessionStartEpochMillis,
            completedPomodorosInCycle = rt.completedPomodorosInCycle,
            pinnedTask = pinned,
            pendingTasks = pending,
            preferences = prefs,
            distractionCount = rt.distractionCount,
            isDeviceFaceDown = rt.isDeviceFaceDown,
            isSoundPreviewActive = rt.isSoundPreviewActive,
            lastCompletedMessage = rt.lastCompletedMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = FocusUiState(),
    )

    fun startFocusForTask(task: TaskEntity) {
        stopTimerLoop()
        val prefs = uiState.value.preferences
        val targetSec = prefs.pomodoroFocusMinutes * 60
        runtime.update {
            it.copy(
                sessionType = FocusSessionType.POMODORO,
                isRunning = true,
                targetSeconds = targetSec,
                remainingSeconds = targetSec,
                elapsedSeconds = 0,
                sessionStartEpochMillis = System.currentTimeMillis(),
                pinnedTaskId = task.id,
                lastCompletedMessage = null,
            )
        }
        syncAudioPlayback()
        startTimerLoop()
    }

    fun selectPinnedTask(taskId: String?) {
        runtime.update { it.copy(pinnedTaskId = taskId) }
    }

    fun selectSessionType(type: FocusSessionType) {
        stopTimerLoop()
        val prefs = uiState.value.preferences
        val targetSec = durationForType(type, prefs)
        runtime.update {
            it.copy(
                sessionType = type,
                isRunning = false,
                targetSeconds = targetSec,
                remainingSeconds = targetSec,
                elapsedSeconds = 0,
                sessionStartEpochMillis = null,
            )
        }
        syncAudioPlayback()
    }

    fun selectPomodoroPresetMinutes(minutes: Int) {
        stopTimerLoop()
        val safe = minutes.coerceIn(5, 120)
        viewModelScope.launch {
            preferencesRepository.setPomodoroFocusMinutes(safe)
        }
        runtime.update {
            it.copy(
                sessionType = FocusSessionType.POMODORO,
                isRunning = false,
                targetSeconds = safe * 60,
                remainingSeconds = safe * 60,
                elapsedSeconds = 0,
                sessionStartEpochMillis = null,
            )
        }
        syncAudioPlayback()
    }

    fun toggleRunning() {
        val current = runtime.value
        if (current.isRunning) {
            stopTimerLoop()
            runtime.update { it.copy(isRunning = false) }
        } else {
            val startTs = current.sessionStartEpochMillis ?: System.currentTimeMillis()
            runtime.update {
                it.copy(
                    isRunning = true,
                    sessionStartEpochMillis = startTs,
                    lastCompletedMessage = null,
                )
            }
            startTimerLoop()
        }
        syncAudioPlayback()
    }

    fun resetTimer() {
        stopTimerLoop()
        val prefs = uiState.value.preferences
        runtime.update { rt ->
            val target = durationForType(rt.sessionType, prefs)
            rt.copy(
                isRunning = false,
                targetSeconds = target,
                remainingSeconds = target,
                elapsedSeconds = 0,
                sessionStartEpochMillis = null,
            )
        }
        syncAudioPlayback()
    }

    fun skipPhase() {
        val current = runtime.value
        val prefs = uiState.value.preferences
        stopTimerLoop()
        val nextType = nextPhaseFor(current.sessionType, current.completedPomodorosInCycle)
        val nextTarget = durationForType(nextType, prefs)
        runtime.update {
            it.copy(
                sessionType = nextType,
                isRunning = false,
                targetSeconds = nextTarget,
                remainingSeconds = nextTarget,
                elapsedSeconds = 0,
                sessionStartEpochMillis = null,
            )
        }
        syncAudioPlayback()
    }

    fun logCurrentSessionAndComplete() {
        val rt = runtime.value
        val elapsed = rt.elapsedSeconds
        val endMillis = System.currentTimeMillis()
        val startMillis = rt.sessionStartEpochMillis ?: (endMillis - elapsed * 1_000L)
        val pinned = uiState.value.pinnedTask
        val prefs = uiState.value.preferences

        stopTimerLoop()
        if (elapsed > 0) {
            viewModelScope.launch {
                focusRepository.recordSession(
                    taskId = pinned?.id,
                    projectId = pinned?.projectId,
                    startEpochMillis = startMillis,
                    endEpochMillis = endMillis,
                    durationSeconds = elapsed,
                    sessionType = rt.sessionType,
                    wasCompleted = true,
                    ambientSound = prefs.selectedSoundscape.name,
                )
            }
        }
        val nextCycle = if (rt.sessionType == FocusSessionType.POMODORO) {
            rt.completedPomodorosInCycle + 1
        } else {
            rt.completedPomodorosInCycle
        }
        val nextType = nextPhaseFor(rt.sessionType, nextCycle)
        val nextTarget = durationForType(nextType, prefs)
        runtime.update {
            it.copy(
                sessionType = nextType,
                isRunning = false,
                targetSeconds = nextTarget,
                remainingSeconds = nextTarget,
                elapsedSeconds = 0,
                sessionStartEpochMillis = null,
                completedPomodorosInCycle = nextCycle,
                lastCompletedMessage = "Session logged (${(elapsed / 60).coerceAtLeast(1)}m)",
            )
        }
        syncAudioPlayback()
    }

    fun selectSoundscape(soundscape: AmbientSoundscape) {
        viewModelScope.launch {
            preferencesRepository.setSelectedSoundscape(soundscape)
        }
        val shouldPlay = runtime.value.isRunning || runtime.value.isSoundPreviewActive
        soundEngine.syncPlayback(soundscape, shouldPlay && soundscape != AmbientSoundscape.NONE)
    }

    fun toggleSoundPreview() {
        val nextPreview = !runtime.value.isSoundPreviewActive
        runtime.update { it.copy(isSoundPreviewActive = nextPreview) }
        val sound = uiState.value.preferences.selectedSoundscape
        soundEngine.syncPlayback(sound, (runtime.value.isRunning || nextPreview) && sound != AmbientSoundscape.NONE)
    }

    fun setContinuousMode(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setContinuousPomodoroMode(enabled) }
    }

    fun setStrictModeEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setStrictModeEnabled(enabled) }
    }

    fun setKeepScreenAwake(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setKeepScreenAwake(enabled) }
    }

    fun setStrictExitWarningEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setStrictExitWarningEnabled(enabled) }
    }

    fun setFlipToFocusEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setFlipToFocusEnabled(enabled) }
    }

    fun recordDistractionAttempt() {
        runtime.update { it.copy(distractionCount = it.distractionCount + 1) }
    }

    fun resetDistractionCounter() {
        runtime.update { it.copy(distractionCount = 0) }
    }

    fun onFaceDownSensorChanged(isFaceDown: Boolean) {
        val prev = runtime.value.isDeviceFaceDown
        if (prev == isFaceDown) return
        runtime.update { it.copy(isDeviceFaceDown = isFaceDown) }

        val prefs = uiState.value.preferences
        if (!prefs.flipToFocusEnabled) return

        if (isFaceDown && !runtime.value.isRunning) {
            toggleRunning()
        } else if (!isFaceDown && runtime.value.isRunning && prefs.strictModeEnabled) {
            recordDistractionAttempt()
        }
    }

    fun dismissCompletedBanner() {
        runtime.update { it.copy(lastCompletedMessage = null) }
    }

    private fun startTimerLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1_000L)
                val current = runtime.value
                if (!current.isRunning) break

                when (current.sessionType) {
                    FocusSessionType.STOPWATCH -> {
                        runtime.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1) }
                    }

                    FocusSessionType.POMODORO,
                    FocusSessionType.SHORT_BREAK,
                    FocusSessionType.LONG_BREAK,
                    -> {
                        val nextRemaining = (current.remainingSeconds - 1).coerceAtLeast(0)
                        val nextElapsed = current.elapsedSeconds + 1
                        if (nextRemaining == 0) {
                            handlePhaseFinished(current, nextElapsed)
                            if (!uiState.value.preferences.continuousPomodoroMode) {
                                break
                            }
                        } else {
                            runtime.update {
                                it.copy(
                                    remainingSeconds = nextRemaining,
                                    elapsedSeconds = nextElapsed,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private suspend fun handlePhaseFinished(current: FocusTimerRuntime, loggedSeconds: Int) {
        val prefs = uiState.value.preferences
        val pinned = uiState.value.pinnedTask
        val endMillis = System.currentTimeMillis()
        val startMillis = current.sessionStartEpochMillis ?: (endMillis - loggedSeconds * 1_000L)

        focusRepository.recordSession(
            taskId = pinned?.id,
            projectId = pinned?.projectId,
            startEpochMillis = startMillis,
            endEpochMillis = endMillis,
            durationSeconds = loggedSeconds,
            sessionType = current.sessionType,
            wasCompleted = true,
            ambientSound = prefs.selectedSoundscape.name,
        )

        if (prefs.pomodoroSoundAlertEnabled) {
            playCompletionChime()
        }

        val nextCycle = if (current.sessionType == FocusSessionType.POMODORO) {
            current.completedPomodorosInCycle + 1
        } else {
            current.completedPomodorosInCycle
        }
        val nextType = nextPhaseFor(current.sessionType, nextCycle)
        val nextTarget = durationForType(nextType, prefs)
        val autoStart = prefs.continuousPomodoroMode

        runtime.update {
            it.copy(
                sessionType = nextType,
                isRunning = autoStart,
                targetSeconds = nextTarget,
                remainingSeconds = nextTarget,
                elapsedSeconds = 0,
                sessionStartEpochMillis = if (autoStart) System.currentTimeMillis() else null,
                completedPomodorosInCycle = nextCycle,
                lastCompletedMessage = when (current.sessionType) {
                    FocusSessionType.POMODORO -> "Pomodoro complete! Logged to history."
                    else -> "Break complete! Ready for your next focus block."
                },
            )
        }
        syncAudioPlayback()
    }

    private fun playCompletionChime() {
        runCatching {
            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 75)
            tone.startTone(ToneGenerator.TONE_PROP_ACK, 350)
            viewModelScope.launch {
                delay(450L)
                tone.release()
            }
        }
    }

    private fun syncAudioPlayback() {
        val sound = uiState.value.preferences.selectedSoundscape
        val shouldPlay = (runtime.value.isRunning || runtime.value.isSoundPreviewActive) &&
            sound != AmbientSoundscape.NONE
        soundEngine.syncPlayback(sound, shouldPlay)
    }

    private fun durationForType(type: FocusSessionType, prefs: UserPreferences): Int = when (type) {
        FocusSessionType.POMODORO -> prefs.pomodoroFocusMinutes * 60
        FocusSessionType.SHORT_BREAK -> prefs.shortBreakMinutes * 60
        FocusSessionType.LONG_BREAK -> prefs.longBreakMinutes * 60
        FocusSessionType.STOPWATCH -> 0
    }

    private fun nextPhaseFor(type: FocusSessionType, completedPomodoros: Int): FocusSessionType =
        when (type) {
            FocusSessionType.POMODORO -> if (completedPomodoros > 0 && completedPomodoros % 4 == 0) {
                FocusSessionType.LONG_BREAK
            } else {
                FocusSessionType.SHORT_BREAK
            }
            FocusSessionType.SHORT_BREAK,
            FocusSessionType.LONG_BREAK,
            FocusSessionType.STOPWATCH,
            -> FocusSessionType.POMODORO
        }

    private fun stopTimerLoop() {
        timerJob?.cancel()
        timerJob = null
    }

    override fun onCleared() {
        stopTimerLoop()
        soundEngine.stop()
        super.onCleared()
    }
}
