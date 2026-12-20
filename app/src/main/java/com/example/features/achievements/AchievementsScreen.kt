package com.example.features.achievements

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.core.datastore.AppLanguage
import com.example.core.datastore.PreferencesManager
import com.example.core.theme.CosmicBackdrop
import com.example.core.theme.GlassCard
import com.example.core.theme.StatusBadge
import com.example.core.theme.StudySphereTheme
import com.example.core.theme.StudySphereTopBar
import com.example.core.utils.DateTimeUtils
import com.example.core.utils.LocalAppStrings
import com.example.data.local.entity.AchievementEntity
import com.example.data.local.entity.StudentEntity
import com.example.data.local.entity.StudySessionEntity
import com.example.data.local.entity.UserAchievementEntity
import com.example.data.repository.AuthRepository
import com.example.data.repository.GamificationRepository
import com.example.data.repository.TimerRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

data class AchievementItemState(
    val achievement: AchievementEntity,
    val unlocked: Boolean,
    val unlockedAt: Long?
)

data class AchievementsUiState(
    val student: StudentEntity? = null,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val weeklySessionsCount: Int = 0,
    val weeklyGoalSessions: Int = 14,
    val items: List<AchievementItemState> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class AchievementsViewModel(
    preferencesManager: PreferencesManager,
    authRepository: AuthRepository,
    gamificationRepository: GamificationRepository,
    timerRepository: TimerRepository
) : ViewModel() {

    val uiState: StateFlow<AchievementsUiState> = preferencesManager.preferencesFlow
        .flatMapLatest { prefs ->
            val sid = prefs.loggedInStudentId
            if (sid <= 0L) flowOf(AchievementsUiState())
            else combine(
                authRepository.observeStudent(sid),
                gamificationRepository.observeAllAchievements(),
                gamificationRepository.observeUserAchievements(sid),
                timerRepository.observeSessions(sid)
            ) { student: StudentEntity?,
                all: List<AchievementEntity>,
                userUnlocked: List<UserAchievementEntity>,
                sessions: List<StudySessionEntity> ->

                val unlockedMap = userUnlocked.associateBy { it.achievementId }
                val today = DateTimeUtils.todayEpochDay()
                val weekSessions = sessions.count { it.mode == "FOCUS" && it.dayEpoch >= today - 6 }
                AchievementsUiState(
                    student = student,
                    language = prefs.appLanguage,
                    weeklySessionsCount = weekSessions,
                    weeklyGoalSessions = prefs.weeklyGoalSessions,
                    items = all.map { ach ->
                        val ua = unlockedMap[ach.id]
                        AchievementItemState(ach, ua != null, ua?.unlockedAt)
                    }
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AchievementsUiState())

    class Factory(
        private val preferencesManager: PreferencesManager,
        private val authRepository: AuthRepository,
        private val gamificationRepository: GamificationRepository,
        private val timerRepository: TimerRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AchievementsViewModel(
                preferencesManager,
                authRepository,
                gamificationRepository,
                timerRepository
            ) as T
        }
    }
}

@Composable
fun AchievementsScreen(
    viewModel: AchievementsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val ext = StudySphereTheme.extended
    val xp = state.student?.xpPoints ?: 0
    val level = (xp / 250) + 1

    CosmicBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                StudySphereTopBar(title = strings.achievementsTitle, onBack = onBack)
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = ext.cardBorder) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                StatusBadge(text = "Level $level Scholar", color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(8.dp))
                                Text("$xp XP", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "${250 - (xp % 250)} XP to Level ${level + 1}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.mutedText
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = ext.warning, modifier = Modifier.size(34.dp))
                                Text("${state.student?.currentStreak ?: 0}d Streak", style = MaterialTheme.typography.titleSmall, color = ext.warning)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        val weekProg = (state.weeklySessionsCount.toFloat() / state.weeklyGoalSessions.coerceAtLeast(1)).coerceIn(0f, 1f)
                        Text(
                            "Weekly Focus Challenge: ${state.weeklySessionsCount}/${state.weeklyGoalSessions} sessions",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { weekProg },
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                            color = ext.cyan
                        )
                    }
                }

                item {
                    val unlockedCount = state.items.count { it.unlocked }
                    Text(
                        "Badges ($unlockedCount/${state.items.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                items(state.items, key = { it.achievement.id }) { item ->
                    val isOm = state.language == AppLanguage.AFAAN_OROMOO
                    val title = if (isOm) item.achievement.titleOm else item.achievement.title
                    val desc = if (isOm) item.achievement.descriptionOm else item.achievement.description
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = if (item.unlocked) ext.success.copy(alpha = 0.45f) else ext.subtleBorder
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (item.unlocked) ext.success.copy(alpha = 0.2f)
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (item.unlocked) Icons.Filled.EmojiEvents else Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = if (item.unlocked) ext.success else ext.mutedText
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(desc, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                            }
                            StatusBadge(
                                text = "+${item.achievement.xpReward} XP",
                                color = if (item.unlocked) ext.success else ext.mutedText
                            )
                        }
                    }
                }
            }
        }
    }
}
