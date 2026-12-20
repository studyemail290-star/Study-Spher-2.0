package com.example.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "students",
    indices = [
        Index(value = ["name"]),
        Index(value = ["email"])
    ]
)
data class StudentEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "student_id")
    val id: Long = 0,
    val name: String,
    val email: String = "",
    @ColumnInfo(name = "password_hash")
    val passwordHash: String,
    @ColumnInfo(name = "password_salt")
    val passwordSalt: String,
    @ColumnInfo(name = "avatar_uri")
    val avatarUri: String? = null,
    @ColumnInfo(name = "learning_goals")
    val learningGoals: String = "",
    @ColumnInfo(name = "xp_points")
    val xpPoints: Int = 0,
    @ColumnInfo(name = "current_streak")
    val currentStreak: Int = 0,
    @ColumnInfo(name = "longest_streak")
    val longestStreak: Int = 0,
    @ColumnInfo(name = "last_study_day_epoch")
    val lastStudyDayEpoch: Long = 0L,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "subjects",
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["student_id"],
            childColumns = ["student_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["student_id"]), Index(value = ["category"])]
)
data class SubjectEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "student_id")
    val studentId: Long,
    val name: String,
    val description: String = "",
    @ColumnInfo(name = "color_hex")
    val colorHex: String = "#8B5CF6",
    @ColumnInfo(name = "icon_name")
    val iconName: String = "menu_book",
    val category: String = "STEM",
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "lessons",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subject_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["subject_id"]), Index(value = ["is_completed"])]
)
data class LessonEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "subject_id")
    val subjectId: Long,
    val title: String,
    val summary: String,
    val content: String,
    @ColumnInfo(name = "duration_minutes")
    val durationMinutes: Int = 20,
    @ColumnInfo(name = "order_index")
    val orderIndex: Int = 0,
    @ColumnInfo(name = "is_completed")
    val isCompleted: Boolean = false,
    @ColumnInfo(name = "completed_at")
    val completedAt: Long? = null,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "notes",
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["student_id"],
            childColumns = ["student_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subject_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["student_id"]), Index(value = ["subject_id"]), Index(value = ["is_pinned"])]
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "student_id")
    val studentId: Long,
    @ColumnInfo(name = "subject_id")
    val subjectId: Long? = null,
    val title: String,
    val content: String,
    @ColumnInfo(name = "is_pinned")
    val isPinned: Boolean = false,
    val category: String = "General",
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)

enum class TaskPriority {
    LOW, MEDIUM, HIGH
}

@Serializable
@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["student_id"],
            childColumns = ["student_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subject_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["student_id"]),
        Index(value = ["subject_id"]),
        Index(value = ["due_at_millis"]),
        Index(value = ["is_completed"])
    ]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "student_id")
    val studentId: Long,
    @ColumnInfo(name = "subject_id")
    val subjectId: Long? = null,
    val title: String,
    val description: String = "",
    @ColumnInfo(name = "due_at_millis")
    val dueAtMillis: Long,
    val priority: String = TaskPriority.MEDIUM.name,
    @ColumnInfo(name = "is_completed")
    val isCompleted: Boolean = false,
    @ColumnInfo(name = "completed_at")
    val completedAt: Long? = null,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "quizzes",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subject_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["subject_id"])]
)
data class QuizEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "subject_id")
    val subjectId: Long,
    val title: String,
    val description: String = "",
    @ColumnInfo(name = "duration_minutes")
    val durationMinutes: Int = 5,
    val difficulty: String = "Intermediate",
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "questions",
    foreignKeys = [
        ForeignKey(
            entity = QuizEntity::class,
            parentColumns = ["id"],
            childColumns = ["quiz_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["quiz_id"])]
)
data class QuestionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "quiz_id")
    val quizId: Long,
    val prompt: String,
    @ColumnInfo(name = "option_a")
    val optionA: String,
    @ColumnInfo(name = "option_b")
    val optionB: String,
    @ColumnInfo(name = "option_c")
    val optionC: String,
    @ColumnInfo(name = "option_d")
    val optionD: String,
    @ColumnInfo(name = "correct_option_index")
    val correctOptionIndex: Int,
    val explanation: String
)

@Serializable
@Entity(
    tableName = "quiz_results",
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["student_id"],
            childColumns = ["student_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = QuizEntity::class,
            parentColumns = ["id"],
            childColumns = ["quiz_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["student_id"]),
        Index(value = ["quiz_id"]),
        Index(value = ["completed_at"])
    ]
)
data class QuizResultEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "student_id")
    val studentId: Long,
    @ColumnInfo(name = "quiz_id")
    val quizId: Long,
    @ColumnInfo(name = "subject_id")
    val subjectId: Long,
    @ColumnInfo(name = "quiz_title")
    val quizTitle: String,
    val score: Int,
    @ColumnInfo(name = "total_questions")
    val totalQuestions: Int,
    @ColumnInfo(name = "correct_answers")
    val correctAnswers: Int,
    @ColumnInfo(name = "time_taken_seconds")
    val timeTakenSeconds: Int,
    @ColumnInfo(name = "answers_json")
    val answersJson: String,
    @ColumnInfo(name = "xp_earned")
    val xpEarned: Int,
    @ColumnInfo(name = "completed_at")
    val completedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "study_sessions",
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["student_id"],
            childColumns = ["student_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subject_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["student_id"]),
        Index(value = ["subject_id"]),
        Index(value = ["day_epoch"])
    ]
)
data class StudySessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "student_id")
    val studentId: Long,
    @ColumnInfo(name = "subject_id")
    val subjectId: Long? = null,
    val mode: String = "FOCUS",
    @ColumnInfo(name = "duration_minutes")
    val durationMinutes: Int,
    @ColumnInfo(name = "completed_at")
    val completedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "day_epoch")
    val dayEpoch: Long
)

enum class CalendarEventType {
    STUDY_SESSION, ASSIGNMENT, EXAM, GOAL
}

@Serializable
@Entity(
    tableName = "calendar_events",
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["student_id"],
            childColumns = ["student_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["student_id"]), Index(value = ["start_millis"])]
)
data class CalendarEventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "student_id")
    val studentId: Long,
    val title: String,
    val description: String = "",
    @ColumnInfo(name = "event_type")
    val eventType: String = CalendarEventType.STUDY_SESSION.name,
    @ColumnInfo(name = "start_millis")
    val startMillis: Long,
    @ColumnInfo(name = "end_millis")
    val endMillis: Long,
    @ColumnInfo(name = "reminder_enabled")
    val reminderEnabled: Boolean = true,
    @ColumnInfo(name = "subject_name")
    val subjectName: String = "General",
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "achievements",
    indices = [Index(value = ["code"], unique = true)]
)
data class AchievementEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val code: String,
    val title: String,
    @ColumnInfo(name = "title_om")
    val titleOm: String,
    val description: String,
    @ColumnInfo(name = "description_om")
    val descriptionOm: String,
    @ColumnInfo(name = "icon_name")
    val iconName: String,
    @ColumnInfo(name = "xp_reward")
    val xpReward: Int,
    @ColumnInfo(name = "target_count")
    val targetCount: Int,
    val category: String
)

@Serializable
@Entity(
    tableName = "user_achievements",
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["student_id"],
            childColumns = ["student_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = AchievementEntity::class,
            parentColumns = ["id"],
            childColumns = ["achievement_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["student_id", "achievement_id"], unique = true),
        Index(value = ["achievement_id"])
    ]
)
data class UserAchievementEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "student_id")
    val studentId: Long,
    @ColumnInfo(name = "achievement_id")
    val achievementId: Long,
    @ColumnInfo(name = "unlocked_at")
    val unlockedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "activity_logs",
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["student_id"],
            childColumns = ["student_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["student_id"]), Index(value = ["timestamp"])]
)
data class ActivityLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "student_id")
    val studentId: Long,
    val type: String,
    val title: String,
    @ColumnInfo(name = "xp_delta")
    val xpDelta: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)
