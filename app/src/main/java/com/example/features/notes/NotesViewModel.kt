package com.example.features.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.datastore.PreferencesManager
import com.example.data.local.entity.NoteEntity
import com.example.data.local.entity.SubjectEntity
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

enum class NoteSortOrder {
    UPDATED_DESC, TITLE_ASC
}

data class NotesUiState(
    val notes: List<NoteEntity> = emptyList(),
    val subjects: List<SubjectEntity> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: String = "All",
    val sortOrder: NoteSortOrder = NoteSortOrder.UPDATED_DESC
)

@OptIn(ExperimentalCoroutinesApi::class)
class NotesViewModel(
    private val preferencesManager: PreferencesManager,
    private val repo: NotesTasksCalendarRepository,
    private val subjectRepository: SubjectRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedCategory = MutableStateFlow("All")
    private val sortOrder = MutableStateFlow(NoteSortOrder.UPDATED_DESC)

    val uiState: StateFlow<NotesUiState> = preferencesManager.preferencesFlow
        .flatMapLatest { prefs ->
            val sid = prefs.loggedInStudentId
            if (sid <= 0L) flowOf(NotesUiState())
            else combine(
                repo.observeNotes(sid),
                subjectRepository.observeSubjects(sid),
                searchQuery,
                selectedCategory,
                sortOrder
            ) { notes, subjects, query, category, sort ->
                val filtered = notes.filter { n ->
                    val matchesQ = query.isBlank() ||
                        n.title.contains(query, true) ||
                        n.content.contains(query, true)
                    val matchesCat = category == "All" || n.category.equals(category, true)
                    matchesQ && matchesCat
                }
                val sorted = when (sort) {
                    NoteSortOrder.UPDATED_DESC -> filtered.sortedWith(
                        compareByDescending<NoteEntity> { it.isPinned }.thenByDescending { it.updatedAt }
                    )
                    NoteSortOrder.TITLE_ASC -> filtered.sortedWith(
                        compareByDescending<NoteEntity> { it.isPinned }.thenBy { it.title.lowercase() }
                    )
                }
                NotesUiState(
                    notes = sorted,
                    subjects = subjects,
                    searchQuery = query,
                    selectedCategory = category,
                    sortOrder = sort
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NotesUiState())

    fun updateSearch(q: String) { searchQuery.value = q }
    fun selectCategory(cat: String) { selectedCategory.value = cat }
    fun toggleSortOrder() {
        sortOrder.value = if (sortOrder.value == NoteSortOrder.UPDATED_DESC) {
            NoteSortOrder.TITLE_ASC
        } else {
            NoteSortOrder.UPDATED_DESC
        }
    }

    suspend fun loadNote(noteId: Long): NoteEntity? = repo.getNoteById(noteId)

    suspend fun saveNote(
        existingId: Long,
        subjectId: Long?,
        title: String,
        content: String,
        category: String,
        isPinned: Boolean
    ): Long {
        val sid = preferencesManager.preferencesFlow.first().loggedInStudentId
        if (sid <= 0L) return existingId
        if (title.isBlank() && content.isBlank()) return existingId
        val existing = if (existingId > 0L) repo.getNoteById(existingId) else null
        val entity = existing?.copy(
            subjectId = subjectId,
            title = title.ifBlank { "Untitled Note" },
            content = content,
            category = category.ifBlank { "General" },
            isPinned = isPinned,
            updatedAt = System.currentTimeMillis()
        ) ?: NoteEntity(
            studentId = sid,
            subjectId = subjectId,
            title = title.ifBlank { "Untitled Note" },
            content = content,
            category = category.ifBlank { "General" },
            isPinned = isPinned
        )
        return repo.saveNote(entity)
    }

    fun togglePin(note: NoteEntity) {
        viewModelScope.launch {
            repo.saveNote(note.copy(isPinned = !note.isPinned), awardActivity = false)
        }
    }

    fun deleteNote(note: NoteEntity) {
        viewModelScope.launch { repo.deleteNote(note) }
    }

    class Factory(
        private val preferencesManager: PreferencesManager,
        private val repo: NotesTasksCalendarRepository,
        private val subjectRepository: SubjectRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return NotesViewModel(preferencesManager, repo, subjectRepository) as T
        }
    }
}
