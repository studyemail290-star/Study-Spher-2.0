package com.example.features.timer

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.datastore.PomodoroMode
import com.example.core.theme.CircularProgressRing
import com.example.core.theme.GlassCard
import com.example.core.theme.GradientPrimaryButton
import com.example.core.theme.MonoFontFamily
import com.example.core.theme.StatusBadge
import com.example.core.theme.StudySphereTheme
import com.example.core.utils.DateTimeUtils
import com.example.core.utils.LocalAppStrings

@Composable
fun TimerScreen(
    viewModel: TimerViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val ext = StudySphereTheme.extended
    val lifecycleOwner = LocalLifecycleOwner.current

    var showCustomDialog by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.restoreTimestampedTimer()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.studyTimer,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = { showCustomDialog = true },
                    modifier = Modifier.testTag("timer_customize_button")
                ) {
                    Icon(Icons.Filled.Tune, contentDescription = "Custom durations")
                }
            }
        }

        // Mode Tabs
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    PomodoroMode.FOCUS to strings.focusMode,
                    PomodoroMode.SHORT_BREAK to strings.shortBreak,
                    PomodoroMode.LONG_BREAK to strings.longBreak
                ).forEach { (mode, label) ->
                    FilterChip(
                        selected = state.mode == mode,
                        onClick = { viewModel.selectMode(mode) },
                        label = { Text(label) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Subject selector
        if (state.subjects.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = state.selectedSubjectId == null,
                        onClick = { viewModel.selectSubject(null) },
                        label = { Text("General Focus") }
                    )
                    state.subjects.forEach { sub ->
                        FilterChip(
                            selected = state.selectedSubjectId == sub.id,
                            onClick = { viewModel.selectSubject(sub.id) },
                            label = { Text(sub.name) }
                        )
                    }
                }
            }
        }

        // Timer Ring
        item {
            val progress = if (state.totalSeconds == 0) 0f
            else state.remainingSeconds.toFloat() / state.totalSeconds.toFloat()

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = ext.cardBorder
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressRing(
                        progress = progress,
                        size = 210.dp,
                        strokeWidth = 14.dp,
                        primaryColor = when (state.mode) {
                            PomodoroMode.FOCUS -> MaterialTheme.colorScheme.primary
                            PomodoroMode.SHORT_BREAK -> ext.success
                            PomodoroMode.LONG_BREAK -> ext.cyan
                        }
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = DateTimeUtils.formatTimer(state.remainingSeconds),
                                style = MaterialTheme.typography.displayLarge.copy(fontFamily = MonoFontFamily),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("timer_display")
                            )
                            Text(
                                text = if (state.isRunning) "Running" else "Paused",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.cyan
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.reset() },
                            modifier = Modifier.weight(1f).height(52.dp).testTag("timer_reset_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Reset")
                        }

                        GradientPrimaryButton(
                            text = if (state.isRunning) "Pause" else "Start",
                            onClick = {
                                if (state.isRunning) viewModel.pause() else viewModel.startOrResume()
                            },
                            icon = if (state.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            modifier = Modifier.weight(1.4f),
                            testTag = "timer_start_pause_button"
                        )
                    }
                }
            }
        }

        // Daily Stats
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "${state.todayFocusCount}",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text("Today Sessions", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "${state.todayFocusMinutes}m",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = ext.cyan
                        )
                        Text("Focus Today", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                    }
                }
            }
        }

        if (state.history.isNotEmpty()) {
            item {
                Text("Focus History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(state.history, key = { it.id }) { session ->
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = session.mode.replace("_", " "),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = DateTimeUtils.formatDateTime(session.completedAt),
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText
                            )
                        }
                        StatusBadge(
                            text = "${session.durationMinutes} min",
                            color = if (session.mode == "FOCUS") MaterialTheme.colorScheme.primary else ext.success
                        )
                    }
                }
            }
        }
    }

    if (showCustomDialog) {
        var focusStr by remember { mutableStateOf(state.focusMinutes.toString()) }
        var shortStr by remember { mutableStateOf(state.shortBreakMinutes.toString()) }
        var longStr by remember { mutableStateOf(state.longBreakMinutes.toString()) }

        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            title = { Text("Custom Timer Durations") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = focusStr,
                        onValueChange = { focusStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Focus (minutes)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = shortStr,
                        onValueChange = { shortStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Short Break (minutes)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = longStr,
                        onValueChange = { longStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Long Break (minutes)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateCustomDurations(
                        focusStr.toIntOrNull() ?: 25,
                        shortStr.toIntOrNull() ?: 5,
                        longStr.toIntOrNull() ?: 15
                    )
                    showCustomDialog = false
                }) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDialog = false }) { Text("Cancel") }
            }
        )
    }
}
