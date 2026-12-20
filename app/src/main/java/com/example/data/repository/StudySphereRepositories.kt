package com.example.data.repository

import androidx.room.withTransaction
import com.example.core.datastore.PreferencesManager
import com.example.core.security.PasswordHasher
import com.example.core.security.SecureKeyVault
import com.example.core.utils.DateTimeUtils
import com.example.data.local.database.SampleDataSeeder
import com.example.data.local.database.StudySphereDatabase
import com.example.data.local.entity.AchievementEntity
import com.example.data.local.entity.ActivityLogEntity
import com.example.data.local.entity.CalendarEventEntity
import com.example.data.local.entity.LessonEntity
import com.example.data.local.entity.NoteEntity
import com.example.data.local.entity.QuestionEntity
import com.example.data.local.entity.QuizEntity
import com.example.data.local.entity.QuizResultEntity
import com.example.data.local.entity.StudentEntity
import com.example.data.local.entity.StudySessionEntity
import com.example.data.local.entity.SubjectEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.UserAchievementEntity
import kotlinx.coroutines.flow.Flow

class AuthRepository(
    private val db: StudySphereDatabase,
    private val prefs: PreferencesManager,
    private val keyVault: SecureKeyVault
) {
    fun observeStudent(studentId: Long): Flow<StudentEntity?> = db.studentDao().observeStudent(studentId)
    fun observeAllStudents(): Flow<List<StudentEntity>> = db.studentDao().observeAll()

    suspend fun register(
        name: String,
        email: String,
        password: String,
        learningGoals: String,
        avatarUri: String?
    ): Result<StudentEntity> = runCatching {
        val cleanName = name.trim()
        val cleanEmail = email.trim()
        require(cleanName.length >= 2) { "Student name must be at least 2 characters." }
        require(password.length >= 6) { "Password must be at least 6 characters." }
        if (db.studentDao().getByName(cleanName) != null) {
            throw IllegalArgumentException("A local student profile with this name already exists.")
        }
        if (cleanEmail.isNotBlank() && db.studentDao().getByEmail(cleanEmail) != null) {
            throw IllegalArgumentException("A local student profile with this email already exists.")
        }

        val hashed = PasswordHasher.hashPassword(password)
        val student = StudentEntity(
            name = cleanName,
            email = cleanEmail,
            passwordHash = hashed.hashBase64,
            passwordSalt = hashed.saltBase64,
            avatarUri = avatarUri,
            learningGoals = learningGoals.trim().ifBlank { "Build daily mastery across STEM & Humanities." }
        )
        val newId = db.studentDao().insert(student)
        SampleDataSeeder.seedStudentStarterDataIfEmpty(db, newId)
        prefs.setLoggedInStudentId(newId)
        keyVault.bindStudent(newId)
        db.studentDao().getById(newId) ?: student.copy(id = newId)
    }

    suspend fun login(identifier: String, password: String): Result<StudentEntity> = runCatching {
        val clean = identifier.trim()
        require(clean.isNotBlank()) { "Enter your student name or email." }
        require(password.isNotBlank()) { "Enter your password." }

        val student = db.studentDao().getByName(clean) ?: db.studentDao().getByEmail(clean)
            ?: throw IllegalArgumentException("No local account found matching \"$clean\".")

        val valid = PasswordHasher.verifyPassword(password, student.passwordHash, student.passwordSalt)
        if (!valid) {
            throw IllegalArgumentException("Incorrect password.")
        }

        SampleDataSeeder.seedStudentStarterDataIfEmpty(db, student.id)
        prefs.setLoggedInStudentId(student.id)
        keyVault.bindStudent(student.id)
        student
    }

    suspend fun updateProfile(
        studentId: Long,
        name: String,
        email: String,
        learningGoals: String,
        avatarUri: String?
    ): Result<Unit> = runCatching {
        val current = db.studentDao().getById(studentId) ?: throw IllegalStateException("Student not found")
        val cleanName = name.trim()
        require(cleanName.length >= 2) { "Name must be at least 2 characters." }
        db.studentDao().update(
            current.copy(
                name = cleanName,
                email = email.trim(),
                learningGoals = learningGoals.trim(),
                avatarUri = avatarUri
            )
        )
    }

    suspend fun logout() {
        prefs.setLoggedInStudentId(0L)
        keyVault.bindStudent(0L)
    }
}

class GamificationRepository(private val db: StudySphereDatabase) {

    fun observeAllAchievements(): Flow<List<AchievementEntity>> = db.achievementDao().observeAllAchievements()
    fun observeUserAchievements(studentId: Long): Flow<List<UserAchievementEntity>> =
        db.achievementDao().observeUserAchievements(studentId)
    fun observeActivityLogs(studentId: Long): Flow<List<ActivityLogEntity>> =
        db.activityLogDao().observeRecentLogs(studentId)

    suspend fun recordStudyActivity(
        studentId: Long,
        type: String,
        title: String,
        baseXp: Int
    ): List<AchievementEntity> {
        val unlockedNow = mutableListOf<AchievementEntity>()
        db.withTransaction {
            SampleDataSeeder.ensureAchievementsSeeded(db)
            val student = db.studentDao().getById(studentId) ?: return@withTransaction
            val today = DateTimeUtils.todayEpochDay()
            val newStreak = when {
                student.lastStudyDayEpoch == 0L -> 1
                student.lastStudyDayEpoch == today -> student.currentStreak.coerceAtLeast(1)
                student.lastStudyDayEpoch == today - 1L -> student.currentStreak + 1
                else -> 1
            }
            val newLongest = maxOf(student.longestStreak, newStreak)

            var bonusXp = 0
            val completedLessons = db.lessonDao().countCompletedLessons(studentId)
            val quizResults = db.quizDao().getQuizResultsOnce(studentId)
            val focusCount = db.studySessionDao().countFocusSessions(studentId)
            val notesCount = db.noteDao().getNotesOnce(studentId).size
            val completedTasks = db.taskDao().countCompletedTasks(studentId)

            val alreadyUnlockedIds = db.achievementDao().getUserAchievementsOnce(studentId)
                .map { it.achievementId }.toSet()
            val allAchievements = db.achievementDao().getAllAchievementsOnce()

            for (ach in allAchievements) {
                if (ach.id in alreadyUnlockedIds) continue
                val qualifies = when (ach.code) {
                    "FIRST_LESSON" -> completedLessons >= 1
                    "FIVE_LESSONS" -> completedLessons >= 5
                    "FIRST_QUIZ" -> quizResults.isNotEmpty()
                    "QUIZ_MASTER" -> quizResults.any { it.score >= 80 }
                    "FIRST_FOCUS" -> focusCount >= 1
                    "FIVE_FOCUS" -> focusCount >= 5
                    "FIRST_NOTE" -> notesCount >= 3
                    "TASK_FINISHER" -> completedTasks >= 3
                    "STREAK_3" -> newStreak >= 3
                    "STREAK_7" -> newStreak >= 7
                    else -> false
                }
                if (qualifies) {
                    val insertedId = db.achievementDao().unlockAchievement(
                        UserAchievementEntity(studentId = studentId, achievementId = ach.id)
                    )
                    if (insertedId > 0L) {
                        bonusXp += ach.xpReward
                        unlockedNow.add(ach)
                        db.activityLogDao().insert(
                            ActivityLogEntity(
                                studentId = studentId,
                                type = "ACHIEVEMENT",
                                title = "Unlocked: ${ach.title}",
                                xpDelta = ach.xpReward
                            )
                        )
                    }
                }
            }

            db.studentDao().update(
                student.copy(
                    xpPoints = student.xpPoints + baseXp + bonusXp,
                    currentStreak = newStreak,
                    longestStreak = newLongest,
                    lastStudyDayEpoch = today
                )
            )
            db.activityLogDao().insert(
                ActivityLogEntity(
                    studentId = studentId,
                    type = type,
                    title = title,
                    xpDelta = baseXp
                )
            )
        }
        return unlockedNow
    }
}

class SubjectRepository(
    private val db: StudySphereDatabase,
    private val gamification: GamificationRepository
) {
    fun observeSubjects(studentId: Long): Flow<List<SubjectEntity>> =
        db.subjectDao().observeSubjects(studentId)

    fun observeSubject(subjectId: Long): Flow<SubjectEntity?> =
        db.subjectDao().observeSubjectById(subjectId)

    fun observeLessonsForSubject(subjectId: Long): Flow<List<LessonEntity>> =
        db.lessonDao().observeLessonsForSubject(subjectId)

    fun observeAllLessons(studentId: Long): Flow<List<LessonEntity>> =
        db.lessonDao().observeAllLessonsForStudent(studentId)

    fun observeLesson(lessonId: Long): Flow<LessonEntity?> =
        db.lessonDao().observeLessonById(lessonId)

    suspend fun saveSubject(subject: SubjectEntity): Long =
        if (subject.id == 0L) db.subjectDao().insert(subject) else {
            db.subjectDao().update(subject)
            subject.id
        }

    suspend fun deleteSubject(subject: SubjectEntity) = db.subjectDao().delete(subject)

    suspend fun saveLesson(lesson: LessonEntity): Long =
        if (lesson.id == 0L) db.lessonDao().insert(lesson) else {
            db.lessonDao().update(lesson)
            lesson.id
        }

    suspend fun deleteLesson(lesson: LessonEntity) = db.lessonDao().delete(lesson)

    suspend fun toggleLessonCompletion(studentId: Long, lesson: LessonEntity) {
        val nowComplete = !lesson.isCompleted
        db.lessonDao().update(
            lesson.copy(
                isCompleted = nowComplete,
                completedAt = if (nowComplete) System.currentTimeMillis() else null
            )
        )
        if (nowComplete) {
            gamification.recordStudyActivity(
                studentId = studentId,
                type = "LESSON",
                title = "Completed lesson: ${lesson.title}",
                baseXp = 35
            )
        }
    }
}

class QuizRepository(
    private val db: StudySphereDatabase,
    private val gamification: GamificationRepository
) {
    fun observeQuizzes(studentId: Long): Flow<List<QuizEntity>> =
        db.quizDao().observeQuizzesForStudent(studentId)

    fun observeResults(studentId: Long): Flow<List<QuizResultEntity>> =
        db.quizDao().observeQuizResults(studentId)

    suspend fun getQuizWithQuestions(quizId: Long): Pair<QuizEntity, List<QuestionEntity>>? {
        val quiz = db.quizDao().getQuizById(quizId) ?: return null
        val questions = db.quizDao().getQuestionsForQuiz(quizId)
        return quiz to questions
    }

    suspend fun getQuizResult(resultId: Long): QuizResultEntity? =
        db.quizDao().getQuizResultById(resultId)

    suspend fun createQuiz(quiz: QuizEntity, questions: List<QuestionEntity>): Long =
        db.quizDao().createQuizWithQuestions(quiz, questions)

    suspend fun submitQuizResult(
        studentId: Long,
        quiz: QuizEntity,
        questions: List<QuestionEntity>,
        selectedAnswers: Map<Long, Int>,
        timeTakenSeconds: Int
    ): QuizResultEntity {
        val correctCount = questions.count { q -> selectedAnswers[q.id] == q.correctOptionIndex }
        val total = questions.size.coerceAtLeast(1)
        val scorePercent = ((correctCount * 100.0) / total).toInt()
        val xp = 25 + correctCount * 15 + if (scorePercent >= 80) 30 else 0
        val answersEncoded = questions.joinToString(",") { q ->
            "${q.id}:${selectedAnswers[q.id] ?: -1}"
        }
        val entity = QuizResultEntity(
            studentId = studentId,
            quizId = quiz.id,
            subjectId = quiz.subjectId,
            quizTitle = quiz.title,
            score = scorePercent,
            totalQuestions = total,
            correctAnswers = correctCount,
            timeTakenSeconds = timeTakenSeconds,
            answersJson = answersEncoded,
            xpEarned = xp
        )
        val resultId = db.quizDao().insertResult(entity)
        gamification.recordStudyActivity(
            studentId = studentId,
            type = "QUIZ",
            title = "Scored $scorePercent% on ${quiz.title}",
            baseXp = xp
        )
        return entity.copy(id = resultId)
    }
}

class TimerRepository(
    private val db: StudySphereDatabase,
    private val gamification: GamificationRepository
) {
    fun observeSessions(studentId: Long): Flow<List<StudySessionEntity>> =
        db.studySessionDao().observeSessions(studentId)

    suspend fun recordCompletedSession(
        studentId: Long,
        subjectId: Long?,
        mode: String,
        durationMinutes: Int
    ) {
        val now = System.currentTimeMillis()
        db.studySessionDao().insert(
            StudySessionEntity(
                studentId = studentId,
                subjectId = subjectId,
                mode = mode,
                durationMinutes = durationMinutes,
                completedAt = now,
                dayEpoch = DateTimeUtils.todayEpochDay(now)
            )
        )
        if (mode == "FOCUS") {
            gamification.recordStudyActivity(
                studentId = studentId,
                type = "FOCUS",
                title = "Completed ${durationMinutes}m Focus Pomodoro",
                baseXp = (durationMinutes * 2).coerceAtLeast(20)
            )
        }
    }
}

class NotesTasksCalendarRepository(
    private val db: StudySphereDatabase,
    private val gamification: GamificationRepository
) {
    fun observeNotes(studentId: Long): Flow<List<NoteEntity>> = db.noteDao().observeNotes(studentId)
    suspend fun getNoteById(noteId: Long): NoteEntity? = db.noteDao().getById(noteId)

    suspend fun saveNote(note: NoteEntity, awardActivity: Boolean = true): Long {
        val isNew = note.id == 0L
        val id = if (isNew) {
            db.noteDao().insert(note)
        } else {
            db.noteDao().update(note.copy(updatedAt = System.currentTimeMillis()))
            note.id
        }
        if (isNew && awardActivity) {
            gamification.recordStudyActivity(
                studentId = note.studentId,
                type = "NOTE",
                title = "Created note: ${note.title.ifBlank { "Untitled" }}",
                baseXp = 15
            )
        }
        return id
    }

    suspend fun deleteNote(note: NoteEntity) = db.noteDao().delete(note)

    fun observeTasks(studentId: Long): Flow<List<TaskEntity>> = db.taskDao().observeTasks(studentId)

    suspend fun saveTask(task: TaskEntity): Long =
        if (task.id == 0L) db.taskDao().insert(task) else {
            db.taskDao().update(task)
            task.id
        }

    suspend fun deleteTask(task: TaskEntity) = db.taskDao().delete(task)

    suspend fun toggleTaskCompleted(task: TaskEntity) {
        val next = !task.isCompleted
        db.taskDao().update(
            task.copy(
                isCompleted = next,
                completedAt = if (next) System.currentTimeMillis() else null
            )
        )
        if (next) {
            gamification.recordStudyActivity(
                studentId = task.studentId,
                type = "TASK",
                title = "Finished task: ${task.title}",
                baseXp = 25
            )
        }
    }

    fun observeCalendarEvents(studentId: Long): Flow<List<CalendarEventEntity>> =
        db.calendarEventDao().observeEvents(studentId)

    suspend fun saveEvent(event: CalendarEventEntity): Long =
        if (event.id == 0L) db.calendarEventDao().insert(event) else {
            db.calendarEventDao().update(event)
            event.id
        }

    suspend fun deleteEvent(event: CalendarEventEntity) = db.calendarEventDao().delete(event)
}
