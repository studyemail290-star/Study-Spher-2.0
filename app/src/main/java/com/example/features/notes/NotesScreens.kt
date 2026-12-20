package com.example.features.notes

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AssistChip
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.core.utils.DateTimeUtils
import com.example.core.utils.LocalAppStrings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun NotesScreen(
    viewModel: NotesViewModel,
    onBack: () -> Unit,
    onOpenNoteEditor: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val ext = StudySphereTheme.extended

    val categories = remember(state.subjects) {
        (listOf("All", "General") + state.subjects.map { it.name }).distinct()
    }

    CosmicBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                StudySphereTopBar(
                    title = strings.smartNotes,
                    onBack = onBack,
                    actions = {
                        IconButton(onClick = viewModel::toggleSortOrder) {
                            Icon(Icons.Filled.SortByAlpha, contentDescription = "Toggle sort order")
                        }
                    }
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { onOpenNoteEditor(0L) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_note_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = strings.createNote)
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp)
            ) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = viewModel::updateSearch,
                    placeholder = { Text("Search notes...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("notes_search_input")
                )

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = state.selectedCategory == cat,
                            onClick = { viewModel.selectCategory(cat) },
                            label = { Text(cat) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))

                if (state.notes.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Filled.EditNote,
                        title = "No notes found",
                        message = "Capture formulas, summaries, and revision notes offline.",
                        actionLabel = strings.createNote,
                        onAction = { onOpenNoteEditor(0L) }
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 90.dp)
                    ) {
                        items(state.notes, key = { it.id }) { note ->
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { onOpenNoteEditor(note.id) },
                                borderColor = if (note.isPinned) ext.cyan.copy(alpha = 0.45f) else ext.subtleBorder
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        StatusBadge(text = note.category, color = MaterialTheme.colorScheme.primary)
                                        Text(
                                            text = DateTimeUtils.formatShortDate(note.updatedAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ext.mutedText
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = { viewModel.togglePin(note) }) {
                                            Icon(
                                                imageVector = if (note.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                                contentDescription = "Pin note",
                                                tint = if (note.isPinned) ext.cyan else ext.mutedText,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                        IconButton(onClick = { viewModel.deleteNote(note) }) {
                                            Icon(
                                                Icons.Filled.Delete,
                                                contentDescription = "Delete note",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = note.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = note.content,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.mutedText,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NoteEditorScreen(
    noteId: Long,
    viewModel: NotesViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val ext = StudySphereTheme.extended
    val scope = rememberCoroutineScope()

    var currentNoteId by remember { mutableLongStateOf(noteId) }
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("General") }
    var subjectId by remember { mutableStateOf<Long?>(null) }
    var isPinned by remember { mutableStateOf(false) }
    var loaded by remember { mutableStateOf(noteId == 0L) }
    var saveStatus by remember { mutableStateOf("Ready") }

    LaunchedEffect(noteId) {
        if (noteId > 0L) {
            val existing = viewModel.loadNote(noteId)
            if (existing != null) {
                currentNoteId = existing.id
                title = existing.title
                content = existing.content
                category = existing.category
                subjectId = existing.subjectId
                isPinned = existing.isPinned
            }
            loaded = true
        }
    }

    // Auto-save after short typing pause
    LaunchedEffect(title, content, category, isPinned, subjectId, loaded) {
        if (!loaded) return@LaunchedEffect
        if (title.isBlank() && content.isBlank()) return@LaunchedEffect
        saveStatus = "Saving..."
        delay(650L)
        val savedId = viewModel.saveNote(currentNoteId, subjectId, title, content, category, isPinned)
        currentNoteId = savedId
        saveStatus = "Auto-saved"
    }

    CosmicBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                StudySphereTopBar(
                    title = if (currentNoteId == 0L) "New Note" else "Edit Note",
                    subtitle = saveStatus,
                    onBack = onBack,
                    actions = {
                        IconButton(onClick = { isPinned = !isPinned }) {
                            Icon(
                                imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                contentDescription = "Pin note",
                                tint = if (isPinned) ext.cyan else ext.mutedText
                            )
                        }
                        TextButton(
                            onClick = {
                                scope.launch {
                                    val id = viewModel.saveNote(currentNoteId, subjectId, title, content, category, isPinned)
                                    currentNoteId = id
                                    saveStatus = "Saved"
                                    onBack()
                                }
                            },
                            modifier = Modifier.testTag("note_save_button")
                        ) {
                            Text("Done")
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = category == "General",
                        onClick = {
                            category = "General"
                            subjectId = null
                        },
                        label = { Text("General") }
                    )
                    state.subjects.forEach { sub ->
                        FilterChip(
                            selected = category == sub.name,
                            onClick = {
                                category = sub.name
                                subjectId = sub.id
                            },
                            label = { Text(sub.name) }
                        )
                    }
                }

                // Quick Formatting Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "• Bullet" to "\n• ",
                        "## Heading" to "\n## ",
                        "☐ Checklist" to "\n☐ ",
                        "Key Formula" to "\n[Formula]: "
                    ).forEach { (label, snippet) ->
                        AssistChip(
                            onClick = { content += snippet },
                            label = { Text(label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Note Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("note_title_input")
                )

                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Write your study notes...") },
                    minLines = 12,
                    modifier = Modifier.fillMaxWidth().testTag("note_content_input")
                )
            }
        }
    }
}
