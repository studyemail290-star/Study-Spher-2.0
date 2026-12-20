package com.example.features.ai

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.datastore.AppLanguage
import com.example.core.theme.CosmicBackdrop
import com.example.core.theme.GlassCard
import com.example.core.theme.GradientPrimaryButton
import com.example.core.theme.MonoFontFamily
import com.example.core.theme.StatusBadge
import com.example.core.theme.StudySphereTheme
import com.example.core.theme.StudySphereTopBar
import com.example.core.utils.LocalAppStrings
import com.example.data.remote.GeminiApiService

@Composable
fun AiAssistantScreen(
    viewModel: AiViewModel,
    onOpenGeminiConfig: () -> Unit,
    onLaunchGeneratedQuiz: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val ext = StudySphereTheme.extended
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    var inputPrompt by remember { mutableStateOf("") }

    LaunchedEffect(state.statusBanner) {
        state.statusBanner?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearBanner()
        }
    }

    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.img_ai_orb),
                        contentDescription = "AI Tutor Orb",
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(strings.aiAssistant, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (state.hasApiKey) "${state.model} • ${state.responseLanguage.displayName}" else "API Key Required",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.hasApiKey) ext.cyan else ext.warning
                        )
                    }
                }
                Row {
                    if (state.messages.isNotEmpty()) {
                        IconButton(onClick = viewModel::clearConversation) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear conversation")
                        }
                    }
                    IconButton(
                        onClick = onOpenGeminiConfig,
                        modifier = Modifier.testTag("ai_open_config_button")
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = strings.geminiConfig)
                    }
                }
            }

            // Language + Mode Selector
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = state.responseLanguage == lang,
                        onClick = { viewModel.setLanguage(lang) },
                        label = { Text(lang.displayName) }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AiTaskMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.selectedMode == mode,
                        onClick = { viewModel.selectMode(mode) },
                        label = { Text(mode.label) }
                    )
                }
            }

            if (!state.hasApiKey) {
                Spacer(Modifier.height(10.dp))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = ext.warning.copy(alpha = 0.5f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = ext.warning)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = strings.aiKeyMissingWarning,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    GradientPrimaryButton(
                        text = strings.configureGeminiKey,
                        onClick = onOpenGeminiConfig,
                        icon = Icons.Filled.Key,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "ai_setup_key_button"
                    )
                }
            }

            // Chat Messages or Suggested Prompts
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.messages.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Suggested Prompts",
                                style = MaterialTheme.typography.titleSmall,
                                color = ext.cyan
                            )
                            Spacer(Modifier.height(8.dp))
                            val suggestions = listOf(
                                "Explain quadratic equations step by step",
                                "Summarize cellular respiration and ATP",
                                "Create a 5-day physics exam revision plan",
                                "Generate a 5-question quiz on chemical bonding"
                            )
                            suggestions.forEach { s ->
                                AssistChip(
                                    onClick = { inputPrompt = s },
                                    label = { Text(s) },
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                items(state.messages, key = { it.id }) { msg ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = if (msg.isUser) Alignment.CenterEnd else Alignment.CenterStart
                    ) {
                        Surface(
                            modifier = Modifier.widthIn(max = 320.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = when {
                                msg.isError -> MaterialTheme.colorScheme.errorContainer
                                msg.isUser -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.surface
                            },
                            border = if (msg.isUser) null else BorderStroke(1.dp, ext.subtleBorder)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (msg.isUser) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                if (!msg.isUser && !msg.isError) {
                                    Row(
                                        modifier = Modifier.padding(top = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        IconButton(
                                            onClick = { clipboard.setText(AnnotatedString(msg.text)) }
                                        ) {
                                            Icon(
                                                Icons.Filled.ContentCopy,
                                                contentDescription = "Copy response",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.saveAiResponseAsNote(msg.text) }
                                        ) {
                                            Icon(
                                                Icons.Filled.BookmarkAdd,
                                                contentDescription = "Save to Smart Notes",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        if (msg.generatedQuizId != null) {
                                            TextButton(
                                                onClick = { onLaunchGeneratedQuiz(msg.generatedQuizId) }
                                            ) {
                                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Play Quiz")
                                            }
                                        }
                                    }
                                }
                                if (msg.canRetry) {
                                    TextButton(onClick = { viewModel.retryMessage(msg) }) {
                                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Retry")
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.isLoading) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("Gemini is thinking...", style = MaterialTheme.typography.bodySmall, color = ext.cyan)
                        }
                    }
                }
            }

            // Input Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputPrompt,
                    onValueChange = { inputPrompt = it },
                    placeholder = { Text("Ask ${state.selectedMode.label}...") },
                    maxLines = 3,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.weight(1f).testTag("ai_prompt_input")
                )
                IconButton(
                    onClick = {
                        val toSend = inputPrompt
                        inputPrompt = ""
                        viewModel.sendPrompt(toSend)
                    },
                    enabled = inputPrompt.isNotBlank() && !state.isLoading,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .testTag("ai_send_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send prompt",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun GeminiConfigScreen(
    viewModel: AiViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val ext = StudySphereTheme.extended

    var keyInput by remember { mutableStateOf("") }
    var showKeyInput by remember { mutableStateOf(false) }

    CosmicBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                StudySphereTopBar(
                    title = strings.geminiConfig,
                    onBack = onBack
                )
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
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (state.hasApiKey) ext.success.copy(alpha = 0.45f) else ext.warning.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Connection Status", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(state.connectionStatus, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                        StatusBadge(
                            text = if (state.hasApiKey) "Configured" else "Not Set",
                            color = if (state.hasApiKey) ext.success else ext.warning
                        )
                    }
                    if (state.maskedApiKey != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Saved Key: ${state.maskedApiKey}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                            color = ext.cyan
                        )
                    }
                }

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Your Personal Gemini API Key", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = keyInput,
                        onValueChange = { keyInput = it },
                        label = { Text("Enter Gemini API Key (AIza...)") },
                        trailingIcon = {
                            IconButton(onClick = { showKeyInput = !showKeyInput }) {
                                Icon(
                                    imageVector = if (showKeyInput) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = "Show or hide API key"
                                )
                            }
                        },
                        visualTransformation = if (showKeyInput) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("gemini_key_input")
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GradientPrimaryButton(
                            text = "Save Key",
                            onClick = {
                                viewModel.saveApiKey(keyInput)
                                keyInput = ""
                            },
                            enabled = keyInput.isNotBlank(),
                            modifier = Modifier.weight(1f),
                            testTag = "gemini_save_key_button"
                        )
                        OutlinedButton(
                            onClick = { viewModel.testConnection(keyInput.takeIf { it.isNotBlank() }) },
                            enabled = !state.isTestingConnection && (keyInput.isNotBlank() || state.hasApiKey),
                            modifier = Modifier.weight(1f).height(52.dp).testTag("gemini_test_button")
                        ) {
                            if (state.isTestingConnection) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Text("Test API")
                            }
                        }
                    }
                    if (state.hasApiKey) {
                        Spacer(Modifier.height(10.dp))
                        TextButton(
                            onClick = viewModel::removeApiKey,
                            modifier = Modifier.testTag("gemini_remove_key_button")
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(6.dp))
                            Text("Remove Saved Key", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                // Model & Language Config
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Gemini Model", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GeminiApiService.SUPPORTED_MODELS.forEach { m ->
                            FilterChip(
                                selected = state.model == m,
                                onClick = { viewModel.setModel(m) },
                                label = { Text(m) }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("AI Response Language", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = state.responseLanguage == lang,
                                onClick = { viewModel.setLanguage(lang) },
                                label = { Text(lang.displayName) }
                            )
                        }
                    }
                }

                // Instructions + Security Disclosure
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = ext.warning.copy(alpha = 0.35f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Security, contentDescription = null, tint = ext.warning)
                        Spacer(Modifier.width(8.dp))
                        Text("Setup & Security Disclosure", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "1. Visit Google AI Studio (aistudio.google.com) and create a personal Gemini API key.\n" +
                            "2. Paste your key above — it is encrypted locally using Android Keystore AES-GCM and isolated to your student account.\n" +
                            "3. After saving, the full key is never displayed again and is never included in JSON backups.\n\n" +
                            "Security Limitation: A Gemini API key stored and used directly from a mobile device can potentially be extracted from client storage or memory. User-provided keys are intended for personal-use convenience; a backend proxy is required for stronger production-grade key protection.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText
                    )
                }
            }
        }
    }
}
