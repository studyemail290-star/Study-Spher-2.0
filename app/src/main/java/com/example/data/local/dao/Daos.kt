package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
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

@Dao
interface StudentDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(student: StudentEntity): Long

    @Update
    suspend fun update(student: StudentEntity)

    @Query("SELECT * FROM students WHERE student_id = :studentId")
    fun observeStudent(studentId: Long): Flow<StudentEntity?>

    @Query("SELECT * FROM students WHERE student_id = :studentId")
    suspend fun getById(studentId: Long): StudentEntity?

    @Query("SELECT * FROM students WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun getByName(name: String): StudentEntity?

    @Query("SELECT * FROM students WHERE LOWER(email) = LOWER(:email) AND email != '' LIMIT 1")
    suspend fun getByEmail(email: String): StudentEntity?

    @Query("SELECT * FROM students ORDER BY created_at DESC")
    fun observeAll(): Flow<List<StudentEntity>>

    @Query("UPDATE students SET xp_points = xp_points + :xp WHERE student_id = :studentId")
    suspend fun addXp(studentId: Long, xp: Int)

    @Query("DELETE FROM students WHERE student_id = :studentId")
    suspend fun deleteById(studentId: Long)
}

@Dao
interface SubjectDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(subject: SubjectEntity): Long

    @Update
    suspend fun update(subject: SubjectEntity)

    @Delete
    suspend fun delete(subject: SubjectEntity)

    @Query("SELECT * FROM subjects WHERE student_id = :studentId ORDER BY created_at ASC")
    fun observeSubjects(studentId: Long): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects WHERE student_id = :studentId ORDER BY created_at ASC")
    suspend fun getSubjectsOnce(studentId: Long): List<SubjectEntity>

    @Query("SELECT * FROM subjects WHERE id = :subjectId")
    fun observeSubjectById(subjectId: Long): Flow<SubjectEntity?>

    @Query("SELECT * FROM subjects WHERE id = :subjectId")
    suspend fun getSubjectById(subjectId: Long): SubjectEntity?

    @Query("SELECT COUNT(*) FROM subjects WHERE student_id = :studentId")
    suspend fun countForStudent(studentId: Long): Int

    @Query("DELETE FROM subjects WHERE student_id = :studentId")
    suspend fun deleteAllForStudent(studentId: Long)
}

@Dao
interface LessonDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(lesson: LessonEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(lessons: List<LessonEntity>)

    @Update
    suspend fun update(lesson: LessonEntity)

    @Delete
    suspend fun delete(lesson: LessonEntity)

    @Query("SELECT * FROM lessons WHERE subject_id = :subjectId ORDER BY order_index ASC, id ASC")
    fun observeLessonsForSubject(subjectId: Long): Flow<List<LessonEntity>>

    @Query(
        """
        SELECT l.* FROM lessons l
        INNER JOIN subjects s ON l.subject_id = s.id
        WHERE s.student_id = :studentId
        ORDER BY l.subject_id ASC, l.order_index ASC
        """
    )
    fun observeAllLessonsForStudent(studentId: Long): Flow<List<LessonEntity>>

    @Query(
        """
        SELECT l.* FROM lessons l
        INNER JOIN subjects s ON l.subject_id = s.id
        WHERE s.student_id = :studentId
        """
    )
    suspend fun getAllLessonsForStudentOnce(studentId: Long): List<LessonEntity>

    @Query("SELECT * FROM lessons WHERE id = :lessonId")
    fun observeLessonById(lessonId: Long): Flow<LessonEntity?>

    @Query("SELECT * FROM lessons WHERE id = :lessonId")
    suspend fun getLessonById(lessonId: Long): LessonEntity?

    @Query("SELECT COUNT(*) FROM lessons l INNER JOIN subjects s ON l.subject_id = s.id WHERE s.student_id = :studentId AND l.is_completed = 1")
    suspend fun countCompletedLessons(studentId: Long): Int
}

@Dao
interface NoteDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: NoteEntity): Long

    @Update
    suspend fun update(note: NoteEntity)

    @Delete
    suspend fun delete(note: NoteEntity)

    @Query("SELECT * FROM notes WHERE student_id = :studentId ORDER BY is_pinned DESC, updated_at DESC")
    fun observeNotes(studentId: Long): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE student_id = :studentId")
    suspend fun getNotesOnce(studentId: Long): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE id = :noteId")
    suspend fun getById(noteId: Long): NoteEntity?

    @Query("DELETE FROM notes WHERE student_id = :studentId")
    suspend fun deleteAllForStudent(studentId: Long)
}

@Dao
interface TaskDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: TaskEntity): Long

    @Update
    suspend fun update(task: TaskEntity)

    @Delete
    suspend fun delete(task: TaskEntity)

    @Query("SELECT * FROM tasks WHERE student_id = :studentId ORDER BY is_completed ASC, due_at_millis ASC")
    fun observeTasks(studentId: Long): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE student_id = :studentId")
    suspend fun getTasksOnce(studentId: Long): List<TaskEntity>

    @Query("SELECT COUNT(*) FROM tasks WHERE student_id = :studentId AND is_completed = 1")
    suspend fun countCompletedTasks(studentId: Long): Int

    @Query("DELETE FROM tasks WHERE student_id = :studentId")
    suspend fun deleteAllForStudent(studentId: Long)
}

@Dao
interface QuizDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuiz(quiz: QuizEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(questions: List<QuestionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResult(result: QuizResultEntity): Long

    @Query(
        """
        SELECT q.* FROM quizzes q
        INNER JOIN subjects s ON q.subject_id = s.id
        WHERE s.student_id = :studentId
        ORDER BY q.created_at DESC
        """
    )
    fun observeQuizzesForStudent(studentId: Long): Flow<List<QuizEntity>>

    @Query(
        """
        SELECT q.* FROM quizzes q
        INNER JOIN subjects s ON q.subject_id = s.id
        WHERE s.student_id = :studentId
        """
    )
    suspend fun getQuizzesForStudentOnce(studentId: Long): List<QuizEntity>

    @Query("SELECT * FROM quizzes WHERE id = :quizId")
    suspend fun getQuizById(quizId: Long): QuizEntity?

    @Query("SELECT * FROM questions WHERE quiz_id = :quizId ORDER BY id ASC")
    suspend fun getQuestionsForQuiz(quizId: Long): List<QuestionEntity>

    @Query(
        """
        SELECT qu.* FROM questions qu
        INNER JOIN quizzes q ON qu.quiz_id = q.id
        INNER JOIN subjects s ON q.subject_id = s.id
        WHERE s.student_id = :studentId
        """
    )
    suspend fun getAllQuestionsForStudentOnce(studentId: Long): List<QuestionEntity>

    @Query("SELECT * FROM quiz_results WHERE student_id = :studentId ORDER BY completed_at DESC")
    fun observeQuizResults(studentId: Long): Flow<List<QuizResultEntity>>

    @Query("SELECT * FROM quiz_results WHERE student_id = :studentId ORDER BY completed_at DESC")
    suspend fun getQuizResultsOnce(studentId: Long): List<QuizResultEntity>

    @Query("SELECT * FROM quiz_results WHERE id = :resultId")
    suspend fun getQuizResultById(resultId: Long): QuizResultEntity?

    @Query("DELETE FROM quiz_results WHERE student_id = :studentId")
    suspend fun deleteResultsForStudent(studentId: Long)

    @Transaction
    suspend fun createQuizWithQuestions(quiz: QuizEntity, questions: List<QuestionEntity>): Long {
        val quizId = insertQuiz(quiz)
        insertQuestions(questions.map { it.copy(quizId = quizId) })
        return quizId
    }
}

@Dao
interface StudySessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: StudySessionEntity): Long

    @Query("SELECT * FROM study_sessions WHERE student_id = :studentId ORDER BY completed_at DESC")
    fun observeSessions(studentId: Long): Flow<List<StudySessionEntity>>

    @Query("SELECT * FROM study_sessions WHERE student_id = :studentId ORDER BY completed_at DESC")
    suspend fun getSessionsOnce(studentId: Long): List<StudySessionEntity>

    @Query("SELECT COUNT(*) FROM study_sessions WHERE student_id = :studentId AND mode = 'FOCUS'")
    suspend fun countFocusSessions(studentId: Long): Int

    @Query("DELETE FROM study_sessions WHERE student_id = :studentId")
    suspend fun deleteAllForStudent(studentId: Long)
}

@Dao
interface CalendarEventDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: CalendarEventEntity): Long

    @Update
    suspend fun update(event: CalendarEventEntity)

    @Delete
    suspend fun delete(event: CalendarEventEntity)

    @Query("SELECT * FROM calendar_events WHERE student_id = :studentId ORDER BY start_millis ASC")
    fun observeEvents(studentId: Long): Flow<List<CalendarEventEntity>>

    @Query("SELECT * FROM calendar_events WHERE student_id = :studentId")
    suspend fun getEventsOnce(studentId: Long): List<CalendarEventEntity>

    @Query("DELETE FROM calendar_events WHERE student_id = :studentId")
    suspend fun deleteAllForStudent(studentId: Long)
}

@Dao
interface AchievementDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(achievements: List<AchievementEntity>)

    @Query("SELECT * FROM achievements ORDER BY id ASC")
    fun observeAllAchievements(): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements ORDER BY id ASC")
    suspend fun getAllAchievementsOnce(): List<AchievementEntity>

    @Query("SELECT * FROM user_achievements WHERE student_id = :studentId")
    fun observeUserAchievements(studentId: Long): Flow<List<UserAchievementEntity>>

    @Query("SELECT * FROM user_achievements WHERE student_id = :studentId")
    suspend fun getUserAchievementsOnce(studentId: Long): List<UserAchievementEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun unlockAchievement(userAchievement: UserAchievementEntity): Long

    @Query("DELETE FROM user_achievements WHERE student_id = :studentId")
    suspend fun deleteUserAchievementsForStudent(studentId: Long)
}

@Dao
interface ActivityLogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: ActivityLogEntity): Long

    @Query("SELECT * FROM activity_logs WHERE student_id = :studentId ORDER BY timestamp DESC LIMIT 50")
    fun observeRecentLogs(studentId: Long): Flow<List<ActivityLogEntity>>

    @Query("SELECT * FROM activity_logs WHERE student_id = :studentId ORDER BY timestamp DESC")
    suspend fun getLogsOnce(studentId: Long): List<ActivityLogEntity>

    @Query("DELETE FROM activity_logs WHERE student_id = :studentId")
    suspend fun deleteAllForStudent(studentId: Long)
}
