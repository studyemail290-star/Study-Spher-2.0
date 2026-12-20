package com.example.features.subjects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.datastore.PreferencesManager
import com.example.data.local.entity.LessonEntity
import com.example.data.local.entity.SubjectEntity
import com.example.data.repository.SubjectRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SubjectWithProgress(
    val subject: SubjectEntity,
    val totalLessons: Int,
    val completedLessons: Int
) {
    val progress: Float
        get() = if (totalLessons == 0) 0f else completedLessons.toFloat() / totalLessons
}

data class SubjectsUiState(
    val subjects: List<SubjectWithProgress> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: String = "All",
    val categories: List<String> = listOf("All", "STEM", "Life Sciences", "Humanities", "General")
)

@OptIn(ExperimentalCoroutinesApi::class)
class SubjectsViewModel(
    private val preferencesManager: PreferencesManager,
    private val subjectRepository: SubjectRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedCategory = MutableStateFlow("All")

    val uiState: StateFlow<SubjectsUiState> = preferencesManager.preferencesFlow
        .flatMapLatest { prefs ->
            val sid = prefs.loggedInStudentId
            if (sid <= 0L) {
                flowOf(SubjectsUiState())
            } else {
                combine(
                    subjectRepository.observeSubjects(sid),
                    subjectRepository.observeAllLessons(sid),
                    searchQuery,
                    selectedCategory
                ) { subjects, lessons, query, category ->
                    val lessonsBySub = lessons.groupBy { it.subjectId }
                    val filtered = subjects.filter { sub ->
                        val matchesQuery = query.isBlank() ||
                            sub.name.contains(query, ignoreCase = true) ||
                            sub.description.contains(query, ignoreCase = true)
                        val matchesCat = category == "All" || sub.category.equals(category, ignoreCase = true)
                        matchesQuery && matchesCat
                    }.map { sub ->
                        val subLessons = lessonsBySub[sub.id].orEmpty()
                        SubjectWithProgress(
                            subject = sub,
                            totalLessons = subLessons.size,
                            completedLessons = subLessons.count { it.isCompleted }
                        )
                    }
                    val allCats = (listOf("All") + subjects.map { it.category }.distinct()).distinct()
                    SubjectsUiState(
                        subjects = filtered,
                        searchQuery = query,
                        selectedCategory = category,
                        categories = allCats
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SubjectsUiState())

    fun updateSearch(query: String) {
        searchQuery.value = query
    }

    fun selectCategory(category: String) {
        selectedCategory.value = category
    }

    fun observeSubject(subjectId: Long): Flow<SubjectEntity?> =
        subjectRepository.observeSubject(subjectId)

    fun observeLessons(subjectId: Long): Flow<List<LessonEntity>> =
        subjectRepository.observeLessonsForSubject(subjectId)

    fun observeLesson(lessonId: Long): Flow<LessonEntity?> =
        subjectRepository.observeLesson(lessonId)

    fun saveSubject(
        existing: SubjectEntity? = null,
        name: String,
        description: String,
        category: String,
        colorHex: String
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val sid = preferencesManager.preferencesFlow.first().loggedInStudentId
            if (sid <= 0L) return@launch
            val entity = existing?.copy(
                name = name.trim(),
                description = description.trim(),
                category = category.trim().ifBlank { "General" },
                colorHex = colorHex
            ) ?: SubjectEntity(
                studentId = sid,
                name = name.trim(),
                description = description.trim(),
                category = category.trim().ifBlank { "General" },
                colorHex = colorHex
            )
            subjectRepository.saveSubject(entity)
        }
    }

    fun deleteSubject(subject: SubjectEntity) {
        viewModelScope.launch { subjectRepository.deleteSubject(subject) }
    }

    fun saveLesson(
        subjectId: Long,
        existing: LessonEntity? = null,
        title: String,
        summary: String,
        content: String,
        durationMinutes: Int
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val entity = existing?.copy(
                title = title.trim(),
                summary = summary.trim(),
                content = content.trim(),
                durationMinutes = durationMinutes.coerceIn(5, 180)
            ) ?: LessonEntity(
                subjectId = subjectId,
                title = title.trim(),
                summary = summary.trim(),
                content = content.trim(),
                durationMinutes = durationMinutes.coerceIn(5, 180),
                orderIndex = 99
            )
            subjectRepository.saveLesson(entity)
        }
    }

    fun deleteLesson(lesson: LessonEntity) {
        viewModelScope.launch { subjectRepository.deleteLesson(lesson) }
    }

    fun toggleLessonComplete(lesson: LessonEntity) {
        viewModelScope.launch {
            val sid = preferencesManager.preferencesFlow.first().loggedInStudentId
            if (sid > 0L) {
                subjectRepository.toggleLessonCompletion(sid, lesson)
            }
        }
    }

    class Factory(
        private val preferencesManager: PreferencesManager,
        private val subjectRepository: SubjectRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SubjectsViewModel(preferencesManager, subjectRepository) as T
        }
    }
}
