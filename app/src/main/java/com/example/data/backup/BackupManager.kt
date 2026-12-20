package com.example.data.backup

import androidx.room.withTransaction
import com.example.core.datastore.AppLanguage
import com.example.core.datastore.PreferencesManager
import com.example.core.datastore.UserPreferences
import com.example.core.theme.ThemeMode
import com.example.data.local.database.StudySphereDatabase
import com.example.data.local.entity.ActivityLogEntity
import com.example.data.local.entity.CalendarEventEntity
import com.example.data.local.entity.LessonEntity
import com.example.data.local.entity.NoteEntity
import com.example.data.local.entity.QuestionEntity
import com.example.data.local.entity.QuizEntity
import com.example.data.local.entity.QuizResultEntity
import com.example.data.local.entity.StudySessionEntity
import com.example.data.local.entity.SubjectEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.UserAchievementEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class BackupSettingsPayload(
    val themeMode: String = ThemeMode.DARK.name,
    val languageCode: String = AppLanguage.ENGLISH.code,
    val dailyStudyGoalMinutes: Int = 90,
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val notificationsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val hapticEnabled: Boolean = true
)

@Serializable
data class BackupProgressPayload(
    val xpPoints: Int = 0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val lastStudyDayEpoch: Long = 0L,
    val learningGoals: String = "",
    val unlockedAchievementCodes: List<String> = emptyList()
)

@Serializable
data class StudySphereBackupPayload(
    val schemaVersion: Int = 2,
    val appName: String = "StudySphere",
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val studentName: String = "",
    val studentEmail: String = "",
    val settings: BackupSettingsPayload = BackupSettingsPayload(),
    val progress: BackupProgressPayload = BackupProgressPayload(),
    val subjects: List<SubjectEntity> = emptyList(),
    val lessons: List<LessonEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
    val tasks: List<TaskEntity> = emptyList(),
    val quizzes: List<QuizEntity> = emptyList(),
    val questions: List<QuestionEntity> = emptyList(),
    val quizResults: List<QuizResultEntity> = emptyList(),
    val studySessions: List<StudySessionEntity> = emptyList(),
    val calendarEvents: List<CalendarEventEntity> = emptyList(),
    val activityLogs: List<ActivityLogEntity> = emptyList()
)

data class BackupOperationReport(
    val subjectsCount: Int,
    val lessonsCount: Int,
    val notesCount: Int,
    val tasksCount: Int,
    val quizzesCount: Int,
    val quizResultsCount: Int,
    val sessionsCount: Int,
    val eventsCount: Int
)

class BackupManager(
    private val db: StudySphereDatabase,
    private val preferencesManager: PreferencesManager
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    /**
     * Exports all student database records, settings, and learning progress as JSON.
     * Security: Intentionally NEVER exports the Gemini API key or password hashes/salts.
     */
    suspend fun exportToJson(studentId: Long, prefs: UserPreferences): Result<Pair<String, BackupOperationReport>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val student = db.studentDao().getById(studentId)
                    ?: throw IllegalStateException("Active student not found.")

                val subjects = db.subjectDao().getSubjectsOnce(studentId)
                val lessons = db.lessonDao().getAllLessonsForStudentOnce(studentId)
                val notes = db.noteDao().getNotesOnce(studentId)
                val tasks = db.taskDao().getTasksOnce(studentId)
                val quizzes = db.quizDao().getQuizzesForStudentOnce(studentId)
                val questions = db.quizDao().getAllQuestionsForStudentOnce(studentId)
                val quizResults = db.quizDao().getQuizResultsOnce(studentId)
                val sessions = db.studySessionDao().getSessionsOnce(studentId)
                val events = db.calendarEventDao().getEventsOnce(studentId)
                val logs = db.activityLogDao().getLogsOnce(studentId)

                val allAchievements = db.achievementDao().getAllAchievementsOnce().associateBy { it.id }
                val unlockedCodes = db.achievementDao().getUserAchievementsOnce(studentId)
                    .mapNotNull { allAchievements[it.achievementId]?.code }

                val payload = StudySphereBackupPayload(
                    schemaVersion = 2,
                    studentName = student.name,
                    studentEmail = student.email,
                    settings = BackupSettingsPayload(
                        themeMode = prefs.themeMode.name,
                        languageCode = prefs.appLanguage.code,
                        dailyStudyGoalMinutes = prefs.dailyStudyGoalMinutes,
                        focusMinutes = prefs.focusMinutes,
                        shortBreakMinutes = prefs.shortBreakMinutes,
                        longBreakMinutes = prefs.longBreakMinutes,
                        notificationsEnabled = prefs.notificationsEnabled,
                        soundEnabled = prefs.soundEnabled,
                        hapticEnabled = prefs.hapticEnabled
                    ),
                    progress = BackupProgressPayload(
                        xpPoints = student.xpPoints,
                        currentStreak = student.currentStreak,
                        longestStreak = student.longestStreak,
                        lastStudyDayEpoch = student.lastStudyDayEpoch,
                        learningGoals = student.learningGoals,
                        unlockedAchievementCodes = unlockedCodes
                    ),
                    subjects = subjects,
                    lessons = lessons,
                    notes = notes,
                    tasks = tasks,
                    quizzes = quizzes,
                    questions = questions,
                    quizResults = quizResults,
                    studySessions = sessions,
                    calendarEvents = events,
                    activityLogs = logs
                )

                val jsonString = json.encodeToString(StudySphereBackupPayload.serializer(), payload)
                val report = BackupOperationReport(
                    subjectsCount = subjects.size,
                    lessonsCount = lessons.size,
                    notesCount = notes.size,
                    tasksCount = tasks.size,
                    quizzesCount = quizzes.size,
                    quizResultsCount = quizResults.size,
                    sessionsCount = sessions.size,
                    eventsCount = events.size
                )
                jsonString to report
            }
        }

    fun parseAndValidateBackup(rawJson: String): Result<StudySphereBackupPayload> {
        return runCatching {
            require(rawJson.isNotBlank()) { "Backup file is empty." }
            val payload = json.decodeFromString(StudySphereBackupPayload.serializer(), rawJson)
            require(payload.appName == "StudySphere") { "Not a valid StudySphere backup file." }
            require(payload.schemaVersion in 1..2) { "Unsupported backup schema version: ${payload.schemaVersion}." }
            payload.subjects.forEach { require(it.name.isNotBlank()) { "Invalid subject entry with blank name." } }
            payload.tasks.forEach { require(it.title.isNotBlank()) { "Invalid task entry with blank title." } }
            payload.notes.forEach { require(it.title.isNotBlank() || it.content.isNotBlank()) { "Invalid empty note entry." } }
            payload
        }
    }

    suspend fun restoreFromBackup(
        studentId: Long,
        payload: StudySphereBackupPayload
    ): Result<BackupOperationReport> = withContext(Dispatchers.IO) {
        runCatching {
            val student = db.studentDao().getById(studentId)
                ?: throw IllegalStateException("Active student account not found.")

            var restoredSubjects = 0
            var restoredLessons = 0
            var restoredNotes = 0
            var restoredTasks = 0
            var restoredQuizzes = 0
            var restoredResults = 0
            var restoredSessions = 0
            var restoredEvents = 0

            db.withTransaction {
                // Replace student's existing study data cleanly after user confirmation
                db.subjectDao().deleteAllForStudent(studentId)
                db.noteDao().deleteAllForStudent(studentId)
                db.taskDao().deleteAllForStudent(studentId)
                db.quizDao().deleteResultsForStudent(studentId)
                db.studySessionDao().deleteAllForStudent(studentId)
                db.calendarEventDao().deleteAllForStudent(studentId)
                db.achievementDao().deleteUserAchievementsForStudent(studentId)
                db.activityLogDao().deleteAllForStudent(studentId)

                // Deduplicate subjects by lowercase name and remap IDs
                val subjectIdMap = mutableMapOf<Long, Long>()
                val seenSubjectNames = mutableSetOf<String>()
                for (sub in payload.subjects) {
                    val key = sub.name.trim().lowercase()
                    if (seenSubjectNames.add(key)) {
                        val newId = db.subjectDao().insert(
                            sub.copy(id = 0, studentId = studentId)
                        )
                        subjectIdMap[sub.id] = newId
                        restoredSubjects++
                    }
                }

                // Lessons mapped to new subject IDs (deduplicated per subject + title)
                val seenLessonKeys = mutableSetOf<String>()
                for (lesson in payload.lessons) {
                    val newSubId = subjectIdMap[lesson.subjectId] ?: continue
                    val dedupKey = "$newSubId::${lesson.title.trim().lowercase()}"
                    if (seenLessonKeys.add(dedupKey)) {
                        db.lessonDao().insert(lesson.copy(id = 0, subjectId = newSubId))
                        restoredLessons++
                    }
                }

                // Quizzes & Questions mapped to new subject/quiz IDs
                val quizIdMap = mutableMapOf<Long, Long>()
                val seenQuizKeys = mutableSetOf<String>()
                for (quiz in payload.quizzes) {
                    val newSubId = subjectIdMap[quiz.subjectId] ?: continue
                    val dedupKey = "$newSubId::${quiz.title.trim().lowercase()}"
                    if (seenQuizKeys.add(dedupKey)) {
                        val newQuizId = db.quizDao().insertQuiz(quiz.copy(id = 0, subjectId = newSubId))
                        quizIdMap[quiz.id] = newQuizId
                        restoredQuizzes++
                    }
                }
                val questionsToInsert = payload.questions.mapNotNull { q ->
                    val newQuizId = quizIdMap[q.quizId] ?: return@mapNotNull null
                    q.copy(id = 0, quizId = newQuizId)
                }
                if (questionsToInsert.isNotEmpty()) {
                    db.quizDao().insertQuestions(questionsToInsert)
                }

                for (qr in payload.quizResults) {
                    val newQuizId = quizIdMap[qr.quizId] ?: continue
                    val newSubId = subjectIdMap[qr.subjectId] ?: 0L
                    db.quizDao().insertResult(
                        qr.copy(
                            id = 0,
                            studentId = studentId,
                            quizId = newQuizId,
                            subjectId = newSubId
                        )
                    )
                    restoredResults++
                }

                // Notes (deduplicated by title + createdAt)
                val seenNotes = mutableSetOf<String>()
                for (note in payload.notes) {
                    val key = "${note.title.trim().lowercase()}::${note.createdAt}"
                    if (seenNotes.add(key)) {
                        db.noteDao().insert(
                            note.copy(
                                id = 0,
                                studentId = studentId,
                                subjectId = note.subjectId?.let { subjectIdMap[it] }
                            )
                        )
                        restoredNotes++
                    }
                }

                // Tasks
                val seenTasks = mutableSetOf<String>()
                for (task in payload.tasks) {
                    val key = "${task.title.trim().lowercase()}::${task.dueAtMillis}"
                    if (seenTasks.add(key)) {
                        db.taskDao().insert(
                            task.copy(
                                id = 0,
                                studentId = studentId,
                                subjectId = task.subjectId?.let { subjectIdMap[it] }
                            )
                        )
                        restoredTasks++
                    }
                }

                // Study sessions
                val seenSessions = mutableSetOf<Long>()
                for (session in payload.studySessions) {
                    if (seenSessions.add(session.completedAt)) {
                        db.studySessionDao().insert(
                            session.copy(
                                id = 0,
                                studentId = studentId,
                                subjectId = session.subjectId?.let { subjectIdMap[it] }
                            )
                        )
                        restoredSessions++
                    }
                }

                // Calendar events
                val seenEvents = mutableSetOf<String>()
                for (ev in payload.calendarEvents) {
                    val key = "${ev.title.trim().lowercase()}::${ev.startMillis}"
                    if (seenEvents.add(key)) {
                        db.calendarEventDao().insert(ev.copy(id = 0, studentId = studentId))
                        restoredEvents++
                    }
                }

                // Activity logs
                for (log in payload.activityLogs.take(50)) {
                    db.activityLogDao().insert(log.copy(id = 0, studentId = studentId))
                }

                // Update student progress
                db.studentDao().update(
                    student.copy(
                        xpPoints = payload.progress.xpPoints.coerceAtLeast(0),
                        currentStreak = payload.progress.currentStreak.coerceAtLeast(0),
                        longestStreak = payload.progress.longestStreak.coerceAtLeast(0),
                        lastStudyDayEpoch = payload.progress.lastStudyDayEpoch,
                        learningGoals = payload.progress.learningGoals.ifBlank { student.learningGoals }
                    )
                )

                // Re-unlock achievements by code without duplicates
                val achievementsByCode = db.achievementDao().getAllAchievementsOnce().associateBy { it.code }
                payload.progress.unlockedAchievementCodes.distinct().forEach { code ->
                    val ach = achievementsByCode[code]
                    if (ach != null) {
                        db.achievementDao().unlockAchievement(
                            UserAchievementEntity(studentId = studentId, achievementId = ach.id)
                        )
                    }
                }
            }

            // Restore settings safely (excluding Gemini API key)
            preferencesManager.applyRestoredSettings(
                themeMode = runCatching { ThemeMode.valueOf(payload.settings.themeMode) }
                    .getOrDefault(ThemeMode.DARK),
                language = AppLanguage.fromCode(payload.settings.languageCode),
                dailyGoalMinutes = payload.settings.dailyStudyGoalMinutes,
                focusMinutes = payload.settings.focusMinutes,
                shortBreakMinutes = payload.settings.shortBreakMinutes,
                longBreakMinutes = payload.settings.longBreakMinutes,
                notificationsEnabled = payload.settings.notificationsEnabled,
                soundEnabled = payload.settings.soundEnabled,
                hapticEnabled = payload.settings.hapticEnabled
            )

            BackupOperationReport(
                subjectsCount = restoredSubjects,
                lessonsCount = restoredLessons,
                notesCount = restoredNotes,
                tasksCount = restoredTasks,
                quizzesCount = restoredQuizzes,
                quizResultsCount = restoredResults,
                sessionsCount = restoredSessions,
                eventsCount = restoredEvents
            )
        }
    }
}
