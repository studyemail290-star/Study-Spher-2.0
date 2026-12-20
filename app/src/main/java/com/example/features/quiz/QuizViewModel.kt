package com.example.features.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.datastore.PreferencesManager
import com.example.data.local.entity.QuestionEntity
import com.example.data.local.entity.QuizEntity
import com.example.data.local.entity.QuizResultEntity
import com.example.data.local.entity.SubjectEntity
import com.example.data.repository.QuizRepository
import com.example.data.repository.SubjectRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class QuizCenterUiState(
    val quizzes: List<QuizEntity> = emptyList(),
    val subjectsById: Map<Long, SubjectEntity> = emptyMap(),
    val results: List<QuizResultEntity> = emptyList(),
    val averageScore: Int = 0,
    val bestScore: Int = 0
)

data class ActiveQuizState(
    val quiz: QuizEntity? = null,
    val questions: List<QuestionEntity> = emptyList(),
    val currentIndex: Int = 0,
    val selectedAnswers: Map<Long, Int> = emptyMap(),
    val remainingSeconds: Int = 0,
    val totalDurationSeconds: Int = 0,
    val isSubmitting: Boolean = false
)

data class QuizResultDetailState(
    val result: QuizResultEntity? = null,
    val questions: List<QuestionEntity> = emptyList(),
    val selectedAnswers: Map<Long, Int> = emptyMap()
)

@OptIn(ExperimentalCoroutinesApi::class)
class QuizViewModel(
    private val preferencesManager: PreferencesManager,
    private val quizRepository: QuizRepository,
    private val subjectRepository: SubjectRepository
) : ViewModel() {

    val centerState: StateFlow<QuizCenterUiState> = preferencesManager.preferencesFlow
        .flatMapLatest { prefs ->
            val sid = prefs.loggedInStudentId
            if (sid <= 0L) {
                flowOf(QuizCenterUiState())
            } else {
                combine(
                    quizRepository.observeQuizzes(sid),
                    subjectRepository.observeSubjects(sid),
                    quizRepository.observeResults(sid)
                ) { quizzes, subjects, results ->
                    val avg = if (results.isEmpty()) 0 else results.map { it.score }.average().toInt()
                    val best = results.maxOfOrNull { it.score } ?: 0
                    QuizCenterUiState(
                        quizzes = quizzes,
                        subjectsById = subjects.associateBy { it.id },
                        results = results,
                        averageScore = avg,
                        bestScore = best
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), QuizCenterUiState())

    private val _activeQuiz = MutableStateFlow(ActiveQuizState())
    val activeQuiz: StateFlow<ActiveQuizState> = _activeQuiz.asStateFlow()

    private val _resultDetail = MutableStateFlow(QuizResultDetailState())
    val resultDetail: StateFlow<QuizResultDetailState> = _resultDetail.asStateFlow()

    private var timerJob: Job? = null

    fun startQuiz(quizId: Long, onSubmittedAuto: (Long) -> Unit) {
        timerJob?.cancel()
        viewModelScope.launch {
            val pair = quizRepository.getQuizWithQuestions(quizId) ?: return@launch
            val (quiz, questions) = pair
            val totalSec = (quiz.durationMinutes * 60).coerceAtLeast(60)
            _activeQuiz.value = ActiveQuizState(
                quiz = quiz,
                questions = questions,
                currentIndex = 0,
                selectedAnswers = emptyMap(),
                remainingSeconds = totalSec,
                totalDurationSeconds = totalSec,
                isSubmitting = false
            )
            timerJob = viewModelScope.launch {
                while (_activeQuiz.value.remainingSeconds > 0 && !_activeQuiz.value.isSubmitting) {
                    delay(1000L)
                    val cur = _activeQuiz.value
                    if (cur.remainingSeconds > 1) {
                        _activeQuiz.value = cur.copy(remainingSeconds = cur.remainingSeconds - 1)
                    } else {
                        _activeQuiz.value = cur.copy(remainingSeconds = 0)
                        submitActiveQuiz(onSubmittedAuto)
                        break
                    }
                }
            }
        }
    }

    fun selectAnswer(questionId: Long, optionIndex: Int) {
        val cur = _activeQuiz.value
        _activeQuiz.value = cur.copy(
            selectedAnswers = cur.selectedAnswers + (questionId to optionIndex)
        )
    }

    fun goToQuestion(index: Int) {
        val cur = _activeQuiz.value
        if (index in cur.questions.indices) {
            _activeQuiz.value = cur.copy(currentIndex = index)
        }
    }

    fun submitActiveQuiz(onResultSaved: (Long) -> Unit) {
        val cur = _activeQuiz.value
        val quiz = cur.quiz ?: return
        if (cur.isSubmitting) return
        timerJob?.cancel()
        _activeQuiz.value = cur.copy(isSubmitting = true)

        viewModelScope.launch {
            val sid = preferencesManager.preferencesFlow.first().loggedInStudentId
            val elapsed = (cur.totalDurationSeconds - cur.remainingSeconds).coerceAtLeast(1)
            val saved = quizRepository.submitQuizResult(
                studentId = sid,
                quiz = quiz,
                questions = cur.questions,
                selectedAnswers = cur.selectedAnswers,
                timeTakenSeconds = elapsed
            )
            _activeQuiz.value = cur.copy(isSubmitting = false)
            onResultSaved(saved.id)
        }
    }

    fun loadResultDetail(resultId: Long) {
        viewModelScope.launch {
            val result = quizRepository.getQuizResult(resultId) ?: return@launch
            val pair = quizRepository.getQuizWithQuestions(result.quizId)
            val questions = pair?.second.orEmpty()
            val decodedAnswers = result.answersJson
                .split(",")
                .mapNotNull { part ->
                    val kv = part.split(":")
                    if (kv.size == 2) {
                        val qid = kv[0].toLongOrNull()
                        val ans = kv[1].toIntOrNull()
                        if (qid != null && ans != null) qid to ans else null
                    } else null
                }
                .toMap()
            _resultDetail.value = QuizResultDetailState(
                result = result,
                questions = questions,
                selectedAnswers = decodedAnswers
            )
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }

    class Factory(
        private val preferencesManager: PreferencesManager,
        private val quizRepository: QuizRepository,
        private val subjectRepository: SubjectRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return QuizViewModel(preferencesManager, quizRepository, subjectRepository) as T
        }
    }
}
