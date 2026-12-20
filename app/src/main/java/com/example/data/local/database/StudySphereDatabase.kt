package com.example.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.AchievementDao
import com.example.data.local.dao.ActivityLogDao
import com.example.data.local.dao.CalendarEventDao
import com.example.data.local.dao.LessonDao
import com.example.data.local.dao.NoteDao
import com.example.data.local.dao.QuizDao
import com.example.data.local.dao.StudentDao
import com.example.data.local.dao.StudySessionDao
import com.example.data.local.dao.SubjectDao
import com.example.data.local.dao.TaskDao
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

@Database(
    entities = [
        StudentEntity::class,
        SubjectEntity::class,
        LessonEntity::class,
        NoteEntity::class,
        TaskEntity::class,
        QuizEntity::class,
        QuestionEntity::class,
        QuizResultEntity::class,
        StudySessionEntity::class,
        CalendarEventEntity::class,
        AchievementEntity::class,
        UserAchievementEntity::class,
        ActivityLogEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class StudySphereDatabase : RoomDatabase() {
    abstract fun studentDao(): StudentDao
    abstract fun subjectDao(): SubjectDao
    abstract fun lessonDao(): LessonDao
    abstract fun noteDao(): NoteDao
    abstract fun taskDao(): TaskDao
    abstract fun quizDao(): QuizDao
    abstract fun studySessionDao(): StudySessionDao
    abstract fun calendarEventDao(): CalendarEventDao
    abstract fun achievementDao(): AchievementDao
    abstract fun activityLogDao(): ActivityLogDao

    companion object {
        const val DATABASE_NAME = "studysphere_local.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE students ADD COLUMN longest_streak INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun build(context: Context): StudySphereDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                StudySphereDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(MIGRATION_1_2)
                .build()
        }

        fun buildInMemory(context: Context): StudySphereDatabase {
            return Room.inMemoryDatabaseBuilder(
                context.applicationContext,
                StudySphereDatabase::class.java
            )
                .allowMainThreadQueries()
                .build()
        }
    }
}
