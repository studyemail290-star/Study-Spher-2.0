package com.example.features.dashboard

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.rememberAsyncImagePainter
import com.example.core.notifications.NotificationHelper
import com.example.core.theme.CircularProgressRing
import com.example.core.theme.GlassCard
import com.example.core.theme.StatusBadge
import com.example.core.theme.StudySphereTheme
import com.example.core.theme.WeeklyBarChart
import com.example.core.utils.DateTimeUtils
import com.example.core.utils.LocalAppStrings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onOpenSubjects: () -> Unit,
    onOpenQuizCenter: () -> Unit,
    onOpenTimer: () -> Unit,
    onOpenNewNote: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val ext = StudySphereTheme.extended
    val context = LocalContext.current

    var notificationsGranted by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsGranted = granted
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenProfile)
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(MaterialTheme.colorScheme.primary, ext.cyan)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        val avatar = state.student?.avatarUri
                        if (!avatar.isNullOrBlank()) {
                            Image(
                                painter = rememberAsyncImagePainter(avatar),
                                contentDescription = "Student avatar",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = "Profile",
                                tint = Color.White
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = state.student?.name ?: "Student",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${state.student?.xpPoints ?: 0} ${strings.xpPoints}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.cyan
                            )
                            Text("•", color = ext.mutedText)
                            Icon(
                                Icons.Filled.LocalFireDepartment,
                                contentDescription = null,
                                tint = ext.warning,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "${state.student?.currentStreak ?: 0}d",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.warning
                            )
                        }
                    }
                }

                Row {
                    if (!notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        IconButton(
                            onClick = {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = "Enable notifications",
                                tint = ext.warning
                            )
                        }
                    }
                    IconButton(onClick = onOpenAchievements) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = strings.achievementsTitle,
                            tint = ext.cyan
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("dashboard_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = strings.settingsTitle
                        )
                    }
                }
            }
        }

        // Daily Goal & Streak Hero Card
        item {
            val goalProgress = (state.todayStudyMinutes.toFloat() / state.dailyGoalMinutes.coerceAtLeast(1))
                .coerceIn(0f, 1f)
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = ext.cardBorder
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressRing(
                        progress = goalProgress,
                        size = 86.dp,
                        strokeWidth = 9.dp
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${(goalProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Goal",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.mutedText
                            )
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        StatusBadge(text = strings.dailyGoal, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "${state.todayStudyMinutes} / ${state.dailyGoalMinutes} min today",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${state.completedLessons}/${state.totalLessons} lessons • ${DateTimeUtils.formatMinutesAsHours(state.totalStudyMinutes)} total",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText
                        )
                    }
                }
            }
        }

        // 4 Core Stat Tiles (2x2 Grid)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardStatTile(
                        title = strings.totalSubjects,
                        value = "${state.totalSubjects}",
                        icon = Icons.Filled.MenuBook,
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = onOpenSubjects,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardStatTile(
                        title = strings.completedLessons,
                        value = "${state.completedLessons}",
                        icon = Icons.Filled.CheckCircle,
                        accent = ext.success,
                        onClick = onOpenSubjects,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardStatTile(
                        title = strings.pendingTasks,
                        value = "${state.pendingTasks}",
                        icon = Icons.Filled.TaskAlt,
                        accent = ext.warning,
                        onClick = onOpenTasks,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardStatTile(
                        title = strings.studyHours,
                        value = DateTimeUtils.formatMinutesAsHours(state.totalStudyMinutes),
                        icon = Icons.Filled.Schedule,
                        accent = ext.cyan,
                        onClick = onOpenAnalytics,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick Actions
        item {
            Text(
                text = strings.quickActions,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                maxItemsInEachRow = 3
            ) {
                QuickActionChip(
                    label = strings.addSubject,
                    icon = Icons.Filled.AddCircle,
                    color = MaterialTheme.colorScheme.primary,
                    onClick = onOpenSubjects,
                    modifier = Modifier.weight(1f).testTag("qa_add_subject")
                )
                QuickActionChip(
                    label = strings.createNote,
                    icon = Icons.Filled.EditNote,
                    color = ext.cyan,
                    onClick = onOpenNewNote,
                    modifier = Modifier.weight(1f).testTag("qa_create_note")
                )
                QuickActionChip(
                    label = strings.startQuiz,
                    icon = Icons.Filled.Quiz,
                    color = ext.success,
                    onClick = onOpenQuizCenter,
                    modifier = Modifier.weight(1f).testTag("qa_start_quiz")
                )
                QuickActionChip(
                    label = strings.startTimer,
                    icon = Icons.Filled.Timer,
                    color = ext.electricBlue,
                    onClick = onOpenTimer,
                    modifier = Modifier.weight(1f).testTag("qa_start_timer")
                )
                QuickActionChip(
                    label = strings.addTask,
                    icon = Icons.Filled.TaskAlt,
                    color = ext.warning,
                    onClick = onOpenTasks,
                    modifier = Modifier.weight(1f).testTag("qa_add_task")
                )
                QuickActionChip(
                    label = strings.openAi,
                    icon = Icons.Filled.AutoAwesome,
                    color = Color(0xFFC084FC),
                    onClick = onOpenAi,
                    modifier = Modifier.weight(1f).testTag("qa_open_ai")
                )
            }
        }

        // Weekly Progress Chart
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = onOpenAnalytics
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.weeklyProgress,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "View Analytics →",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.cyan
                    )
                }
                Spacer(Modifier.height(12.dp))
                WeeklyBarChart(
                    labels = state.weeklyDayLabels,
                    values = state.weeklyStudyMinutes
                )
            }
        }

        // Upcoming Deadlines
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = onOpenTasks
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.upcomingDeadlines,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = null,
                        tint = ext.cyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                if (state.upcomingDeadlines.isEmpty()) {
                    Text(
                        text = "No pending deadlines — you are all caught up!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.mutedText
                    )
                } else {
                    state.upcomingDeadlines.forEach { task ->
                        val isOverdue = task.dueAtMillis < System.currentTimeMillis()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = DateTimeUtils.formatDateTime(task.dueAtMillis),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isOverdue) MaterialTheme.colorScheme.error else ext.mutedText
                                )
                            }
                            StatusBadge(
                                text = if (isOverdue) "Overdue" else task.priority,
                                color = if (isOverdue) MaterialTheme.colorScheme.error else ext.warning
                            )
                        }
                    }
                }
            }
        }

        // Recent Activity
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = strings.recentActivities,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                if (state.recentActivities.isEmpty()) {
                    Text(
                        text = "Complete a lesson, quiz, or focus session to see activity.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.mutedText
                    )
                } else {
                    state.recentActivities.forEach { log ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = log.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = DateTimeUtils.formatDateTime(log.timestamp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.mutedText
                                )
                            }
                            if (log.xpDelta > 0) {
                                StatusBadge(text = "+${log.xpDelta} XP", color = ext.success)
                            }
                        }
                    }
                }
            }
        }

        // Extra Quick Jump to Calendar
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = onOpenCalendar
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = ext.electricBlue)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(strings.studyCalendar, style = MaterialTheme.typography.titleSmall)
                            Text("View monthly & weekly schedule", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                    }
                    Text("Open →", style = MaterialTheme.typography.labelMedium, color = ext.cyan)
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun DashboardStatTile(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            color = StudySphereTheme.extended.mutedText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickActionChip(
    label: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.30f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
