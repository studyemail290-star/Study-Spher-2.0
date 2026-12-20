package com.example.app.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute {
    @Serializable data object Splash : AppRoute
    @Serializable data object Onboarding : AppRoute
    @Serializable data object Login : AppRoute
    @Serializable data object Register : AppRoute
    @Serializable data object Dashboard : AppRoute
    @Serializable data object Subjects : AppRoute
    @Serializable data class SubjectDetail(val subjectId: Long) : AppRoute
    @Serializable data class LessonDetail(val lessonId: Long) : AppRoute
    @Serializable data object QuizCenter : AppRoute
    @Serializable data class QuizPlay(val quizId: Long) : AppRoute
    @Serializable data class QuizResult(val resultId: Long) : AppRoute
    @Serializable data object Timer : AppRoute
    @Serializable data object Notes : AppRoute
    @Serializable data class NoteEditor(val noteId: Long = 0L) : AppRoute
    @Serializable data object Tasks : AppRoute
    @Serializable data object Calendar : AppRoute
    @Serializable data object AiAssistant : AppRoute
    @Serializable data object Analytics : AppRoute
    @Serializable data object Achievements : AppRoute
    @Serializable data object Profile : AppRoute
    @Serializable data object Settings : AppRoute
    @Serializable data object GeminiConfig : AppRoute
    @Serializable data object BackupRestore : AppRoute
    @Serializable data object StudyHub : AppRoute
}
