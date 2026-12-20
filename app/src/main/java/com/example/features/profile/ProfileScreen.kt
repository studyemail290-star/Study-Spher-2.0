package com.example.features.profile

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.rememberAsyncImagePainter
import com.example.core.datastore.PreferencesManager
import com.example.core.theme.CosmicBackdrop
import com.example.core.theme.GlassCard
import com.example.core.theme.StatusBadge
import com.example.core.theme.StudySphereTheme
import com.example.core.theme.StudySphereTopBar
import com.example.core.utils.DateTimeUtils
import com.example.core.utils.LocalAppStrings
import com.example.data.local.entity.LessonEntity
import com.example.data.local.entity.StudentEntity
import com.example.data.local.entity.StudySessionEntity
import com.example.data.local.entity.SubjectEntity
import com.example.data.local.entity.UserAchievementEntity
import com.example.data.repository.AuthRepository
import com.example.data.repository.GamificationRepository
import com.example.data.repository.SubjectRepository
import com.example.data.repository.TimerRepository
import com.example.features.subjects.parseSubjectColor
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileSubjectStat(
    val name: String,
    val colorHex: String,
    val completed: Int,
    val total: Int
)

data class ProfileUiState(
    val student: StudentEntity? = null,
    val completedLessons: Int = 0,
    val totalStudyMinutes: Int = 0,
    val unlockedBadgesCount: Int = 0,
    val subjectStats: List<ProfileSubjectStat> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModel(
    preferencesManager: PreferencesManager,
    private val authRepository: AuthRepository,
    subjectRepository: SubjectRepository,
    timerRepository: TimerRepository,
    gamificationRepository: GamificationRepository
) : ViewModel() {

    val uiState: StateFlow<ProfileUiState> = preferencesManager.preferencesFlow
        .flatMapLatest { prefs ->
            val sid = prefs.loggedInStudentId
            if (sid <= 0L) flowOf(ProfileUiState())
            else combine(
                authRepository.observeStudent(sid),
                subjectRepository.observeSubjects(sid),
                subjectRepository.observeAllLessons(sid),
                timerRepository.observeSessions(sid),
                gamificationRepository.observeUserAchievements(sid)
            ) { student: StudentEntity?,
                subjects: List<SubjectEntity>,
                lessons: List<LessonEntity>,
                sessions: List<StudySessionEntity>,
                badges: List<UserAchievementEntity> ->
                val bySub = lessons.groupBy { it.subjectId }
                ProfileUiState(
                    student = student,
                    completedLessons = lessons.count { it.isCompleted },
                    totalStudyMinutes = sessions.filter { it.mode == "FOCUS" }.sumOf { it.durationMinutes },
                    unlockedBadgesCount = badges.size,
                    subjectStats = subjects.map { sub ->
                        val list = bySub[sub.id].orEmpty()
                        ProfileSubjectStat(sub.name, sub.colorHex, list.count { it.isCompleted }, list.size)
                    }
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProfileUiState())

    fun updateProfile(name: String, email: String, goals: String, avatarUri: String?) {
        val current = uiState.value.student ?: return
        viewModelScope.launch {
            authRepository.updateProfile(current.id, name, email, goals, avatarUri)
        }
    }

    fun logout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            onLoggedOut()
        }
    }

    class Factory(
        private val preferencesManager: PreferencesManager,
        private val authRepository: AuthRepository,
        private val subjectRepository: SubjectRepository,
        private val timerRepository: TimerRepository,
        private val gamificationRepository: GamificationRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ProfileViewModel(
                preferencesManager,
                authRepository,
                subjectRepository,
                timerRepository,
                gamificationRepository
            ) as T
        }
    }
}

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onBack: () -> Unit,
    onOpenAchievements: () -> Unit,
    onLoggedOut: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val ext = StudySphereTheme.extended
    val context = LocalContext.current

    var showEditDialog by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        val student = state.student
        if (uri != null && student != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.updateProfile(student.name, student.email, student.learningGoals, uri.toString())
        }
    }

    CosmicBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                StudySphereTopBar(
                    title = strings.profileTitle,
                    onBack = onBack,
                    actions = {
                        IconButton(
                            onClick = { showEditDialog = true },
                            modifier = Modifier.testTag("profile_edit_button")
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit profile")
                        }
                    }
                )
            }
        ) { innerPadding ->
            val student = state.student
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = ext.cardBorder) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(MaterialTheme.colorScheme.primary, ext.cyan)
                                        )
                                    )
                                    .clickable {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (!student?.avatarUri.isNullOrBlank()) {
                                    Image(
                                        painter = rememberAsyncImagePainter(student?.avatarUri),
                                        contentDescription = "Profile photo",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Icon(Icons.Filled.Person, contentDescription = "Avatar", tint = Color.White, modifier = Modifier.size(44.dp))
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(student?.name ?: "Student", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                            if (!student?.email.isNullOrBlank()) {
                                Text(student?.email.orEmpty(), style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                            }
                            Spacer(Modifier.height(8.dp))
                            StatusBadge(text = "Goal: ${student?.learningGoals.orEmpty()}", color = ext.cyan)
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProfileStatBox("Total XP", "${student?.xpPoints ?: 0}", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                        ProfileStatBox("Streak", "${student?.currentStreak ?: 0}d", ext.warning, Modifier.weight(1f))
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProfileStatBox("Lessons", "${state.completedLessons}", ext.success, Modifier.weight(1f))
                        ProfileStatBox("Study Time", DateTimeUtils.formatMinutesAsHours(state.totalStudyMinutes), ext.cyan, Modifier.weight(1f))
                    }
                }

                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onOpenAchievements
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = ext.warning)
                                Spacer(Modifier.width(10.dp))
                                Text("Achievement Badges Unlocked", style = MaterialTheme.typography.titleSmall)
                            }
                            StatusBadge(text = "${state.unlockedBadgesCount}/10", color = ext.success)
                        }
                    }
                }

                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Subject Statistics", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        state.subjectStats.forEach { stat ->
                            val c = parseSubjectColor(stat.colorHex)
                            val prog = if (stat.total == 0) 0f else stat.completed.toFloat() / stat.total
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(stat.name, style = MaterialTheme.typography.bodyMedium)
                                    Text("${stat.completed}/${stat.total}", style = MaterialTheme.typography.labelMedium, color = c)
                                }
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { prog },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                    color = c
                                )
                            }
                        }
                    }
                }

                item {
                    OutlinedButton(
                        onClick = { viewModel.logout(onLoggedOut) },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("profile_logout_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.signOut, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    if (showEditDialog && state.student != null) {
        val current = state.student!!
        var name by remember { mutableStateOf(current.name) }
        var email by remember { mutableStateOf(current.email) }
        var goals by remember { mutableStateOf(current.learningGoals) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Student Name") }, singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email (Optional)") }, singleLine = true)
                    OutlinedTextField(value = goals, onValueChange = { goals = it }, label = { Text("Learning Goals") }, maxLines = 3)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.updateProfile(name, email, goals, current.avatarUri)
                        showEditDialog = false
                    },
                    enabled = name.trim().length >= 2
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ProfileStatBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = StudySphereTheme.extended.mutedText)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = accent)
    }
}
