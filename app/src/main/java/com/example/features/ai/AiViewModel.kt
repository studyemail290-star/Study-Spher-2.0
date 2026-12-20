package com.example.features.ai

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.datastore.AppLanguage
import com.example.core.datastore.PreferencesManager
import com.example.core.security.SecureKeyVault
import com.example.core.utils.NetworkUtils
import com.example.data.local.entity.NoteEntity
import com.example.data.local.entity.QuestionEntity
import com.example.data.local.entity.QuizEntity
import com.example.data.local.entity.SubjectEntity
import com.example.data.remote.GeminiApiService
import com.example.data.remote.GeminiResult
import com.example.data.repository.NotesTasksCalendarRepository
import com.example.data.repository.QuizRepository
import com.example.data.repository.SubjectRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AiChatMessage(
    val id: Long = System.nanoTime(),
    val isUser: Boolean,
    val text: String,
    val isError: Boolean = false,
    val canRetry: Boolean = false,
    val originalPrompt: String = "",
    val generatedQuizId: Long? = null
)

enum class AiTaskMode(val label: String, val systemHint: String) {
    TUTOR("Ask / Explain", "Explain topics clearly with examples and intuition."),
    MATH_STEPS("Math Step-by-Step", "Solve mathematics problems step by step, showing each algebraic transformation clearly."),
    SUMMARIZE("Summarize Lesson", "Produce a concise, structured summary with key takeaways and definitions."),
    STUDY_NOTES("Generate Notes", "Create well-organized revision study notes with headings and bullet points."),
    PRACTICE_QA("Practice Questions", "Create 5 practice questions with hidden answers/explanations at the bottom."),
    QUIZ_GEN("Generate Quiz", "Generate an interactive quiz."),
    STUDY_PLAN("Study Plan", "Create a realistic daily/weekly personalized study schedule."),
    HOMEWORK("Homework Help", "Guide the student to understand their homework concept step by step rather than just giving bare answers."),
    REVISION("Revision Sheet", "Produce a high-yield exam revision cheat sheet.")
}

data class AiUiState(
    val hasApiKey: Boolean = false,
    val maskedApiKey: String? = null,
    val model: String = "gemini-2.5-flash",
    val responseLanguage: AppLanguage = AppLanguage.ENGLISH,
    val selectedMode: AiTaskMode = AiTaskMode.TUTOR,
    val messages: List<AiChatMessage> = emptyList(),
    val isLoading: Boolean = false,
    val connectionStatus: String = "Not tested",
    val isTestingConnection: Boolean = false,
    val subjects: List<SubjectEntity> = emptyList(),
    val statusBanner: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class AiViewModel(
    private val appContext: Context,
    private val preferencesManager: PreferencesManager,
    private val keyVault: SecureKeyVault,
    private val geminiApiService: GeminiApiService,
    private val subjectRepository: SubjectRepository,
    private val quizRepository: QuizRepository,
    private val notesRepo: NotesTasksCalendarRepository
) : ViewModel() {

    private val messages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    private val selectedMode = MutableStateFlow(AiTaskMode.TUTOR)
    private val isLoading = MutableStateFlow(false)
    private val isTesting = MutableStateFlow(false)
    private val connectionStatus = MutableStateFlow("Ready to test")
    private val statusBanner = MutableStateFlow<String?>(null)

    private val subjectsFlow = preferencesManager.preferencesFlow
        .flatMapLatest { prefs ->
            if (prefs.loggedInStudentId > 0L) {
                keyVault.bindStudent(prefs.loggedInStudentId)
                subjectRepository.observeSubjects(prefs.loggedInStudentId)
            } else {
                flowOf(emptyList())
            }
        }

    val uiState: StateFlow<AiUiState> = combine(
        preferencesManager.preferencesFlow,
        keyVault.hasKeyFlow,
        keyVault.maskedKeyFlow,
        selectedMode,
        messages,
        isLoading,
        isTesting,
        connectionStatus,
        subjectsFlow,
        statusBanner
    ) { values ->
        val prefs = values[0] as com.example.core.datastore.UserPreferences
        val hasKey = values[1] as Boolean
        val masked = values[2] as String?
        val mode = values[3] as AiTaskMode
        @Suppress("UNCHECKED_CAST")
        val msgs = values[4] as List<AiChatMessage>
        val loading = values[5] as Boolean
        val testing = values[6] as Boolean
        val conn = values[7] as String
        @Suppress("UNCHECKED_CAST")
        val subs = values[8] as List<SubjectEntity>
        val banner = values[9] as String?

        AiUiState(
            hasApiKey = hasKey,
            maskedApiKey = masked,
            model = prefs.geminiModel,
            responseLanguage = prefs.aiResponseLanguage,
            selectedMode = mode,
            messages = msgs,
            isLoading = loading,
            connectionStatus = conn,
            isTestingConnection = testing,
            subjects = subs,
            statusBanner = banner
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AiUiState())

    fun selectMode(mode: AiTaskMode) { selectedMode.value = mode }
    fun clearBanner() { statusBanner.value = null }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch { preferencesManager.setAiResponseLanguage(lang) }
    }

    fun setModel(model: String) {
        viewModelScope.launch { preferencesManager.setGeminiModel(model) }
    }

    fun saveApiKey(rawKey: String) {
        val clean = rawKey.trim()
        if (clean.length < 10) {
            connectionStatus.value = "Invalid key format (too short)."
            return
        }
        viewModelScope.launch {
            val sid = preferencesManager.preferencesFlow.first().loggedInStudentId
            if (sid <= 0L) return@launch
            keyVault.saveApiKey(sid, clean)
            connectionStatus.value = "Saved securely on device"
            statusBanner.value = "Gemini API key saved."
        }
    }

    fun removeApiKey() {
        viewModelScope.launch {
            val sid = preferencesManager.preferencesFlow.first().loggedInStudentId
            if (sid > 0L) {
                keyVault.removeApiKey(sid)
                connectionStatus.value = "Key removed"
                statusBanner.value = "Gemini API key removed."
            }
        }
    }

    fun testConnection(candidateKey: String? = null) {
        viewModelScope.launch {
            val prefs = preferencesManager.preferencesFlow.first()
            val keyToUse = candidateKey?.trim()?.takeIf { it.isNotBlank() }
                ?: keyVault.getApiKey(prefs.loggedInStudentId)

            if (keyToUse.isNullOrBlank()) {
                connectionStatus.value = "No API key provided."
                return@launch
            }
            if (!NetworkUtils.isOnline(appContext)) {
                connectionStatus.value = "Device is offline. Connect to internet to test."
                return@launch
            }
            isTesting.value = true
            connectionStatus.value = "Testing Gemini API..."
            when (val res = geminiApiService.testConnection(keyToUse, prefs.geminiModel)) {
                is GeminiResult.Success -> connectionStatus.value = "Connected (${prefs.geminiModel})"
                is GeminiResult.Error -> connectionStatus.value = "Failed: ${res.message}"
            }
            isTesting.value = false
        }
    }

    fun sendPrompt(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isBlank() || isLoading.value) return

        val mode = selectedMode.value
        val userMsg = AiChatMessage(isUser = true, text = prompt)
        messages.value = messages.value + userMsg

        viewModelScope.launch {
            val prefs = preferencesManager.preferencesFlow.first()
            val sid = prefs.loggedInStudentId
            val apiKey = keyVault.getApiKey(sid)

            if (apiKey.isNullOrBlank()) {
                messages.value = messages.value + AiChatMessage(
                    isUser = false,
                    text = "No Gemini API key is configured for your account. Open Gemini API Settings to add your own key.",
                    isError = true
                )
                return@launch
            }

            if (!NetworkUtils.isOnline(appContext)) {
                messages.value = messages.value + AiChatMessage(
                    isUser = false,
                    text = "You are offline. StudySphere works offline for lessons, quizzes, notes, and timer; internet access is required for Gemini AI requests.",
                    isError = true,
                    canRetry = true,
                    originalPrompt = prompt
                )
                return@launch
            }

            isLoading.value = true
            if (mode == AiTaskMode.QUIZ_GEN) {
                when (val quizRes = geminiApiService.generateStructuredQuiz(
                    apiKey = apiKey,
                    model = prefs.geminiModel,
                    topic = prompt,
                    questionCount = 5,
                    language = prefs.aiResponseLanguage
                )) {
                    is GeminiResult.Success -> {
                        val dto = quizRes.data
                        val subjectId = subjectRepository.observeSubjects(sid).first().firstOrNull()?.id
                        if (subjectId != null) {
                            val quizId = quizRepository.createQuiz(
                                QuizEntity(
                                    subjectId = subjectId,
                                    title = dto.title,
                                    description = dto.description.ifBlank { "AI Generated Quiz" },
                                    durationMinutes = 5,
                                    difficulty = "AI Custom"
                                ),
                                dto.questions.map { q ->
                                    QuestionEntity(
                                        quizId = 0,
                                        prompt = q.prompt,
                                        optionA = q.optionA,
                                        optionB = q.optionB,
                                        optionC = q.optionC,
                                        optionD = q.optionD,
                                        correctOptionIndex = q.correctOptionIndex.coerceIn(0, 3),
                                        explanation = q.explanation
                                    )
                                }
                            )
                            messages.value = messages.value + AiChatMessage(
                                isUser = false,
                                text = "Created interactive quiz \"${dto.title}\" with ${dto.questions.size} questions! Tap below to launch it.",
                                generatedQuizId = quizId
                            )
                        } else {
                            messages.value = messages.value + AiChatMessage(
                                isUser = false,
                                text = "Generated quiz \"${dto.title}\", please create at least one Subject first to save it."
                            )
                        }
                    }
                    is GeminiResult.Error -> {
                        messages.value = messages.value + AiChatMessage(
                            isUser = false,
                            text = "Gemini error: ${quizRes.message}",
                            isError = true,
                            canRetry = true,
                            originalPrompt = prompt
                        )
                    }
                }
            } else {
                val history = messages.value
                    .dropLast(1)
                    .filter { !it.isError }
                    .map { (if (it.isUser) "user" else "model") to it.text }

                val systemPrompt = "You are StudySphere AI, a helpful academic tutor. Task mode: ${mode.label}. ${mode.systemHint}"
                when (val res = geminiApiService.generateText(
                    apiKey = apiKey,
                    model = prefs.geminiModel,
                    systemPrompt = systemPrompt,
                    history = history,
                    userPrompt = prompt,
                    language = prefs.aiResponseLanguage
                )) {
                    is GeminiResult.Success -> {
                        messages.value = messages.value + AiChatMessage(
                            isUser = false,
                            text = res.data
                        )
                    }
                    is GeminiResult.Error -> {
                        messages.value = messages.value + AiChatMessage(
                            isUser = false,
                            text = "Request failed: ${res.message}",
                            isError = true,
                            canRetry = true,
                            originalPrompt = prompt
                        )
                    }
                }
            }
            isLoading.value = false
        }
    }

    fun retryMessage(msg: AiChatMessage) {
        if (msg.originalPrompt.isBlank()) return
        messages.value = messages.value.filterNot { it.id == msg.id }
        sendPrompt(msg.originalPrompt)
    }

    fun saveAiResponseAsNote(text: String) {
        viewModelScope.launch {
            val sid = preferencesManager.preferencesFlow.first().loggedInStudentId
            if (sid <= 0L) return@launch
            val title = text.lineSequence().firstOrNull { it.isNotBlank() }?.take(42) ?: "AI Study Note"
            notesRepo.saveNote(
                NoteEntity(
                    studentId = sid,
                    title = title,
                    content = text,
                    category = "AI Notes"
                )
            )
            statusBanner.value = "Saved response to Smart Notes!"
        }
    }

    fun clearConversation() {
        messages.value = emptyList()
    }

    class Factory(
        private val appContext: Context,
        private val preferencesManager: PreferencesManager,
        private val keyVault: SecureKeyVault,
        private val geminiApiService: GeminiApiService,
        private val subjectRepository: SubjectRepository,
        private val quizRepository: QuizRepository,
        private val notesRepo: NotesTasksCalendarRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AiViewModel(
                appContext,
                preferencesManager,
                keyVault,
                geminiApiService,
                subjectRepository,
                quizRepository,
                notesRepo
            ) as T
        }
    }
}
