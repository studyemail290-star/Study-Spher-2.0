package com.example.features.quiz

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.theme.CircularProgressRing
import com.example.core.theme.CosmicBackdrop
import com.example.core.theme.GlassCard
import com.example.core.theme.GradientPrimaryButton
import com.example.core.theme.StatusBadge
import com.example.core.theme.StudySphereTheme
import com.example.core.theme.StudySphereTopBar
import com.example.core.utils.DateTimeUtils
import com.example.core.utils.LocalAppStrings
import com.example.features.subjects.parseSubjectColor

@Composable
fun QuizCenterScreen(
    viewModel: QuizViewModel,
    onBack: () -> Unit,
    onStartQuiz: (Long) -> Unit,
    onOpenResult: (Long) -> Unit
) {
    val state by viewModel.centerState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val ext = StudySphereTheme.extended

    CosmicBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                StudySphereTopBar(
                    title = strings.quizCenter,
                    onBack = onBack
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = ext.cardBorder
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${state.quizzes.size}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                                Text("Quizzes", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${state.averageScore}%", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = ext.cyan)
                                Text("Avg Score", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${state.bestScore}%", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = ext.success)
                                Text("Best Score", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Available Quizzes",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                items(state.quizzes, key = { it.id }) { quiz ->
                    val subject = state.subjectsById[quiz.subjectId]
                    val accent = parseSubjectColor(subject?.colorHex ?: "#8B5CF6")
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quiz_card_${quiz.id}"),
                        onClick = { onStartQuiz(quiz.id) },
                        borderColor = accent.copy(alpha = 0.35f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatusBadge(text = subject?.name ?: "General", color = accent)
                                    StatusBadge(text = quiz.difficulty, color = ext.cyan)
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = quiz.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${quiz.durationMinutes} min • ${quiz.description}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.mutedText
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = "Start quiz", tint = accent)
                            }
                        }
                    }
                }

                if (state.results.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.History, contentDescription = null, tint = ext.cyan)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Quiz History",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    items(state.results, key = { it.id }) { res ->
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onOpenResult(res.id) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(res.quizTitle, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${res.correctAnswers}/${res.totalQuestions} correct • ${DateTimeUtils.formatDateTime(res.completedAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.mutedText
                                    )
                                }
                                StatusBadge(
                                    text = "${res.score}%",
                                    color = if (res.score >= 70) ext.success else ext.warning
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuizPlayScreen(
    quizId: Long,
    viewModel: QuizViewModel,
    onBack: () -> Unit,
    onQuizCompleted: (Long) -> Unit
) {
    val state by viewModel.activeQuiz.collectAsStateWithLifecycle()
    val ext = StudySphereTheme.extended

    LaunchedEffect(quizId) {
        viewModel.startQuiz(quizId, onQuizCompleted)
    }

    CosmicBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                StudySphereTopBar(
                    title = state.quiz?.title ?: "Quiz",
                    onBack = onBack,
                    actions = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Icon(
                                Icons.Filled.Timer,
                                contentDescription = null,
                                tint = if (state.remainingSeconds < 30) MaterialTheme.colorScheme.error else ext.cyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = DateTimeUtils.formatTimer(state.remainingSeconds),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.remainingSeconds < 30) MaterialTheme.colorScheme.error else ext.cyan
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            val questions = state.questions
            if (questions.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Loading questions...", color = ext.mutedText)
                }
            } else {
                val question = questions[state.currentIndex]
                val selected = state.selectedAnswers[question.id]
                val options = listOf(question.optionA, question.optionB, question.optionC, question.optionD)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Question navigation dots
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        questions.forEachIndexed { idx, q ->
                            val answered = state.selectedAnswers.containsKey(q.id)
                            val active = idx == state.currentIndex
                            Surface(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .clickable { viewModel.goToQuestion(idx) },
                                shape = CircleShape,
                                color = when {
                                    active -> MaterialTheme.colorScheme.primary
                                    answered -> ext.success.copy(alpha = 0.25f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    LinearProgressIndicator(
                        progress = { (state.currentIndex + 1f) / questions.size },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                    )

                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Question ${state.currentIndex + 1} of ${questions.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.cyan
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = question.prompt,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    options.forEachIndexed { optIdx, text ->
                        val isSelected = selected == optIdx
                        val prefix = listOf("A", "B", "C", "D")[optIdx]
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { viewModel.selectAnswer(question.id, optIdx) }
                                .testTag("quiz_option_$optIdx"),
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                            else MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            border = BorderStroke(
                                1.5.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else ext.subtleBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = prefix,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(text = text, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.goToQuestion(state.currentIndex - 1) },
                            enabled = state.currentIndex > 0,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Previous")
                        }
                        if (state.currentIndex < questions.lastIndex) {
                            Button(
                                onClick = { viewModel.goToQuestion(state.currentIndex + 1) },
                                modifier = Modifier.weight(1f).testTag("quiz_next_button")
                            ) {
                                Text("Next")
                            }
                        } else {
                            GradientPrimaryButton(
                                text = "Submit Quiz",
                                onClick = { viewModel.submitActiveQuiz(onQuizCompleted) },
                                modifier = Modifier.weight(1f),
                                testTag = "quiz_submit_button"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuizResultsScreen(
    resultId: Long,
    viewModel: QuizViewModel,
    onBackToCenter: () -> Unit,
    onRestartQuiz: (Long) -> Unit
) {
    val detail by viewModel.resultDetail.collectAsStateWithLifecycle()
    val ext = StudySphereTheme.extended

    LaunchedEffect(resultId) {
        viewModel.loadResultDetail(resultId)
    }

    CosmicBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                StudySphereTopBar(
                    title = "Quiz Results",
                    onBack = onBackToCenter
                )
            }
        ) { innerPadding ->
            val result = detail.result
            if (result == null) {
                Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                    Text("Loading results...", color = ext.mutedText)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = ext.cardBorder
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressRing(
                                    progress = result.score / 100f,
                                    size = 110.dp,
                                    strokeWidth = 10.dp,
                                    primaryColor = if (result.score >= 70) ext.success else ext.warning
                                ) {
                                    Text(
                                        text = "${result.score}%",
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                Text(result.quizTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "${result.correctAnswers}/${result.totalQuestions} correct • ${result.timeTakenSeconds}s • +${result.xpEarned} XP",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ext.cyan
                                )
                                Spacer(Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onRestartQuiz(result.quizId) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.Refresh, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Restart")
                                    }
                                    GradientPrimaryButton(
                                        text = "Quiz Center",
                                        onClick = onBackToCenter,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text("Answer Review", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    items(detail.questions, key = { it.id }) { q ->
                        val chosen = detail.selectedAnswers[q.id] ?: -1
                        val isCorrect = chosen == q.correctOptionIndex
                        val options = listOf(q.optionA, q.optionB, q.optionC, q.optionD)
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = if (isCorrect) ext.success.copy(alpha = 0.4f) else MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (isCorrect) Icons.Filled.CheckCircle else Icons.Filled.Close,
                                    contentDescription = null,
                                    tint = if (isCorrect) ext.success else MaterialTheme.colorScheme.error
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(q.prompt, style = MaterialTheme.typography.titleSmall)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Your answer: ${options.getOrNull(chosen) ?: "Unanswered"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isCorrect) ext.success else MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = "Correct answer: ${options.getOrNull(q.correctOptionIndex).orEmpty()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.success,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = q.explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText
                            )
                        }
                    }
                }
            }
        }
    }
}
