package com.example.features.subjects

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.theme.CosmicBackdrop
import com.example.core.theme.EmptyStateCard
import com.example.core.theme.GlassCard
import com.example.core.theme.StatusBadge
import com.example.core.theme.StudySphereTheme
import com.example.core.theme.StudySphereTopBar
import com.example.core.utils.LocalAppStrings
import com.example.data.local.entity.LessonEntity
import com.example.data.local.entity.SubjectEntity

fun parseSubjectColor(hex: String): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(Color(0xFF8B5CF6))
}

@Composable
fun SubjectsScreen(
    viewModel: SubjectsViewModel,
    onSubjectClick: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val ext = StudySphereTheme.extended

    var showEditor by remember { mutableStateOf(false) }
    var editingSubject by remember { mutableStateOf<SubjectEntity?>(null) }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingSubject = null
                    showEditor = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_subject_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = strings.addSubject)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = strings.subjectsTitle,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::updateSearch,
                placeholder = { Text(strings.searchSubjects) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("subjects_search_input")
            )

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.categories.forEach { cat ->
                    FilterChip(
                        selected = state.selectedCategory == cat,
                        onClick = { viewModel.selectCategory(cat) },
                        label = { Text(cat) }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            if (state.subjects.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Filled.MenuBook,
                    title = "No matching subjects",
                    message = "Create a new subject or clear your search filter.",
                    actionLabel = strings.addSubject,
                    onAction = {
                        editingSubject = null
                        showEditor = true
                    }
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 90.dp)
                ) {
                    items(state.subjects, key = { it.subject.id }) { item ->
                        val accent = parseSubjectColor(item.subject.colorHex)
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("subject_card_${item.subject.id}"),
                            onClick = { onSubjectClick(item.subject.id) },
                            borderColor = accent.copy(alpha = 0.35f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(accent.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Filled.MenuBook,
                                            contentDescription = null,
                                            tint = accent
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = item.subject.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        StatusBadge(text = item.subject.category, color = accent)
                                    }
                                }
                                Row {
                                    IconButton(
                                        onClick = {
                                            editingSubject = item.subject
                                            showEditor = true
                                        }
                                    ) {
                                        Icon(
                                            Icons.Filled.Edit,
                                            contentDescription = strings.edit,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.deleteSubject(item.subject) }
                                    ) {
                                        Icon(
                                            Icons.Filled.Delete,
                                            contentDescription = strings.delete,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            if (item.subject.description.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = item.subject.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.mutedText,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${item.completedLessons}/${item.totalLessons} lessons",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ext.mutedText
                                )
                                Text(
                                    text = "${(item.progress * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { item.progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = accent,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        SubjectEditorDialog(
            initial = editingSubject,
            onDismiss = { showEditor = false },
            onConfirm = { name, desc, cat, color ->
                viewModel.saveSubject(editingSubject, name, desc, cat, color)
                showEditor = false
            }
        )
    }
}

@Composable
private fun SubjectEditorDialog(
    initial: SubjectEntity?,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "STEM") }
    var colorHex by remember { mutableStateOf(initial?.colorHex ?: "#8B5CF6") }

    val palette = listOf("#8B5CF6", "#3B82F6", "#22D3EE", "#22C55E", "#F59E0B", "#EC4899")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Subject" else "Edit Subject") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Subject Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("subject_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category (STEM, Humanities, etc.)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    palette.forEach { hex ->
                        val c = parseSubjectColor(hex)
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(c)
                                .then(
                                    if (colorHex == hex) Modifier.border(2.5.dp, Color.White, CircleShape)
                                    else Modifier
                                )
                                .clickable { colorHex = hex }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name, description, category, colorHex) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("subject_save_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun SubjectDetailScreen(
    subjectId: Long,
    viewModel: SubjectsViewModel,
    onBack: () -> Unit,
    onLessonClick: (Long) -> Unit,
    onStartQuizCenter: () -> Unit
) {
    val subject by viewModel.observeSubject(subjectId).collectAsStateWithLifecycle(initialValue = null)
    val lessons by viewModel.observeLessons(subjectId).collectAsStateWithLifecycle(initialValue = emptyList())
    val ext = StudySphereTheme.extended

    var showLessonDialog by remember { mutableStateOf(false) }
    var editingLesson by remember { mutableStateOf<LessonEntity?>(null) }

    CosmicBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                StudySphereTopBar(
                    title = subject?.name ?: "Subject",
                    subtitle = subject?.category,
                    onBack = onBack,
                    actions = {
                        TextButton(onClick = onStartQuizCenter) {
                            Text("Quizzes", color = ext.cyan)
                        }
                    }
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = {
                        editingLesson = null
                        showLessonDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_lesson_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Lesson")
                }
            }
        ) { innerPadding ->
            val accent = parseSubjectColor(subject?.colorHex ?: "#8B5CF6")
            val completedCount = lessons.count { it.isCompleted }
            val progress = if (lessons.isEmpty()) 0f else completedCount.toFloat() / lessons.size

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 90.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = accent.copy(alpha = 0.4f)
                    ) {
                        Text(
                            text = subject?.description.orEmpty().ifBlank { "Manage your lessons and track progress." },
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.mutedText
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Progress", style = MaterialTheme.typography.labelLarge)
                            Text(
                                "$completedCount / ${lessons.size} completed",
                                style = MaterialTheme.typography.labelLarge,
                                color = accent
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = accent
                        )
                    }
                }

                if (lessons.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.MenuBook,
                            title = "No lessons yet",
                            message = "Add structured lessons to study offline and earn XP.",
                            actionLabel = "Add Lesson",
                            onAction = {
                                editingLesson = null
                                showLessonDialog = true
                            }
                        )
                    }
                } else {
                    items(lessons, key = { it.id }) { lesson ->
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onLessonClick(lesson.id) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { viewModel.toggleLessonComplete(lesson) },
                                    modifier = Modifier.testTag("toggle_lesson_${lesson.id}")
                                ) {
                                    Icon(
                                        imageVector = if (lesson.isCompleted) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                        contentDescription = "Toggle completion",
                                        tint = if (lesson.isCompleted) ext.success else ext.mutedText
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = lesson.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${lesson.durationMinutes} min • ${lesson.summary}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.mutedText,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = {
                                    editingLesson = lesson
                                    showLessonDialog = true
                                }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit lesson", modifier = Modifier.size(19.dp))
                                }
                                IconButton(onClick = { viewModel.deleteLesson(lesson) }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Delete lesson",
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

    if (showLessonDialog) {
        LessonEditorDialog(
            initial = editingLesson,
            onDismiss = { showLessonDialog = false },
            onConfirm = { title, summary, content, mins ->
                viewModel.saveLesson(subjectId, editingLesson, title, summary, content, mins)
                showLessonDialog = false
            }
        )
    }
}

@Composable
private fun LessonEditorDialog(
    initial: LessonEntity?,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, Int) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var summary by remember { mutableStateOf(initial?.summary ?: "") }
    var content by remember { mutableStateOf(initial?.content ?: "") }
    var minutesText by remember { mutableStateOf((initial?.durationMinutes ?: 20).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Lesson" else "Edit Lesson") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Lesson Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("Short Summary") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Study Content") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { minutesText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Duration (minutes)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(title, summary, content, minutesText.toIntOrNull() ?: 20)
                },
                enabled = title.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
