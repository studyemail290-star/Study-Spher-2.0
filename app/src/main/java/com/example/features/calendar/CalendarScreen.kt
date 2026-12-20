package com.example.features.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.theme.CosmicBackdrop
import com.example.core.theme.EmptyStateCard
import com.example.core.theme.GlassCard
import com.example.core.theme.StatusBadge
import com.example.core.theme.StudySphereTheme
import com.example.core.theme.StudySphereTopBar
import com.example.core.utils.DateTimeUtils
import com.example.core.utils.LocalAppStrings
import com.example.data.local.entity.CalendarEventEntity
import com.example.data.local.entity.CalendarEventType
import java.util.Calendar

@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val ext = StudySphereTheme.extended

    var showDialog by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<CalendarEventEntity?>(null) }

    val eventDays = remember(state.allEvents) {
        state.allEvents.map { DateTimeUtils.todayEpochDay(it.startMillis) }.toSet()
    }

    CosmicBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                StudySphereTopBar(
                    title = strings.studyCalendar,
                    onBack = onBack
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = {
                        editingEvent = null
                        showDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_calendar_event_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Event")
                }
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 90.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = state.viewMode == CalendarViewMode.MONTHLY,
                            onClick = { viewModel.setViewMode(CalendarViewMode.MONTHLY) },
                            label = { Text("Monthly") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = state.viewMode == CalendarViewMode.WEEKLY,
                            onClick = { viewModel.setViewMode(CalendarViewMode.WEEKLY) },
                            label = { Text("Weekly") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { viewModel.shiftMonth(-1) }) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
                            }
                            Text(
                                text = state.currentMonthYearLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { viewModel.shiftMonth(1) }) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                            }
                        }
                        Spacer(Modifier.height(8.dp))

                        if (state.viewMode == CalendarViewMode.MONTHLY) {
                            MonthlyGrid(
                                year = state.currentYear,
                                monthZeroBased = state.currentMonthZeroBased,
                                selectedDayEpoch = state.selectedDayEpoch,
                                eventDays = eventDays,
                                onSelectDay = viewModel::selectDay
                            )
                        } else {
                            WeeklyStrip(
                                selectedDayEpoch = state.selectedDayEpoch,
                                eventDays = eventDays,
                                onSelectDay = viewModel::selectDay
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = "Events on ${DateTimeUtils.formatDate(state.selectedDayEpoch * 86_400_000L + 43_200_000L)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (state.selectedDayEvents.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.CalendarMonth,
                            title = "No events scheduled",
                            message = "Plan study sessions, assignments, exams, or personal goals for this day.",
                            actionLabel = "Add Event",
                            onAction = {
                                editingEvent = null
                                showDialog = true
                            }
                        )
                    }
                } else {
                    items(state.selectedDayEvents, key = { it.id }) { ev ->
                        val color = when (ev.eventType) {
                            CalendarEventType.EXAM.name -> MaterialTheme.colorScheme.error
                            CalendarEventType.ASSIGNMENT.name -> ext.warning
                            CalendarEventType.GOAL.name -> ext.success
                            else -> MaterialTheme.colorScheme.primary
                        }
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        StatusBadge(text = ev.eventType.replace("_", " "), color = color)
                                        StatusBadge(text = ev.subjectName, color = ext.cyan)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(ev.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${DateTimeUtils.formatTime(ev.startMillis)} • ${ev.description}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.mutedText
                                    )
                                }
                                IconButton(onClick = {
                                    editingEvent = ev
                                    showDialog = true
                                }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit event", modifier = Modifier.size(19.dp))
                                }
                                IconButton(onClick = { viewModel.deleteEvent(ev) }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Delete event",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        EventEditorDialog(
            initial = editingEvent,
            onDismiss = { showDialog = false },
            onConfirm = { title, desc, type, sub, hour, reminder ->
                viewModel.saveEvent(editingEvent, title, desc, type, sub, hour, reminder)
                showDialog = false
            }
        )
    }
}

@Composable
private fun MonthlyGrid(
    year: Int,
    monthZeroBased: Int,
    selectedDayEpoch: Long,
    eventDays: Set<Long>,
    onSelectDay: (Long) -> Unit
) {
    val ext = StudySphereTheme.extended
    val cal = remember(year, monthZeroBased) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOffset = cal.get(Calendar.DAY_OF_WEEK) - 1
    val headers = listOf("S", "M", "T", "W", "T", "F", "S")

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            headers.forEach { h ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(h, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                }
            }
        }
        val totalCells = firstDayOffset + daysInMonth
        val rows = (totalCells + 6) / 7
        for (r in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (c in 0..6) {
                    val cellIdx = r * 7 + c
                    val dayNum = cellIdx - firstDayOffset + 1
                    if (dayNum in 1..daysInMonth) {
                        val dayMillis = DateTimeUtils.startOfDayMillis(year, monthZeroBased, dayNum)
                        val epoch = DateTimeUtils.todayEpochDay(dayMillis + 3_600_000L)
                        val isSelected = epoch == selectedDayEpoch
                        val hasEvent = epoch in eventDays
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                                    else Color.Transparent
                                )
                                .then(
                                    if (isSelected) Modifier.border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                                    else Modifier
                                )
                                .clickable { onSelectDay(epoch) },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$dayNum",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                                if (hasEvent) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(ext.cyan)
                                    )
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyStrip(
    selectedDayEpoch: Long,
    eventDays: Set<Long>,
    onSelectDay: (Long) -> Unit
) {
    val ext = StudySphereTheme.extended
    val startEpoch = selectedDayEpoch - 3L
    val cal = Calendar.getInstance()
    val dayNames = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (i in 0..6) {
            val epoch = startEpoch + i
            cal.timeInMillis = epoch * 86_400_000L + 43_200_000L
            val dayName = dayNames[cal.get(Calendar.DAY_OF_WEEK) - 1]
            val dayNum = cal.get(Calendar.DAY_OF_MONTH)
            val isSelected = epoch == selectedDayEpoch
            val hasEvent = epoch in eventDays
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    )
                    .clickable { onSelectDay(epoch) }
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(dayName, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                Spacer(Modifier.height(4.dp))
                Text("$dayNum", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                if (hasEvent) {
                    Box(Modifier.size(5.dp).clip(CircleShape).background(ext.cyan))
                }
            }
        }
    }
}

@Composable
private fun EventEditorDialog(
    initial: CalendarEventEntity?,
    onDismiss: () -> Unit,
    onConfirm: (String, String, CalendarEventType, String, Int, Boolean) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var type by remember {
        mutableStateOf(
            runCatching { CalendarEventType.valueOf(initial?.eventType ?: CalendarEventType.STUDY_SESSION.name) }
                .getOrDefault(CalendarEventType.STUDY_SESSION)
        )
    }
    var subject by remember { mutableStateOf(initial?.subjectName ?: "Mathematics") }
    var hour by remember { mutableIntStateOf(16) }
    var reminder by remember { mutableStateOf(initial?.reminderEnabled ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Schedule Event" else "Edit Event") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("calendar_title_input")
                )
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Notes / Details") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CalendarEventType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = { Text(t.name.replace("_", " ")) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(9 to "9 AM", 14 to "2 PM", 18 to "6 PM", 20 to "8 PM").forEach { (h, lbl) ->
                        FilterChip(
                            selected = hour == h,
                            onClick = { hour = h },
                            label = { Text(lbl) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = reminder, onCheckedChange = { reminder = it })
                    Text("Enable deadline reminder")
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(title, description, type, subject, hour, reminder) },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("calendar_save_button")
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
