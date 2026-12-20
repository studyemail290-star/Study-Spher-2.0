package com.example.features.analytics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.core.datastore.PreferencesManager
import com.example.core.theme.CosmicBackdrop
import com.example.core.theme.GlassCard
import com.example.core.theme.StudySphereTheme
import com.example.core.theme.StudySphereTopBar
import com.example.core.theme.TrendLineChart
import com.example.core.theme.WeeklyBarChart
import com.example.core.utils.DateTimeUtils
import com.example.core.utils.LocalAppStrings
import com.example.data.local.entity.LessonEntity
import com.example.data.local.entity.QuizResultEntity
import com.example.data.local.entity.StudySessionEntity
import com.example.data.local.entity.SubjectEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.repository.NotesTasksCalendarRepository
import com.example.data.repository.QuizRepository
import com.example.data.repository.SubjectRepository
import com.example.data.repository.TimerRepository
import com.example.features.subjects.parseSubjectColor
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar

data class SubjectAnalyticsItem(
    val name: String,
    val colorHex: String,
    val progress: Float,
    val completed: Int,
    val total: Int
)

data class AnalyticsUiState(
    val totalStudyMinutes: Int = 0,
    val monthlyStudyMinutes: Int = 0,
    val weeklyLabels: List<String> = emptyList(),
    val weeklyHours: List<Float> = emptyList(),
    val quizScores: List<Float> = emptyList(),
    val avgQuizScore: Int = 0,
    val completedTasks: Int = 0,
    val totalTasks: Int = 0,
    val subjectBreakdown: List<SubjectAnalyticsItem> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class AnalyticsViewModel(
    preferencesManager: PreferencesManager,
    subjectRepository: SubjectRepository,
    quizRepository: QuizRepository,
    timerRepository: TimerRepository,
    notesTasksCalendarRepository: NotesTasksCalendarRepository
) : ViewModel() {

    val uiState: StateFlow<AnalyticsUiState> = preferencesManager.preferencesFlow
        .flatMapLatest { prefs ->
            val sid = prefs.loggedInStudentId
            if (sid <= 0L) flowOf(AnalyticsUiState())
            else combine(
                subjectRepository.observeSubjects(sid),
                subjectRepository.observeAllLessons(sid),
                quizRepository.observeResults(sid),
                timerRepository.observeSessions(sid),
                notesTasksCalendarRepository.observeTasks(sid)
            ) { subjects: List<SubjectEntity>,
                lessons: List<LessonEntity>,
                results: List<QuizResultEntity>,
                sessions: List<StudySessionEntity>,
                tasks: List<TaskEntity> ->

                val focus = sessions.filter { it.mode == "FOCUS" }
                val today = DateTimeUtils.todayEpochDay()
                val monthlyMins = focus.filter { it.dayEpoch >= today - 30 }.sumOf { it.durationMinutes }

                val dayNames = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
                val labels = mutableListOf<String>()
                val hours = mutableListOf<Float>()
                val cal = Calendar.getInstance()
                for (offset in 6 downTo 0) {
                    val target = today - offset
                    cal.timeInMillis = System.currentTimeMillis() - offset * 86_400_000L
                    labels.add(dayNames[cal.get(Calendar.DAY_OF_WEEK) - 1])
                    val mins = focus.filter { it.dayEpoch == target }.sumOf { it.durationMinutes }
                    hours.add(mins / 60f)
                }

                val lessonsBySub = lessons.groupBy { it.subjectId }
                val breakdown = subjects.map { sub ->
                    val list = lessonsBySub[sub.id].orEmpty()
                    val done = list.count { it.isCompleted }
                    val prog = if (list.isEmpty()) 0f else done.toFloat() / list.size
                    SubjectAnalyticsItem(sub.name, sub.colorHex, prog, done, list.size)
                }

                val scores = results.reversed().takeLast(10).map { it.score.toFloat() }
                val avg = if (results.isEmpty()) 0 else results.map { it.score }.average().toInt()

                AnalyticsUiState(
                    totalStudyMinutes = focus.sumOf { it.durationMinutes },
                    monthlyStudyMinutes = monthlyMins,
                    weeklyLabels = labels,
                    weeklyHours = hours,
                    quizScores = scores,
                    avgQuizScore = avg,
                    completedTasks = tasks.count { it.isCompleted },
                    totalTasks = tasks.size,
                    subjectBreakdown = breakdown
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AnalyticsUiState())

    class Factory(
        private val preferencesManager: PreferencesManager,
        private val subjectRepository: SubjectRepository,
        private val quizRepository: QuizRepository,
        private val timerRepository: TimerRepository,
        private val notesTasksCalendarRepository: NotesTasksCalendarRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AnalyticsViewModel(
                preferencesManager,
                subjectRepository,
                quizRepository,
                timerRepository,
                notesTasksCalendarRepository
            ) as T
        }
    }
}

@Composable
fun AnalyticsScreen(
    viewModel: AnalyticsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val ext = StudySphereTheme.extended

    CosmicBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                StudySphereTopBar(title = strings.analyticsTitle, onBack = onBack)
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassCard(modifier = Modifier.weight(1f)) {
                            Text("Monthly Focus", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                DateTimeUtils.formatMinutesAsHours(state.monthlyStudyMinutes),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = ext.cyan
                            )
                        }
                        GlassCard(modifier = Modifier.weight(1f)) {
                            Text("Task Completion", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "${state.completedTasks}/${state.totalTasks}",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = ext.success
                            )
                        }
                    }
                }

                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Weekly Study Hours", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        WeeklyBarChart(labels = state.weeklyLabels, values = state.weeklyHours)
                    }
                }

                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Quiz Performance Trend", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Avg: ${state.avgQuizScore}%", style = MaterialTheme.typography.labelLarge, color = ext.cyan)
                        }
                        Spacer(Modifier.height(12.dp))
                        if (state.quizScores.size < 2) {
                            Text(
                                "Complete at least 2 quizzes to visualize your score trend.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText
                            )
                        } else {
                            TrendLineChart(values = state.quizScores)
                        }
                    }
                }

                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Subject Progress", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        state.subjectBreakdown.forEach { item ->
                            val c = parseSubjectColor(item.colorHex)
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(item.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text("${item.completed}/${item.total}", style = MaterialTheme.typography.labelMedium, color = c)
                                }
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { item.progress },
                                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                                    color = c
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
