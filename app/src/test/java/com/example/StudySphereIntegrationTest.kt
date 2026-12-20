package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.datastore.AppLanguage
import com.example.core.datastore.PomodoroMode
import com.example.core.datastore.PreferencesManager
import com.example.core.security.PasswordHasher
import com.example.core.security.SecureKeyVault
import com.example.core.theme.ThemeMode
import com.example.data.backup.BackupManager
import com.example.data.local.database.SampleDataSeeder
import com.example.data.local.database.StudySphereDatabase
import com.example.data.local.entity.CalendarEventEntity
import com.example.data.local.entity.NoteEntity
import com.example.data.local.entity.SubjectEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.repository.AuthRepository
import com.example.data.repository.GamificationRepository
import com.example.data.repository.NotesTasksCalendarRepository
import com.example.data.repository.QuizRepository
import com.example.data.repository.SubjectRepository
import com.example.data.repository.TimerRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StudySphereIntegrationTest {

    private lateinit var context: Context
    private lateinit var db: StudySphereDatabase
    private lateinit var prefs: PreferencesManager
    private lateinit var keyVault: SecureKeyVault
    private lateinit var gamification: GamificationRepository
    private lateinit var authRepo: AuthRepository
    private lateinit var subjectRepo: SubjectRepository
    private lateinit var quizRepo: QuizRepository
    private lateinit var timerRepo: TimerRepository
    private lateinit var notesTasksRepo: NotesTasksCalendarRepository
    private lateinit var backupManager: BackupManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = StudySphereDatabase.buildInMemory(context)
        prefs = PreferencesManager(context)
        keyVault = SecureKeyVault(context)
        keyVault.clearAll()
        gamification = GamificationRepository(db)
        authRepo = AuthRepository(db, prefs, keyVault)
        subjectRepo = SubjectRepository(db, gamification)
        quizRepo = QuizRepository(db, gamification)
        timerRepo = TimerRepository(db, gamification)
        notesTasksRepo = NotesTasksCalendarRepository(db, gamification)
        backupManager = BackupManager(db, prefs)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `password hashing never stores plaintext and verifies correctly`() {
        val hashed = PasswordHasher.hashPassword("StudyPass123")
        assertNotEquals("StudyPass123", hashed.hashBase64)
        assertTrue(PasswordHasher.verifyPassword("StudyPass123", hashed.hashBase64, hashed.saltBase64))
        assertFalse(PasswordHasher.verifyPassword("WrongPass", hashed.hashBase64, hashed.saltBase64))
    }

    @Test
    fun `registration seeds 5 sample subjects once without duplication and login succeeds`() = runBlocking {
        val regResult = authRepo.register("Amina", "amina@study.local", "secret12", "Ace Physics", null)
        assertTrue(regResult.isSuccess)
        val student = regResult.getOrThrow()

        // Calling seeder again must NOT duplicate subjects or quizzes
        SampleDataSeeder.seedStudentStarterDataIfEmpty(db, student.id)
        val subjects = subjectRepo.observeSubjects(student.id).first()
        assertEquals(5, subjects.size)
        val quizzes = quizRepo.observeQuizzes(student.id).first()
        assertEquals(5, quizzes.size)

        // Login with wrong password fails; right password succeeds
        assertTrue(authRepo.login("Amina", "wrongpw").isFailure)
        assertTrue(authRepo.login("Amina", "secret12").isSuccess)
    }

    @Test
    fun `subject crud lesson progress quiz scoring and anti-duplicate achievements`() = runBlocking {
        val student = authRepo.register("Bona", "", "pass1234", "STEM", null).getOrThrow()

        // Create custom subject
        val subId = subjectRepo.saveSubject(
            SubjectEntity(studentId = student.id, name = "Astronomy", category = "STEM")
        )
        assertTrue(subId > 0L)
        assertEquals(6, subjectRepo.observeSubjects(student.id).first().size)

        // Complete a lesson -> awards XP and unlocks FIRST_LESSON once
        val lessons = subjectRepo.observeAllLessons(student.id).first()
        val firstLesson = lessons.first()
        subjectRepo.toggleLessonCompletion(student.id, firstLesson)
        val updatedStudent = db.studentDao().getById(student.id)!!
        assertTrue(updatedStudent.xpPoints >= 85) // 35 lesson + 50 achievement

        val unlockedOnce = db.achievementDao().getUserAchievementsOnce(student.id)
        assertEquals(1, unlockedOnce.size)

        // Quiz scoring
        val quiz = quizRepo.observeQuizzes(student.id).first().first()
        val (_, questions) = quizRepo.getQuizWithQuestions(quiz.id)!!
        val answers = questions.associate { it.id to it.correctOptionIndex }
        val result = quizRepo.submitQuizResult(student.id, quiz, questions, answers, 45)
        assertEquals(100, result.score)
        assertEquals(questions.size, result.correctAnswers)
    }

    @Test
    fun `notes tasks calendar timer and backup restore exclude gemini key and prevent duplicates`() = runBlocking {
        val student = authRepo.register("Chaltu", "", "pass9999", "Medical Prep", null).getOrThrow()
        val secretApiKey = "AIzaTestPersonalKeyForUnitTest123456"
        keyVault.saveApiKey(student.id, secretApiKey)
        assertTrue(keyVault.hasApiKey(student.id))
        assertFalse(keyVault.getMaskedApiKey(student.id)!!.contains("PersonalKey"))

        notesTasksRepo.saveNote(NoteEntity(studentId = student.id, title = "Cell Notes", content = "Mitochondria"))
        notesTasksRepo.saveTask(TaskEntity(studentId = student.id, title = "Lab Report", dueAtMillis = System.currentTimeMillis() + 86_400_000L))
        notesTasksRepo.saveEvent(CalendarEventEntity(studentId = student.id, title = "Bio Exam", startMillis = System.currentTimeMillis() + 100_000L, endMillis = System.currentTimeMillis() + 200_000L))
        timerRepo.recordCompletedSession(student.id, null, "FOCUS", 25)

        // Preferences theme & language & timer snapshot
        prefs.setThemeMode(ThemeMode.LIGHT)
        prefs.setAppLanguage(AppLanguage.AFAAN_OROMOO)
        prefs.saveTimerSnapshot(PomodoroMode.FOCUS, true, System.currentTimeMillis() + 60_000L, 60)
        val currentPrefs = prefs.preferencesFlow.first()
        assertEquals(ThemeMode.LIGHT, currentPrefs.themeMode)
        assertEquals(AppLanguage.AFAAN_OROMOO, currentPrefs.appLanguage)

        // Export JSON backup and confirm Gemini API key is NOT leaked in backup
        val (jsonStr, report) = backupManager.exportToJson(student.id, currentPrefs).getOrThrow()
        assertFalse("Backup must never include Gemini API key", jsonStr.contains(secretApiKey))
        assertTrue(report.subjectsCount >= 5)

        val validated = backupManager.parseAndValidateBackup(jsonStr)
        assertTrue(validated.isSuccess)
        val restoreReport = backupManager.restoreFromBackup(student.id, validated.getOrThrow()).getOrThrow()
        assertEquals(report.subjectsCount, restoreReport.subjectsCount)
        assertEquals(report.notesCount, restoreReport.notesCount)
        assertNotNull(db.studentDao().getById(student.id))
    }
}
