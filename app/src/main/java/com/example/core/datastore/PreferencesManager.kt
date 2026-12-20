package com.example.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "studysphere_prefs")

enum class AppLanguage(val code: String, val displayName: String) {
    ENGLISH("en", "English"),
    AFAAN_OROMOO("om", "Afaan Oromoo");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

enum class PomodoroMode {
    FOCUS, SHORT_BREAK, LONG_BREAK
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val appLanguage: AppLanguage = AppLanguage.ENGLISH,
    val onboardingCompleted: Boolean = false,
    val loggedInStudentId: Long = 0L,
    val dailyStudyGoalMinutes: Int = 90,
    val weeklyGoalSessions: Int = 14,
    val notificationsEnabled: Boolean = true,
    val studyRemindersEnabled: Boolean = true,
    val deadlineRemindersEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val hapticEnabled: Boolean = true,
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val geminiModel: String = DEFAULT_GEMINI_MODEL,
    val aiResponseLanguage: AppLanguage = AppLanguage.ENGLISH,
    val timerMode: PomodoroMode = PomodoroMode.FOCUS,
    val timerIsRunning: Boolean = false,
    val timerEndEpochMillis: Long = 0L,
    val timerRemainingSeconds: Int = 25 * 60
) {
    companion object {
        const val DEFAULT_GEMINI_MODEL = "gemini-2.5-flash"
    }
}

class PreferencesManager(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val LOGGED_IN_STUDENT_ID = longPreferencesKey("logged_in_student_id")
        val DAILY_GOAL_MINUTES = intPreferencesKey("daily_goal_minutes")
        val WEEKLY_GOAL_SESSIONS = intPreferencesKey("weekly_goal_sessions")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val STUDY_REMINDERS_ENABLED = booleanPreferencesKey("study_reminders_enabled")
        val DEADLINE_REMINDERS_ENABLED = booleanPreferencesKey("deadline_reminders_enabled")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        val FOCUS_MINUTES = intPreferencesKey("focus_minutes")
        val SHORT_BREAK_MINUTES = intPreferencesKey("short_break_minutes")
        val LONG_BREAK_MINUTES = intPreferencesKey("long_break_minutes")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val AI_RESPONSE_LANGUAGE = stringPreferencesKey("ai_response_language")
        val TIMER_MODE = stringPreferencesKey("timer_mode")
        val TIMER_IS_RUNNING = booleanPreferencesKey("timer_is_running")
        val TIMER_END_EPOCH_MILLIS = longPreferencesKey("timer_end_epoch_millis")
        val TIMER_REMAINING_SECONDS = intPreferencesKey("timer_remaining_seconds")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val focusMins = prefs[Keys.FOCUS_MINUTES] ?: 25
        UserPreferences(
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name)
            }.getOrDefault(ThemeMode.DARK),
            appLanguage = AppLanguage.fromCode(prefs[Keys.APP_LANGUAGE]),
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            loggedInStudentId = prefs[Keys.LOGGED_IN_STUDENT_ID] ?: 0L,
            dailyStudyGoalMinutes = prefs[Keys.DAILY_GOAL_MINUTES] ?: 90,
            weeklyGoalSessions = prefs[Keys.WEEKLY_GOAL_SESSIONS] ?: 14,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            studyRemindersEnabled = prefs[Keys.STUDY_REMINDERS_ENABLED] ?: true,
            deadlineRemindersEnabled = prefs[Keys.DEADLINE_REMINDERS_ENABLED] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticEnabled = prefs[Keys.HAPTIC_ENABLED] ?: true,
            focusMinutes = focusMins,
            shortBreakMinutes = prefs[Keys.SHORT_BREAK_MINUTES] ?: 5,
            longBreakMinutes = prefs[Keys.LONG_BREAK_MINUTES] ?: 15,
            geminiModel = prefs[Keys.GEMINI_MODEL] ?: UserPreferences.DEFAULT_GEMINI_MODEL,
            aiResponseLanguage = AppLanguage.fromCode(
                prefs[Keys.AI_RESPONSE_LANGUAGE] ?: prefs[Keys.APP_LANGUAGE]
            ),
            timerMode = runCatching {
                PomodoroMode.valueOf(prefs[Keys.TIMER_MODE] ?: PomodoroMode.FOCUS.name)
            }.getOrDefault(PomodoroMode.FOCUS),
            timerIsRunning = prefs[Keys.TIMER_IS_RUNNING] ?: false,
            timerEndEpochMillis = prefs[Keys.TIMER_END_EPOCH_MILLIS] ?: 0L,
            timerRemainingSeconds = prefs[Keys.TIMER_REMAINING_SECONDS] ?: (focusMins * 60)
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        context.dataStore.edit {
            it[Keys.APP_LANGUAGE] = language.code
            it[Keys.AI_RESPONSE_LANGUAGE] = language.code
        }
    }

    suspend fun setAiResponseLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.AI_RESPONSE_LANGUAGE] = language.code }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setLoggedInStudentId(studentId: Long) {
        context.dataStore.edit { it[Keys.LOGGED_IN_STUDENT_ID] = studentId }
    }

    suspend fun setDailyStudyGoalMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.DAILY_GOAL_MINUTES] = minutes.coerceIn(15, 600) }
    }

    suspend fun setWeeklyGoalSessions(sessions: Int) {
        context.dataStore.edit { it[Keys.WEEKLY_GOAL_SESSIONS] = sessions.coerceIn(1, 50) }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setStudyRemindersEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.STUDY_REMINDERS_ENABLED] = enabled }
    }

    suspend fun setDeadlineRemindersEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DEADLINE_REMINDERS_ENABLED] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setHapticEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTIC_ENABLED] = enabled }
    }

    suspend fun setTimerDurations(focus: Int, shortBreak: Int, longBreak: Int) {
        context.dataStore.edit {
            it[Keys.FOCUS_MINUTES] = focus.coerceIn(5, 120)
            it[Keys.SHORT_BREAK_MINUTES] = shortBreak.coerceIn(1, 30)
            it[Keys.LONG_BREAK_MINUTES] = longBreak.coerceIn(5, 60)
        }
    }

    suspend fun setGeminiModel(model: String) {
        context.dataStore.edit {
            it[Keys.GEMINI_MODEL] = model.ifBlank { UserPreferences.DEFAULT_GEMINI_MODEL }
        }
    }

    suspend fun saveTimerSnapshot(
        mode: PomodoroMode,
        isRunning: Boolean,
        endEpochMillis: Long,
        remainingSeconds: Int
    ) {
        context.dataStore.edit {
            it[Keys.TIMER_MODE] = mode.name
            it[Keys.TIMER_IS_RUNNING] = isRunning
            it[Keys.TIMER_END_EPOCH_MILLIS] = endEpochMillis
            it[Keys.TIMER_REMAINING_SECONDS] = remainingSeconds
        }
    }

    suspend fun applyRestoredSettings(
        themeMode: ThemeMode,
        language: AppLanguage,
        dailyGoalMinutes: Int,
        focusMinutes: Int,
        shortBreakMinutes: Int,
        longBreakMinutes: Int,
        notificationsEnabled: Boolean,
        soundEnabled: Boolean,
        hapticEnabled: Boolean
    ) {
        context.dataStore.edit {
            it[Keys.THEME_MODE] = themeMode.name
            it[Keys.APP_LANGUAGE] = language.code
            it[Keys.DAILY_GOAL_MINUTES] = dailyGoalMinutes.coerceIn(15, 600)
            it[Keys.FOCUS_MINUTES] = focusMinutes.coerceIn(5, 120)
            it[Keys.SHORT_BREAK_MINUTES] = shortBreakMinutes.coerceIn(1, 30)
            it[Keys.LONG_BREAK_MINUTES] = longBreakMinutes.coerceIn(5, 60)
            it[Keys.NOTIFICATIONS_ENABLED] = notificationsEnabled
            it[Keys.SOUND_ENABLED] = soundEnabled
            it[Keys.HAPTIC_ENABLED] = hapticEnabled
        }
    }

    suspend fun resetAll() {
        context.dataStore.edit { it.clear() }
    }
}
