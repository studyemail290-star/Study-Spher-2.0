package com.example.features.tasks

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.datastore.PreferencesManager
import com.example.core.notifications.NotificationHelper
import com.example.data.local.entity.SubjectEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TaskPriority
import com.example.data.repository.NotesTasksCalendarRepository
import com.example.data.repository.SubjectRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TaskFilter {
    ALL, PENDING, COMPLETED, OVERDUE
}

enum class TaskSort {
    DUE_DATE, PRIORITY
}

data class TasksUiState(
    val tasks: List<TaskEntity> = emptyList(),
    val subjects: List<SubjectEntity> = emptyList(),
    val searchQuery: String = "",
    val filter: TaskFilter = TaskFilter.ALL,
    val sort: TaskSort = TaskSort.DUE_DATE
)

@OptIn(ExperimentalCoroutinesApi::class)
class TasksViewModel(
    private val appContext: Context,
    private val preferencesManager: PreferencesManager,
    private val repo: NotesTasksCalendarRepository,
    private val subjectRepository: SubjectRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val filter = MutableStateFlow(TaskFilter.ALL)
    private val sort = MutableStateFlow(TaskSort.DUE_DATE)

    val uiState: StateFlow<TasksUiState> = preferencesManager.preferencesFlow
        .flatMapLatest { prefs ->
            val sid = prefs.loggedInStudentId
            if (sid <= 0L) flowOf(TasksUiState())
            else combine(
                repo.observeTasks(sid),
                subjectRepository.observeSubjects(sid),
                searchQuery,
                filter,
                sort
            ) { tasks, subjects, q, f, s ->
                val now = System.currentTimeMillis()
                val filtered = tasks.filter { t ->
                    val matchQ = q.isBlank() || t.title.contains(q, true) || t.description.contains(q, true)
                    val matchF = when (f) {
                        TaskFilter.ALL -> true
                        TaskFilter.PENDING -> !t.isCompleted
                        TaskFilter.COMPLETED -> t.isCompleted
                        TaskFilter.OVERDUE -> !t.isCompleted && t.dueAtMillis < now
                    }
                    matchQ && matchF
                }
                val sorted = when (s) {
                    TaskSort.DUE_DATE -> filtered.sortedWith(
                        compareBy<TaskEntity> { it.isCompleted }.thenBy { it.dueAtMillis }
                    )
                    TaskSort.PRIORITY -> filtered.sortedWith(
                        compareBy<TaskEntity> { it.isCompleted }.thenByDescending {
                            when (it.priority) {
                                TaskPriority.HIGH.name -> 3
                                TaskPriority.MEDIUM.name -> 2
                                else -> 1
                            }
                        }
                    )
                }
                TasksUiState(
                    tasks = sorted,
                    subjects = subjects,
                    searchQuery = q,
                    filter = f,
                    sort = s
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TasksUiState())

    fun updateSearch(q: String) { searchQuery.value = q }
    fun setFilter(f: TaskFilter) { filter.value = f }
    fun toggleSort() {
        sort.value = if (sort.value == TaskSort.DUE_DATE) TaskSort.PRIORITY else TaskSort.DUE_DATE
    }

    fun saveTask(
        existing: TaskEntity?,
        title: String,
        description: String,
        priority: TaskPriority,
        dueInDays: Int,
        subjectId: Long?
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val prefs = preferencesManager.preferencesFlow.first()
            val sid = prefs.loggedInStudentId
            if (sid <= 0L) return@launch
            val dueMillis = System.currentTimeMillis() + dueInDays.toLong() * 86_400_000L
            val entity = existing?.copy(
                title = title.trim(),
                description = description.trim(),
                priority = priority.name,
                dueAtMillis = if (dueInDays >= 0) dueMillis else existing.dueAtMillis,
                subjectId = subjectId
            ) ?: TaskEntity(
                studentId = sid,
                subjectId = subjectId,
                title = title.trim(),
                description = description.trim(),
                dueAtMillis = dueMillis,
                priority = priority.name
            )
            val id = repo.saveTask(entity)
            if (prefs.notificationsEnabled && prefs.deadlineRemindersEnabled) {
                val reminderTime = (entity.dueAtMillis - 3_600_000L).coerceAtLeast(System.currentTimeMillis() + 60_000L)
                NotificationHelper.scheduleReminder(
                    context = appContext,
                    requestCode = (30_000 + id).toInt(),
                    triggerAtMillis = reminderTime,
                    title = "Task Deadline Approaching",
                    body = entity.title
                )
            }
        }
    }

    fun toggleComplete(task: TaskEntity) {
        viewModelScope.launch { repo.toggleTaskCompleted(task) }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            repo.deleteTask(task)
            NotificationHelper.cancelReminder(appContext, (30_000 + task.id).toInt())
        }
    }

    class Factory(
        private val appContext: Context,
        private val preferencesManager: PreferencesManager,
        private val repo: NotesTasksCalendarRepository,
        private val subjectRepository: SubjectRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TasksViewModel(appContext, preferencesManager, repo, subjectRepository) as T
        }
    }
}
