package com.example.features.lessons

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.theme.CosmicBackdrop
import com.example.core.theme.GlassCard
import com.example.core.theme.GradientPrimaryButton
import com.example.core.theme.StatusBadge
import com.example.core.theme.StudySphereTheme
import com.example.core.theme.StudySphereTopBar
import com.example.features.subjects.SubjectsViewModel

@Composable
fun LessonDetailScreen(
    lessonId: Long,
    viewModel: SubjectsViewModel,
    onBack: () -> Unit,
    onOpenAiAssistant: () -> Unit,
    onCreateNote: () -> Unit
) {
    val lesson by viewModel.observeLesson(lessonId).collectAsStateWithLifecycle(initialValue = null)
    val ext = StudySphereTheme.extended

    CosmicBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                StudySphereTopBar(
                    title = lesson?.title ?: "Lesson",
                    onBack = onBack
                )
            }
        ) { innerPadding ->
            val current = lesson
            if (current == null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Loading lesson...", color = ext.mutedText)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Schedule, contentDescription = null, tint = ext.cyan)
                                Spacer(Modifier.width(6.dp))
                                Text("${current.durationMinutes} min study", style = MaterialTheme.typography.labelLarge)
                            }
                            StatusBadge(
                                text = if (current.isCompleted) "Completed (+35 XP)" else "In Progress",
                                color = if (current.isCompleted) ext.success else ext.warning
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = current.summary,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Lesson Notes",
                            style = MaterialTheme.typography.titleSmall,
                            color = ext.cyan
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = current.content,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onCreateNote,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.EditNote, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Take Note")
                        }
                        OutlinedButton(
                            onClick = onOpenAiAssistant,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Ask AI")
                        }
                    }

                    GradientPrimaryButton(
                        text = if (current.isCompleted) "Completed ✓ (Tap to Undo)" else "Mark Lesson Complete (+35 XP)",
                        onClick = { viewModel.toggleLessonComplete(current) },
                        icon = Icons.Filled.CheckCircle,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "lesson_complete_button"
                    )
                }
            }
        }
    }
}
