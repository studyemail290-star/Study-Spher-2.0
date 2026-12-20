package com.example.app.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.core.theme.CosmicBackdrop
import com.example.core.theme.GlassCard
import com.example.core.theme.StudySphereTheme
import com.example.core.utils.AppContainer
import com.example.core.utils.LocalAppStrings
import com.example.features.achievements.AchievementsScreen
import com.example.features.achievements.AchievementsViewModel
import com.example.features.ai.AiAssistantScreen
import com.example.features.ai.AiViewModel
import com.example.features.ai.GeminiConfigScreen
import com.example.features.analytics.AnalyticsScreen
import com.example.features.analytics.AnalyticsViewModel
import com.example.features.auth.AuthViewModel
import com.example.features.auth.LocalLoginScreen
import com.example.features.auth.LocalRegisterScreen
import com.example.features.calendar.CalendarScreen
import com.example.features.calendar.CalendarViewModel
import com.example.features.dashboard.DashboardScreen
import com.example.features.dashboard.DashboardViewModel
import com.example.features.lessons.LessonDetailScreen
import com.example.features.notes.NoteEditorScreen
import com.example.features.notes.NotesScreen
import com.example.features.notes.NotesViewModel
import com.example.features.onboarding.OnboardingScreen
import com.example.features.onboarding.SplashScreen
import com.example.features.profile.ProfileScreen
import com.example.features.profile.ProfileViewModel
import com.example.features.quiz.QuizCenterScreen
import com.example.features.quiz.QuizPlayScreen
import com.example.features.quiz.QuizResultsScreen
import com.example.features.quiz.QuizViewModel
import com.example.features.settings.BackupRestoreScreen
import com.example.features.settings.BackupRestoreViewModel
import com.example.features.settings.SettingsScreen
import com.example.features.settings.SettingsViewModel
import com.example.features.subjects.SubjectDetailScreen
import com.example.features.subjects.SubjectsScreen
import com.example.features.subjects.SubjectsViewModel
import com.example.features.tasks.TasksScreen
import com.example.features.tasks.TasksViewModel
import com.example.features.timer.TimerScreen
import com.example.features.timer.TimerViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun StudySphereNavHost(container: AppContainer) {
    val navController = rememberNavController()
    val prefs by container.preferencesManager.preferencesFlow.collectAsStateWithLifecycle(
        initialValue = com.example.core.datastore.UserPreferences()
    )
    val strings = LocalAppStrings.current
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = navBackStackEntry?.destination

    val authVm: AuthViewModel = viewModel(factory = AuthViewModel.Factory(container.authRepository))
    val dashboardVm: DashboardViewModel = viewModel(
        factory = DashboardViewModel.Factory(
            container.preferencesManager,
            container.authRepository,
            container.subjectRepository,
            container.notesTasksCalendarRepository,
            container.timerRepository,
            container.gamificationRepository
        )
    )
    val subjectsVm: SubjectsViewModel = viewModel(
        factory = SubjectsViewModel.Factory(container.preferencesManager, container.subjectRepository)
    )
    val quizVm: QuizViewModel = viewModel(
        factory = QuizViewModel.Factory(
            container.preferencesManager,
            container.quizRepository,
            container.subjectRepository
        )
    )
    val timerVm: TimerViewModel = viewModel(
        factory = TimerViewModel.Factory(
            container.appContext,
            container.preferencesManager,
            container.timerRepository,
            container.subjectRepository
        )
    )
    val notesVm: NotesViewModel = viewModel(
        factory = NotesViewModel.Factory(
            container.preferencesManager,
            container.notesTasksCalendarRepository,
            container.subjectRepository
        )
    )
    val tasksVm: TasksViewModel = viewModel(
        factory = TasksViewModel.Factory(
            container.appContext,
            container.preferencesManager,
            container.notesTasksCalendarRepository,
            container.subjectRepository
        )
    )
    val calendarVm: CalendarViewModel = viewModel(
        factory = CalendarViewModel.Factory(
            container.appContext,
            container.preferencesManager,
            container.notesTasksCalendarRepository
        )
    )
    val aiVm: AiViewModel = viewModel(
        factory = AiViewModel.Factory(
            container.appContext,
            container.preferencesManager,
            container.secureKeyVault,
            container.geminiApiService,
            container.subjectRepository,
            container.quizRepository,
            container.notesTasksCalendarRepository
        )
    )
    val analyticsVm: AnalyticsViewModel = viewModel(
        factory = AnalyticsViewModel.Factory(
            container.preferencesManager,
            container.subjectRepository,
            container.quizRepository,
            container.timerRepository,
            container.notesTasksCalendarRepository
        )
    )
    val achievementsVm: AchievementsViewModel = viewModel(
        factory = AchievementsViewModel.Factory(
            container.preferencesManager,
            container.authRepository,
            container.gamificationRepository,
            container.timerRepository
        )
    )
    val profileVm: ProfileViewModel = viewModel(
        factory = ProfileViewModel.Factory(
            container.preferencesManager,
            container.authRepository,
            container.subjectRepository,
            container.timerRepository,
            container.gamificationRepository
        )
    )
    val settingsVm: SettingsViewModel = viewModel(
        factory = SettingsViewModel.Factory(
            container.preferencesManager,
            container.database,
            container.secureKeyVault
        )
    )
    val backupVm: BackupRestoreViewModel = viewModel(
        factory = BackupRestoreViewModel.Factory(
            container.appContext,
            container.preferencesManager,
            container.backupManager
        )
    )

    val topLevelTabs = listOf(
        TopTab(AppRoute.Dashboard, strings.navHome, Icons.Filled.Home, "tab_home"),
        TopTab(AppRoute.Subjects, strings.navSubjects, Icons.Filled.MenuBook, "tab_subjects"),
        TopTab(AppRoute.Timer, strings.navTimer, Icons.Filled.Timer, "tab_timer"),
        TopTab(AppRoute.AiAssistant, strings.navAi, Icons.Filled.AutoAwesome, "tab_ai"),
        TopTab(AppRoute.StudyHub, strings.navMore, Icons.Filled.Apps, "tab_hub")
    )

    val showChrome = currentDest?.let { dest ->
        topLevelTabs.any { dest.hasRoute(it.route::class) }
    } ?: false

    fun navigateTab(route: AppRoute) {
        navController.navigate(route) {
            popUpTo(AppRoute.Dashboard) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    CosmicBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = showChrome && maxWidth >= 700.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                    ) {
                        Spacer(Modifier.height(16.dp))
                        topLevelTabs.forEach { tab ->
                            val selected = currentDest?.hasRoute(tab.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTab(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        if (showChrome && !useRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                            ) {
                                topLevelTabs.forEach { tab ->
                                    val selected = currentDest?.hasRoute(tab.route::class) == true
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTab(tab.route) },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = { Text(tab.label, maxLines = 1) },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = AppRoute.Splash
                        ) {
                            composable<AppRoute.Splash> {
                                SplashScreen(
                                    onFinished = {
                                        val nextRoute = when {
                                            !prefs.onboardingCompleted -> AppRoute.Onboarding
                                            prefs.loggedInStudentId > 0L -> AppRoute.Dashboard
                                            else -> AppRoute.Login
                                        }
                                        navController.navigate(nextRoute) {
                                            popUpTo(AppRoute.Splash) { inclusive = true }
                                        }
                                    }
                                )
                            }

                            composable<AppRoute.Onboarding> {
                                OnboardingScreen(
                                    onComplete = {
                                        CoroutineScope(Dispatchers.IO).launch {
                                            container.preferencesManager.setOnboardingCompleted(true)
                                        }
                                        val dest = if (prefs.loggedInStudentId > 0L) AppRoute.Dashboard else AppRoute.Register
                                        navController.navigate(dest) {
                                            popUpTo(AppRoute.Onboarding) { inclusive = true }
                                        }
                                    }
                                )
                            }

                            composable<AppRoute.Login> {
                                LocalLoginScreen(
                                    viewModel = authVm,
                                    onLoginSuccess = {
                                        navController.navigate(AppRoute.Dashboard) {
                                            popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                                        }
                                    },
                                    onNavigateToRegister = {
                                        navController.navigate(AppRoute.Register)
                                    }
                                )
                            }

                            composable<AppRoute.Register> {
                                LocalRegisterScreen(
                                    viewModel = authVm,
                                    onRegisterSuccess = {
                                        navController.navigate(AppRoute.Dashboard) {
                                            popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                                        }
                                    },
                                    onNavigateToLogin = {
                                        navController.navigate(AppRoute.Login) {
                                            launchSingleTop = true
                                        }
                                    }
                                )
                            }

                            composable<AppRoute.Dashboard> {
                                DashboardScreen(
                                    viewModel = dashboardVm,
                                    onOpenSubjects = { navigateTab(AppRoute.Subjects) },
                                    onOpenQuizCenter = { navController.navigate(AppRoute.QuizCenter) },
                                    onOpenTimer = { navigateTab(AppRoute.Timer) },
                                    onOpenNewNote = { navController.navigate(AppRoute.NoteEditor(0L)) },
                                    onOpenTasks = { navController.navigate(AppRoute.Tasks) },
                                    onOpenAi = { navigateTab(AppRoute.AiAssistant) },
                                    onOpenCalendar = { navController.navigate(AppRoute.Calendar) },
                                    onOpenAnalytics = { navController.navigate(AppRoute.Analytics) },
                                    onOpenAchievements = { navController.navigate(AppRoute.Achievements) },
                                    onOpenProfile = { navController.navigate(AppRoute.Profile) },
                                    onOpenSettings = { navController.navigate(AppRoute.Settings) }
                                )
                            }

                            composable<AppRoute.Subjects> {
                                SubjectsScreen(
                                    viewModel = subjectsVm,
                                    onSubjectClick = { subjectId ->
                                        navController.navigate(AppRoute.SubjectDetail(subjectId))
                                    }
                                )
                            }

                            composable<AppRoute.SubjectDetail> { entry ->
                                val route = entry.toRoute<AppRoute.SubjectDetail>()
                                SubjectDetailScreen(
                                    subjectId = route.subjectId,
                                    viewModel = subjectsVm,
                                    onBack = { navController.popBackStack() },
                                    onLessonClick = { lessonId ->
                                        navController.navigate(AppRoute.LessonDetail(lessonId))
                                    },
                                    onStartQuizCenter = { navController.navigate(AppRoute.QuizCenter) }
                                )
                            }

                            composable<AppRoute.LessonDetail> { entry ->
                                val route = entry.toRoute<AppRoute.LessonDetail>()
                                LessonDetailScreen(
                                    lessonId = route.lessonId,
                                    viewModel = subjectsVm,
                                    onBack = { navController.popBackStack() },
                                    onOpenAiAssistant = { navigateTab(AppRoute.AiAssistant) },
                                    onCreateNote = { navController.navigate(AppRoute.NoteEditor(0L)) }
                                )
                            }

                            composable<AppRoute.QuizCenter> {
                                QuizCenterScreen(
                                    viewModel = quizVm,
                                    onBack = { navController.popBackStack() },
                                    onStartQuiz = { quizId -> navController.navigate(AppRoute.QuizPlay(quizId)) },
                                    onOpenResult = { resultId -> navController.navigate(AppRoute.QuizResult(resultId)) }
                                )
                            }

                            composable<AppRoute.QuizPlay> { entry ->
                                val route = entry.toRoute<AppRoute.QuizPlay>()
                                QuizPlayScreen(
                                    quizId = route.quizId,
                                    viewModel = quizVm,
                                    onBack = { navController.popBackStack() },
                                    onQuizCompleted = { resultId ->
                                        navController.navigate(AppRoute.QuizResult(resultId)) {
                                            popUpTo(AppRoute.QuizPlay(route.quizId)) { inclusive = true }
                                        }
                                    }
                                )
                            }

                            composable<AppRoute.QuizResult> { entry ->
                                val route = entry.toRoute<AppRoute.QuizResult>()
                                QuizResultsScreen(
                                    resultId = route.resultId,
                                    viewModel = quizVm,
                                    onBackToCenter = { navController.popBackStack() },
                                    onRestartQuiz = { quizId ->
                                        navController.navigate(AppRoute.QuizPlay(quizId)) {
                                            popUpTo(AppRoute.QuizResult(route.resultId)) { inclusive = true }
                                        }
                                    }
                                )
                            }

                            composable<AppRoute.Timer> {
                                TimerScreen(viewModel = timerVm)
                            }

                            composable<AppRoute.Notes> {
                                NotesScreen(
                                    viewModel = notesVm,
                                    onBack = { navController.popBackStack() },
                                    onOpenNoteEditor = { noteId -> navController.navigate(AppRoute.NoteEditor(noteId)) }
                                )
                            }

                            composable<AppRoute.NoteEditor> { entry ->
                                val route = entry.toRoute<AppRoute.NoteEditor>()
                                NoteEditorScreen(
                                    noteId = route.noteId,
                                    viewModel = notesVm,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable<AppRoute.Tasks> {
                                TasksScreen(
                                    viewModel = tasksVm,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable<AppRoute.Calendar> {
                                CalendarScreen(
                                    viewModel = calendarVm,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable<AppRoute.AiAssistant> {
                                AiAssistantScreen(
                                    viewModel = aiVm,
                                    onOpenGeminiConfig = { navController.navigate(AppRoute.GeminiConfig) },
                                    onLaunchGeneratedQuiz = { quizId ->
                                        navController.navigate(AppRoute.QuizPlay(quizId))
                                    }
                                )
                            }

                            composable<AppRoute.GeminiConfig> {
                                GeminiConfigScreen(
                                    viewModel = aiVm,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable<AppRoute.Analytics> {
                                AnalyticsScreen(
                                    viewModel = analyticsVm,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable<AppRoute.Achievements> {
                                AchievementsScreen(
                                    viewModel = achievementsVm,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable<AppRoute.Profile> {
                                ProfileScreen(
                                    viewModel = profileVm,
                                    onBack = { navController.popBackStack() },
                                    onOpenAchievements = { navController.navigate(AppRoute.Achievements) },
                                    onLoggedOut = {
                                        navController.navigate(AppRoute.Login) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                )
                            }

                            composable<AppRoute.Settings> {
                                SettingsScreen(
                                    viewModel = settingsVm,
                                    onBack = { navController.popBackStack() },
                                    onOpenGeminiConfig = { navController.navigate(AppRoute.GeminiConfig) },
                                    onOpenBackupRestore = { navController.navigate(AppRoute.BackupRestore) },
                                    onOpenTimer = { navigateTab(AppRoute.Timer) },
                                    onAppResetComplete = {
                                        navController.navigate(AppRoute.Onboarding) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                )
                            }

                            composable<AppRoute.BackupRestore> {
                                BackupRestoreScreen(
                                    viewModel = backupVm,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable<AppRoute.StudyHub> {
                                StudyHubScreen(
                                    onNavigate = { route -> navController.navigate(route) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class TopTab(
    val route: AppRoute,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

private data class HubTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val route: AppRoute,
    val testTag: String
)

@Composable
private fun StudyHubScreen(
    onNavigate: (AppRoute) -> Unit
) {
    val strings = LocalAppStrings.current
    val ext = StudySphereTheme.extended
    val items = listOf(
        HubTile(strings.quizCenter, "Timed quizzes & review", Icons.Filled.Quiz, ext.success, AppRoute.QuizCenter, "hub_quiz"),
        HubTile(strings.smartNotes, "Auto-saved study notes", Icons.Filled.EditNote, ext.cyan, AppRoute.Notes, "hub_notes"),
        HubTile(strings.taskManager, "Deadlines & priorities", Icons.Filled.TaskAlt, ext.warning, AppRoute.Tasks, "hub_tasks"),
        HubTile(strings.studyCalendar, "Monthly & weekly planner", Icons.Filled.CalendarMonth, ext.electricBlue, AppRoute.Calendar, "hub_calendar"),
        HubTile(strings.analyticsTitle, "Charts & study trends", Icons.Filled.Analytics, MaterialTheme.colorScheme.primary, AppRoute.Analytics, "hub_analytics"),
        HubTile(strings.achievementsTitle, "XP, levels & badges", Icons.Filled.EmojiEvents, ext.warning, AppRoute.Achievements, "hub_achievements"),
        HubTile(strings.profileTitle, "Avatar, goals & logout", Icons.Filled.Person, ext.cyan, AppRoute.Profile, "hub_profile"),
        HubTile(strings.geminiConfig, "Personal API key & model", Icons.Filled.Key, MaterialTheme.colorScheme.primary, AppRoute.GeminiConfig, "hub_gemini_config"),
        HubTile(strings.backupRestoreTitle, "JSON export & restore", Icons.Filled.Backup, ext.success, AppRoute.BackupRestore, "hub_backup"),
        HubTile(strings.settingsTitle, "Theme, language & reset", Icons.Filled.Settings, ext.mutedText, AppRoute.Settings, "hub_settings")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = "Study Hub",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "All StudySphere 2.0 tools in one workspace",
            style = MaterialTheme.typography.bodySmall,
            color = ext.mutedText
        )
        Spacer(Modifier.height(14.dp))
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 156.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items(items, key = { it.title }) { tile ->
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(tile.testTag),
                    onClick = { onNavigate(tile.route) },
                    borderColor = tile.accent.copy(alpha = 0.30f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tile.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(tile.icon, contentDescription = tile.title, tint = tile.accent)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(tile.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(2.dp))
                    Text(tile.subtitle, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                }
            }
        }
    }
}
