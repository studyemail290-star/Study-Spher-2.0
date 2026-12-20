package com.example.features.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.core.datastore.AppLanguage
import com.example.core.datastore.PreferencesManager
import com.example.core.datastore.UserPreferences
import com.example.core.notifications.NotificationHelper
import com.example.core.security.SecureKeyVault
import com.example.core.theme.CosmicBackdrop
import com.example.core.theme.GlassCard
import com.example.core.theme.StudySphereTheme
import com.example.core.theme.StudySphereTopBar
import com.example.core.theme.ThemeMode
import com.example.core.utils.LocalAppStrings
import com.example.data.local.database.StudySphereDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(
    private val preferencesManager: PreferencesManager,
    private val database: StudySphereDatabase,
    private val keyVault: SecureKeyVault
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesManager.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesManager.setThemeMode(mode) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { preferencesManager.setAppLanguage(language) }
    }

    fun setDailyGoal(minutes: Int) {
        viewModelScope.launch { preferencesManager.setDailyStudyGoalMinutes(minutes) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setNotificationsEnabled(enabled) }
    }

    fun setStudyReminders(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setStudyRemindersEnabled(enabled) }
    }

    fun setDeadlineReminders(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setDeadlineRemindersEnabled(enabled) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setSoundEnabled(enabled) }
    }

    fun setHapticEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setHapticEnabled(enabled) }
    }

    fun resetApplication(onResetDone: () -> Unit) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                database.clearAllTables()
            }
            keyVault.clearAll()
            preferencesManager.resetAll()
            onResetDone()
        }
    }

    class Factory(
        private val preferencesManager: PreferencesManager,
        private val database: StudySphereDatabase,
        private val keyVault: SecureKeyVault
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(preferencesManager, database, keyVault) as T
        }
    }
}

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onOpenGeminiConfig: () -> Unit,
    onOpenBackupRestore: () -> Unit,
    onOpenTimer: () -> Unit,
    onAppResetComplete: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val ext = StudySphereTheme.extended
    val context = LocalContext.current

    var showResetDialog by remember { mutableStateOf(false) }
    var hasNotifPerm by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }
    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasNotifPerm = granted }

    CosmicBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                StudySphereTopBar(title = strings.settingsTitle, onBack = onBack)
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Theme
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(strings.themeLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                ThemeMode.DARK to strings.darkTheme,
                                ThemeMode.LIGHT to strings.lightTheme,
                                ThemeMode.SYSTEM to strings.systemTheme
                            ).forEach { (mode, lbl) ->
                                FilterChip(
                                    selected = prefs.themeMode == mode,
                                    onClick = { viewModel.setThemeMode(mode) },
                                    label = { Text(lbl) },
                                    modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                // Language
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = prefs.appLanguage == lang,
                                    onClick = { viewModel.setLanguage(lang) },
                                    label = { Text(lang.displayName) },
                                    modifier = Modifier.testTag("lang_chip_${lang.code}")
                                )
                            }
                        }
                    }
                }

                // Daily Goal
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(strings.dailyGoal, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${prefs.dailyStudyGoalMinutes} min", style = MaterialTheme.typography.titleSmall, color = ext.cyan)
                        }
                        Slider(
                            value = prefs.dailyStudyGoalMinutes.toFloat(),
                            onValueChange = { viewModel.setDailyGoal(it.toInt()) },
                            valueRange = 15f..240f,
                            steps = 14
                        )
                    }
                }

                // Notifications & Feedback
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Notifications & Feedback", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            OutlinedButton(
                                onClick = { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.Notifications, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Grant Notification Permission")
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                        SettingSwitchRow("Enable Notifications", prefs.notificationsEnabled, viewModel::setNotificationsEnabled)
                        SettingSwitchRow("Study Reminders", prefs.studyRemindersEnabled, viewModel::setStudyReminders)
                        SettingSwitchRow("Deadline Reminders", prefs.deadlineRemindersEnabled, viewModel::setDeadlineReminders)
                        SettingSwitchRow("Sound Effects", prefs.soundEnabled, viewModel::setSoundEnabled)
                        SettingSwitchRow("Haptic Feedback", prefs.hapticEnabled, viewModel::setHapticEnabled)
                    }
                }

                // Navigation Links
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenTimer) {
                        Text("Pomodoro Timer Defaults", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "Focus ${prefs.focusMinutes}m • Short ${prefs.shortBreakMinutes}m • Long ${prefs.longBreakMinutes}m",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText
                        )
                    }
                }

                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth().testTag("settings_gemini_card"),
                        onClick = onOpenGeminiConfig
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Key, contentDescription = null, tint = ext.cyan)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(strings.geminiConfig, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Configure personal API key & model (${prefs.geminiModel})", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                            }
                        }
                    }
                }

                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth().testTag("settings_backup_card"),
                        onClick = onOpenBackupRestore
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(strings.backupRestoreTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Export or import local JSON study archive", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                            }
                        }
                    }
                }

                // About & Reset
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Info, contentDescription = null, tint = ext.cyan)
                            Spacer(Modifier.width(10.dp))
                            Text("About StudySphere 2.0", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Offline-first native Android study companion built with Kotlin, Jetpack Compose, Room SQLite, and DataStore. All accounts and learning records stay on your device; optional Gemini AI requests use your own API key.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText
                        )
                    }
                }

                item {
                    OutlinedButton(
                        onClick = { showResetDialog = true },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("settings_reset_button")
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(8.dp))
                        Text("Reset Local Application Data", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset StudySphere?") },
            text = { Text("This permanently deletes all local student accounts, subjects, lessons, notes, tasks, quiz history, and your saved Gemini API key on this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        viewModel.resetApplication(onAppResetComplete)
                    }
                ) { Text("Reset Everything", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
