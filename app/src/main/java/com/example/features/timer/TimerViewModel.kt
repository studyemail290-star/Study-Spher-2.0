package com.example.features.timer

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.datastore.PomodoroMode
import com.example.core.datastore.PreferencesManager
import com.example.core.notifications.NotificationHelper
import com.example.core.utils.DateTimeUtils
import com.example.data.local.entity.StudySessionEntity
import com.example.data.local.entity.SubjectEntity
import com.example.data.repository.SubjectRepository
import com.example.data.repository.TimerRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TimerUiState(
    val mode: PomodoroMode = PomodoroMode.FOCUS,
    val isRunning: Boolean = false,
    val remainingSeconds: Int = 25 * 60,
    val totalSeconds: Int = 25 * 60,
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val selectedSubjectId: Long? = null,
    val subjects: List<SubjectEntity> = emptyList(),
    val todayFocusMinutes: Int = 0,
    val todayFocusCount: Int = 0,
    val history: List<StudySessionEntity> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class TimerViewModel(
    private val appContext: Context,
    private val preferencesManager: PreferencesManager,
    private val timerRepository: TimerRepository,
    private val subjectRepository: SubjectRepository
) : ViewModel() {

    private val localMode = MutableStateFlow(PomodoroMode.FOCUS)
    private val localRunning = MutableStateFlow(false)
    private val localRemaining = MutableStateFlow(25 * 60)
    private val selectedSubjectId = MutableStateFlow<Long?>(null)
    private var tickJob: Job? = null

    val uiState: StateFlow<TimerUiState> = preferencesManager.preferencesFlow
        .flatMapLatest { prefs ->
            val sid = prefs.loggedInStudentId
            if (sid <= 0L) {
                flowOf(TimerUiState())
            } else {
                combine(
                    subjectRepository.observeSubjects(sid),
                    timerRepository.observeSessions(sid),
                    localMode,
                    localRunning,
                    localRemaining,
                    selectedSubjectId
                ) { values ->
                    @Suppress("UNCHECKED_CAST")
                    val subjects = values[0] as List<SubjectEntity>
                    @Suppress("UNCHECKED_CAST")
                    val sessions = values[1] as List<StudySessionEntity>
                    val mode = values[2] as PomodoroMode
                    val running = values[3] as Boolean
                    val remaining = values[4] as Int
                    val subId = values[5] as Long?

                    val totalSec = durationForMode(mode, prefs.focusMinutes, prefs.shortBreakMinutes, prefs.longBreakMinutes) * 60
                    val today = DateTimeUtils.todayEpochDay()
                    val todayFocus = sessions.filter { it.dayEpoch == today && it.mode == "FOCUS" }

                    TimerUiState(
                        mode = mode,
                        isRunning = running,
                        remainingSeconds = remaining,
                        totalSeconds = totalSec.coerceAtLeast(60),
                        focusMinutes = prefs.focusMinutes,
                        shortBreakMinutes = prefs.shortBreakMinutes,
                        longBreakMinutes = prefs.longBreakMinutes,
                        selectedSubjectId = subId,
                        subjects = subjects,
                        todayFocusMinutes = todayFocus.sumOf { it.durationMinutes },
                        todayFocusCount = todayFocus.size,
                        history = sessions.take(25)
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TimerUiState())

    init {
        restoreTimestampedTimer()
    }

    fun restoreTimestampedTimer() {
        viewModelScope.launch {
            val prefs = preferencesManager.preferencesFlow.first()
            localMode.value = prefs.timerMode
            if (prefs.timerIsRunning && prefs.timerEndEpochMillis > 0L) {
                val diffSec = ((prefs.timerEndEpochMillis - System.currentTimeMillis()) / 1000L).toInt()
                if (diffSec > 0) {
                    localRemaining.value = diffSec
                    localRunning.value = true
                    startTicking(prefs.timerEndEpochMillis)
                } else {
                    localRemaining.value = 0
                    localRunning.value = false
                    completeSession(prefs.timerMode)
                }
            } else {
                localRunning.value = false
                val defaultSec = durationForMode(
                    prefs.timerMode,
                    prefs.focusMinutes,
                    prefs.shortBreakMinutes,
                    prefs.longBreakMinutes
                ) * 60
                localRemaining.value = prefs.timerRemainingSeconds.takeIf { it > 0 } ?: defaultSec
            }
        }
    }

    fun selectMode(mode: PomodoroMode) {
        tickJob?.cancel()
        viewModelScope.launch {
            val prefs = preferencesManager.preferencesFlow.first()
            val sec = durationForMode(mode, prefs.focusMinutes, prefs.shortBreakMinutes, prefs.longBreakMinutes) * 60
            localMode.value = mode
            localRunning.value = false
            localRemaining.value = sec
            preferencesManager.saveTimerSnapshot(mode, false, 0L, sec)
        }
    }

    fun selectSubject(subjectId: Long?) {
        selectedSubjectId.value = subjectId
    }

    fun startOrResume() {
        if (localRunning.value) return
        viewModelScope.launch {
            val remaining = localRemaining.value.coerceAtLeast(1)
            val endEpoch = System.currentTimeMillis() + remaining * 1000L
            localRunning.value = true
            preferencesManager.saveTimerSnapshot(localMode.value, true, endEpoch, remaining)
            startTicking(endEpoch)
        }
    }

    fun pause() {
        tickJob?.cancel()
        localRunning.value = false
        viewModelScope.launch {
            preferencesManager.saveTimerSnapshot(
                localMode.value,
                false,
                0L,
                localRemaining.value
            )
        }
    }

    fun reset() {
        tickJob?.cancel()
        localRunning.value = false
        viewModelScope.launch {
            val prefs = preferencesManager.preferencesFlow.first()
            val sec = durationForMode(localMode.value, prefs.focusMinutes, prefs.shortBreakMinutes, prefs.longBreakMinutes) * 60
            localRemaining.value = sec
            preferencesManager.saveTimerSnapshot(localMode.value, false, 0L, sec)
        }
    }

    fun updateCustomDurations(focus: Int, shortBreak: Int, longBreak: Int) {
        viewModelScope.launch {
            preferencesManager.setTimerDurations(focus, shortBreak, longBreak)
            if (!localRunning.value) {
                val sec = durationForMode(localMode.value, focus, shortBreak, longBreak) * 60
                localRemaining.value = sec
                preferencesManager.saveTimerSnapshot(localMode.value, false, 0L, sec)
            }
        }
    }

    private fun startTicking(endEpochMillis: Long) {
        tickJob?.cancel()
        tickJob = viewModelScope.launch {
            while (localRunning.value) {
                val diff = ((endEpochMillis - System.currentTimeMillis()) / 1000L).toInt()
                if (diff <= 0) {
                    localRemaining.value = 0
                    localRunning.value = false
                    completeSession(localMode.value)
                    break
                } else {
                    localRemaining.value = diff
                }
                delay(500L)
            }
        }
    }

    private suspend fun completeSession(mode: PomodoroMode) {
        val prefs = preferencesManager.preferencesFlow.first()
        val mins = durationForMode(mode, prefs.focusMinutes, prefs.shortBreakMinutes, prefs.longBreakMinutes)
        if (prefs.loggedInStudentId > 0L) {
            timerRepository.recordCompletedSession(
                studentId = prefs.loggedInStudentId,
                subjectId = selectedSubjectId.value,
                mode = mode.name,
                durationMinutes = mins
            )
        }
        if (prefs.notificationsEnabled) {
            val title = if (mode == PomodoroMode.FOCUS) "Focus Session Complete!" else "Break Complete!"
            val body = if (mode == PomodoroMode.FOCUS) {
                "Great work! You completed ${mins}m of deep focus."
            } else {
                "Break finished. Ready to start your next focus sprint?"
            }
            NotificationHelper.showNotification(
                context = appContext,
                channelId = NotificationHelper.CHANNEL_TIMER,
                notificationId = 1001,
                title = title,
                body = body
            )
        }
        val nextSec = durationForMode(mode, prefs.focusMinutes, prefs.shortBreakMinutes, prefs.longBreakMinutes) * 60
        localRemaining.value = nextSec
        preferencesManager.saveTimerSnapshot(mode, false, 0L, nextSec)
    }

    private fun durationForMode(mode: PomodoroMode, focus: Int, shortB: Int, longB: Int): Int =
        when (mode) {
            PomodoroMode.FOCUS -> focus
            PomodoroMode.SHORT_BREAK -> shortB
            PomodoroMode.LONG_BREAK -> longB
        }

    override fun onCleared() {
        tickJob?.cancel()
        super.onCleared()
    }

    class Factory(
        private val appContext: Context,
        private val preferencesManager: PreferencesManager,
        private val timerRepository: TimerRepository,
        private val subjectRepository: SubjectRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TimerViewModel(appContext, preferencesManager, timerRepository, subjectRepository) as T
        }
    }
}
