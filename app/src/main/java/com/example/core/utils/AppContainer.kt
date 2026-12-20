package com.example.core.utils

import android.content.Context
import com.example.core.datastore.PreferencesManager
import com.example.core.notifications.NotificationHelper
import com.example.core.security.SecureKeyVault
import com.example.data.backup.BackupManager
import com.example.data.local.database.StudySphereDatabase
import com.example.data.remote.GeminiApiService
import com.example.data.repository.AuthRepository
import com.example.data.repository.GamificationRepository
import com.example.data.repository.NotesTasksCalendarRepository
import com.example.data.repository.QuizRepository
import com.example.data.repository.SubjectRepository
import com.example.data.repository.TimerRepository

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val database: StudySphereDatabase = StudySphereDatabase.build(appContext)
    val preferencesManager: PreferencesManager = PreferencesManager(appContext)
    val secureKeyVault: SecureKeyVault = SecureKeyVault(appContext)
    val geminiApiService: GeminiApiService = GeminiApiService()

    val gamificationRepository = GamificationRepository(database)
    val authRepository = AuthRepository(database, preferencesManager, secureKeyVault)
    val subjectRepository = SubjectRepository(database, gamificationRepository)
    val quizRepository = QuizRepository(database, gamificationRepository)
    val timerRepository = TimerRepository(database, gamificationRepository)
    val notesTasksCalendarRepository = NotesTasksCalendarRepository(database, gamificationRepository)
    val backupManager = BackupManager(database, preferencesManager)

    init {
        NotificationHelper.createChannels(appContext)
    }
}
