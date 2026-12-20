package com.example.features.calendar

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.datastore.PreferencesManager
import com.example.core.notifications.NotificationHelper
import com.example.core.utils.DateTimeUtils
import com.example.data.local.entity.CalendarEventEntity
import com.example.data.local.entity.CalendarEventType
import com.example.data.repository.NotesTasksCalendarRepository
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
import java.util.Calendar

enum class CalendarViewMode {
    MONTHLY, WEEKLY
}

data class CalendarUiState(
    val selectedDayEpoch: Long = DateTimeUtils.todayEpochDay(),
    val currentMonthYearLabel: String = "",
    val currentYear: Int = 2026,
    val currentMonthZeroBased: Int = 0,
    val viewMode: CalendarViewMode = CalendarViewMode.MONTHLY,
    val allEvents: List<CalendarEventEntity> = emptyList(),
    val selectedDayEvents: List<CalendarEventEntity> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModel(
    private val appContext: Context,
    private val preferencesManager: PreferencesManager,
    private val repo: NotesTasksCalendarRepository
) : ViewModel() {

    private val initialCal = Calendar.getInstance()
    private val selectedDayEpoch = MutableStateFlow(DateTimeUtils.todayEpochDay())
    private val currentYear = MutableStateFlow(initialCal.get(Calendar.YEAR))
    private val currentMonth = MutableStateFlow(initialCal.get(Calendar.MONTH))
    private val viewMode = MutableStateFlow(CalendarViewMode.MONTHLY)

    val uiState: StateFlow<CalendarUiState> = preferencesManager.preferencesFlow
        .flatMapLatest { prefs ->
            val sid = prefs.loggedInStudentId
            if (sid <= 0L) flowOf(CalendarUiState())
            else combine(
                repo.observeCalendarEvents(sid),
                selectedDayEpoch,
                currentYear,
                currentMonth,
                viewMode
            ) { events, dayEpoch, year, month, mode ->
                val monthNames = listOf(
                    "January", "February", "March", "April", "May", "June",
                    "July", "August", "September", "October", "November", "December"
                )
                val dayEvents = events.filter {
                    DateTimeUtils.todayEpochDay(it.startMillis) == dayEpoch
                }
                CalendarUiState(
                    selectedDayEpoch = dayEpoch,
                    currentMonthYearLabel = "${monthNames[month]} $year",
                    currentYear = year,
                    currentMonthZeroBased = month,
                    viewMode = mode,
                    allEvents = events,
                    selectedDayEvents = dayEvents
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CalendarUiState())

    fun selectDay(epochDay: Long) { selectedDayEpoch.value = epochDay }
    fun setViewMode(mode: CalendarViewMode) { viewMode.value = mode }

    fun shiftMonth(delta: Int) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, currentYear.value)
            set(Calendar.MONTH, currentMonth.value)
            add(Calendar.MONTH, delta)
        }
        currentYear.value = cal.get(Calendar.YEAR)
        currentMonth.value = cal.get(Calendar.MONTH)
    }

    fun saveEvent(
        existing: CalendarEventEntity?,
        title: String,
        description: String,
        type: CalendarEventType,
        subjectName: String,
        hourOfDay: Int,
        reminderEnabled: Boolean
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val prefs = preferencesManager.preferencesFlow.first()
            val sid = prefs.loggedInStudentId
            if (sid <= 0L) return@launch

            val dayStartMillis = selectedDayEpoch.value * 86_400_000L
            val cal = Calendar.getInstance().apply {
                timeInMillis = dayStartMillis
                set(Calendar.HOUR_OF_DAY, hourOfDay.coerceIn(0, 23))
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
            }
            val startMillis = cal.timeInMillis
            val endMillis = startMillis + 3_600_000L

            val entity = existing?.copy(
                title = title.trim(),
                description = description.trim(),
                eventType = type.name,
                startMillis = startMillis,
                endMillis = endMillis,
                reminderEnabled = reminderEnabled,
                subjectName = subjectName.ifBlank { "General" }
            ) ?: CalendarEventEntity(
                studentId = sid,
                title = title.trim(),
                description = description.trim(),
                eventType = type.name,
                startMillis = startMillis,
                endMillis = endMillis,
                reminderEnabled = reminderEnabled,
                subjectName = subjectName.ifBlank { "General" }
            )
            val id = repo.saveEvent(entity)
            if (reminderEnabled && prefs.notificationsEnabled) {
                NotificationHelper.scheduleReminder(
                    context = appContext,
                    requestCode = (40_000 + id).toInt(),
                    triggerAtMillis = (startMillis - 900_000L).coerceAtLeast(System.currentTimeMillis() + 60_000L),
                    title = "${type.name.replace("_", " ")}: ${entity.title}",
                    body = "Starting at ${DateTimeUtils.formatTime(startMillis)} (${entity.subjectName})"
                )
            }
        }
    }

    fun deleteEvent(event: CalendarEventEntity) {
        viewModelScope.launch {
            repo.deleteEvent(event)
            NotificationHelper.cancelReminder(appContext, (40_000 + event.id).toInt())
        }
    }

    class Factory(
        private val appContext: Context,
        private val preferencesManager: PreferencesManager,
        private val repo: NotesTasksCalendarRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CalendarViewModel(appContext, preferencesManager, repo) as T
        }
    }
}
