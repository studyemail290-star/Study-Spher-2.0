package com.example.features.settings

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.core.datastore.PreferencesManager
import com.example.core.theme.CosmicBackdrop
import com.example.core.theme.GlassCard
import com.example.core.theme.GradientPrimaryButton
import com.example.core.theme.StudySphereTheme
import com.example.core.theme.StudySphereTopBar
import com.example.core.utils.LocalAppStrings
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupOperationReport
import com.example.data.backup.StudySphereBackupPayload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class BackupUiState(
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val lastReport: BackupOperationReport? = null,
    val pendingRestorePayload: StudySphereBackupPayload? = null,
    val errorMessage: String? = null
)

class BackupRestoreViewModel(
    private val appContext: Context,
    private val preferencesManager: PreferencesManager,
    private val backupManager: BackupManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(BackupUiState())
    val uiState: StateFlow<BackupUiState> = _uiState.asStateFlow()

    fun exportToUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.value = BackupUiState(isBusy = true)
            val prefs = preferencesManager.preferencesFlow.first()
            val sid = prefs.loggedInStudentId
            if (sid <= 0L) {
                _uiState.value = BackupUiState(errorMessage = "Please sign in first.")
                return@launch
            }
            val result = backupManager.exportToJson(sid, prefs)
            result.onSuccess { (jsonStr, report) ->
                runCatching {
                    withContext(Dispatchers.IO) {
                        appContext.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(jsonStr.toByteArray(Charsets.UTF_8))
                        } ?: error("Unable to open destination file.")
                    }
                }.onSuccess {
                    _uiState.value = BackupUiState(
                        statusMessage = "Backup exported successfully!",
                        lastReport = report
                    )
                }.onFailure { err ->
                    _uiState.value = BackupUiState(errorMessage = err.localizedMessage ?: "Export failed.")
                }
            }.onFailure { err ->
                _uiState.value = BackupUiState(errorMessage = err.localizedMessage ?: "Export failed.")
            }
        }
    }

    fun inspectImportUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.value = BackupUiState(isBusy = true)
            val rawResult = runCatching {
                withContext(Dispatchers.IO) {
                    appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("Unable to read selected file.")
                }
            }
            rawResult.onFailure { err ->
                _uiState.value = BackupUiState(errorMessage = err.localizedMessage ?: "Could not read file.")
                return@launch
            }
            val parsed = backupManager.parseAndValidateBackup(rawResult.getOrThrow())
            parsed.onSuccess { payload ->
                _uiState.value = BackupUiState(pendingRestorePayload = payload)
            }.onFailure { err ->
                _uiState.value = BackupUiState(errorMessage = "Invalid backup file: ${err.localizedMessage}")
            }
        }
    }

    fun confirmRestore() {
        val payload = _uiState.value.pendingRestorePayload ?: return
        viewModelScope.launch {
            _uiState.value = BackupUiState(isBusy = true)
            val sid = preferencesManager.preferencesFlow.first().loggedInStudentId
            if (sid <= 0L) {
                _uiState.value = BackupUiState(errorMessage = "No active student profile.")
                return@launch
            }
            val result = backupManager.restoreFromBackup(sid, payload)
            result.onSuccess { report ->
                _uiState.value = BackupUiState(
                    statusMessage = "Backup restored cleanly without duplicates!",
                    lastReport = report
                )
            }.onFailure { err ->
                _uiState.value = BackupUiState(errorMessage = "Restore failed: ${err.localizedMessage}")
            }
        }
    }

    fun cancelRestore() {
        _uiState.value = _uiState.value.copy(pendingRestorePayload = null)
    }

    class Factory(
        private val appContext: Context,
        private val preferencesManager: PreferencesManager,
        private val backupManager: BackupManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BackupRestoreViewModel(appContext, preferencesManager, backupManager) as T
        }
    }
}

@Composable
fun BackupRestoreScreen(
    viewModel: BackupRestoreViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val ext = StudySphereTheme.extended

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) viewModel.exportToUri(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) viewModel.inspectImportUri(uri)
    }

    CosmicBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                StudySphereTopBar(title = strings.backupRestoreTitle, onBack = onBack)
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CloudOff, contentDescription = null, tint = ext.cyan)
                        Spacer(Modifier.width(10.dp))
                        Text("Local JSON Archive", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Export your subjects, lessons, notes, tasks, quizzes, quiz results, study sessions, calendar events, XP, and settings to a JSON file using Android Storage Access Framework.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText
                    )
                    Spacer(Modifier.height(14.dp))
                    GradientPrimaryButton(
                        text = "Export JSON Backup",
                        onClick = { exportLauncher.launch("studysphere_backup.json") },
                        icon = Icons.Filled.Upload,
                        modifier = Modifier.fillMaxWidth().testTag("export_backup_button")
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("import_backup_button")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Import JSON Backup")
                    }
                }

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = ext.warning.copy(alpha = 0.35f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Security, contentDescription = null, tint = ext.warning)
                        Spacer(Modifier.width(8.dp))
                        Text("API Key Protection", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "For your security, personal Gemini API keys and account password hashes are never included in exported JSON backup files.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText
                    )
                }

                if (state.isBusy) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        CircularProgressIndicator()
                    }
                }

                state.statusMessage?.let { msg ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = ext.success.copy(alpha = 0.5f)) {
                        Text(msg, style = MaterialTheme.typography.titleSmall, color = ext.success)
                        state.lastReport?.let { r ->
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Subjects: ${r.subjectsCount} • Lessons: ${r.lessonsCount} • Notes: ${r.notesCount}\n" +
                                    "Tasks: ${r.tasksCount} • Quizzes: ${r.quizzesCount} • Results: ${r.quizResultsCount}\n" +
                                    "Sessions: ${r.sessionsCount} • Events: ${r.eventsCount}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText
                            )
                        }
                    }
                }

                state.errorMessage?.let { err ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.5f)) {
                        Text(err, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    state.pendingRestorePayload?.let { payload ->
        AlertDialog(
            onDismissRequest = viewModel::cancelRestore,
            title = { Text("Replace Existing Study Data?") },
            text = {
                Text(
                    "Backup from \"${payload.studentName.ifBlank { "Student" }}\" contains " +
                        "${payload.subjects.size} subjects, ${payload.lessons.size} lessons, " +
                        "${payload.notes.size} notes, and ${payload.tasks.size} tasks.\n\n" +
                        "Confirming will replace your current study records on this account."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = viewModel::confirmRestore,
                    modifier = Modifier.testTag("confirm_restore_button")
                ) { Text("Restore Backup") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelRestore) { Text("Cancel") }
            }
        )
    }
}
