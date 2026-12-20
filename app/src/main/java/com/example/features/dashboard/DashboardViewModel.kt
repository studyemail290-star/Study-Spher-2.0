package com.example.features.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.datastore.PreferencesManager
import com.example.core.utils.DateTimeUtils
import com.example.data.local.entity.ActivityLogEntity
import com.example.data.local.entity.StudentEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.repository.AuthRepository
import com.example.data.repository.GamificationRepository
import com.example.data.repository.NotesTasksCalendarRepository
import com.example.data.repository.SubjectRepository
import com.example.data.repository.TimerRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar

data class DashboardUiState(
    val student: StudentEntity? = null,
    val totalSubjects: Int = 0,
    val completedLessons: Int = 0,
    val totalLessons: Int = 0,
    val pendingTasks: Int = 0,
    val totalStudyMinutes: Int = 0,
    val todayStudyMinutes: Int = 0,
    val dailyGoalMinutes: Int = 90,
    val weeklyDayLabels: List<String> = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"),
    val weeklyStudyMinutes: List<Float> = List(7) { 0f },
    val upcomingDeadlines: List<TaskEntity> = emptyList(),
    val recentActivities: List<ActivityLogEntity> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(
    preferencesManager: PreferencesManager,
    authRepository: AuthRepository,
    subjectRepository: SubjectRepository,
    notesTasksCalendarRepository: NotesTasksCalendarRepository,
    timerRepository: TimerRepository,
    gamificationRepository: GamificationRepository
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = preferencesManager.preferencesFlow
        .flatMapLatest { prefs ->
            val sid = prefs.loggedInStudentId
            if (sid <= 0L) {
                flowOf(DashboardUiState(dailyGoalMinutes = prefs.dailyStudyGoalMinutes))
            } else {
                combine(
                    authRepository.observeStudent(sid),
                    subjectRepository.observeSubjects(sid),
                    subjectRepository.observeAllLessons(sid),
                    notesTasksCalendarRepository.observeTasks(sid),
                    timerRepository.observeSessions(sid),
                    gamificationRepository.observeActivityLogs(sid)
                ) { values ->
                    val student = values[0] as? StudentEntity
                    @Suppress("UNCHECKED_CAST")
                    val subjects = values[1] as List<com.example.data.local.entity.SubjectEntity>
                    @Suppress("UNCHECKED_CAST")
                    val lessons = values[2] as List<com.example.data.local.entity.LessonEntity>
                    @Suppress("UNCHECKED_CAST")
                    val tasks = values[3] as List<TaskEntity>
                    @Suppress("UNCHECKED_CAST")
                    val sessions = values[4] as List<com.example.data.local.entity.StudySessionEntity>
                    @Suppress("UNCHECKED_CAST")
                    val logs = values[5] as List<ActivityLogEntity>

                    val todayEpoch = DateTimeUtils.todayEpochDay()
                    val focusSessions = sessions.filter { it.mode == "FOCUS" }
                    val todayMins = focusSessions.filter { it.dayEpoch == todayEpoch }.sumOf { it.durationMinutes }
                    val totalMins = focusSessions.sumOf { it.durationMinutes }

                    val dayNames = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
                    val labels = mutableListOf<String>()
                    val chartValues = mutableListOf<Float>()
                    val cal = Calendar.getInstance()
                    for (offset in 6 downTo 0) {
                        val targetEpoch = todayEpoch - offset
                        cal.timeInMillis = System.currentTimeMillis() - offset * 86_400_000L
                        labels.add(dayNames[cal.get(Calendar.DAY_OF_WEEK) - 1])
                        val mins = focusSessions.filter { it.dayEpoch == targetEpoch }.sumOf { it.durationMinutes }
                        chartValues.add(mins.toFloat())
                    }

                    DashboardUiState(
                        student = student,
                        totalSubjects = subjects.size,
                        completedLessons = lessons.count { it.isCompleted },
                        totalLessons = lessons.size,
                        pendingTasks = tasks.count { !it.isCompleted },
                        totalStudyMinutes = totalMins,
                        todayStudyMinutes = todayMins,
                        dailyGoalMinutes = prefs.dailyStudyGoalMinutes,
                        weeklyDayLabels = labels,
                        weeklyStudyMinutes = chartValues,
                        upcomingDeadlines = tasks.filter { !it.isCompleted }.take(4),
                        recentActivities = logs.take(6)
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardUiState())

    class Factory(
        private val preferencesManager: PreferencesManager,
        private val authRepository: AuthRepository,
        private val subjectRepository: SubjectRepository,
        private val notesTasksCalendarRepository: NotesTasksCalendarRepository,
        private val timerRepository: TimerRepository,
        private val gamificationRepository: GamificationRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DashboardViewModel(
                preferencesManager,
                authRepository,
                subjectRepository,
                notesTasksCalendarRepository,
                timerRepository,
                gamificationRepository
            ) as T
        }
    }
}
