package com.example.data.remote

import com.example.core.datastore.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

@Serializable
data class GeminiPart(val text: String = "")

@Serializable
data class GeminiContent(
    val role: String = "user",
    val parts: List<GeminiPart> = emptyList()
)

@Serializable
data class GeminiGenerationConfig(
    val temperature: Double = 0.65,
    val maxOutputTokens: Int = 2048
)

@Serializable
data class GeminiRequest(
    val systemInstruction: GeminiContent? = null,
    val contents: List<GeminiContent>,
    val generationConfig: GeminiGenerationConfig = GeminiGenerationConfig()
)

@Serializable
data class GeminiCandidate(
    val content: GeminiContent? = null,
    val finishReason: String? = null
)

@Serializable
data class GeminiErrorDetail(
    val code: Int = 0,
    val message: String = "",
    val status: String = ""
)

@Serializable
data class GeminiResponse(
    val candidates: List<GeminiCandidate> = emptyList(),
    val error: GeminiErrorDetail? = null
)

@Serializable
data class GeneratedQuizQuestionDto(
    val prompt: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctOptionIndex: Int,
    val explanation: String
)

@Serializable
data class GeneratedQuizDto(
    val title: String,
    val description: String = "",
    val questions: List<GeneratedQuizQuestionDto> = emptyList()
)

sealed class GeminiResult<out T> {
    data class Success<T>(val data: T) : GeminiResult<T>()
    data class Error(val message: String, val code: Int? = null) : GeminiResult<Nothing>()
}

class GeminiApiService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val mediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun testConnection(apiKey: String, model: String): GeminiResult<String> {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return GeminiResult.Error("API key is empty.")
        }
        return generateText(
            apiKey = cleanKey,
            model = model,
            systemPrompt = "You are a connectivity test assistant. Reply briefly in one sentence.",
            history = emptyList(),
            userPrompt = "Respond with: StudySphere Gemini connection verified."
        )
    }

    suspend fun generateText(
        apiKey: String,
        model: String,
        systemPrompt: String,
        history: List<Pair<String, String>>,
        userPrompt: String,
        language: AppLanguage = AppLanguage.ENGLISH
    ): GeminiResult<String> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext GeminiResult.Error("No Gemini API key configured.")
        }
        val safeModel = model.trim().ifBlank { "gemini-2.5-flash" }
        val langInstruction = when (language) {
            AppLanguage.ENGLISH -> "Respond clearly and concisely in English."
            AppLanguage.AFAAN_OROMOO -> "Deebii kee Afaan Oromoo qulqulluu fi ifa ta'een barreessi. Hiika barnootaa sirrii fayyadami."
        }

        val contents = history.takeLast(10).map { (role, text) ->
            GeminiContent(
                role = if (role == "model") "model" else "user",
                parts = listOf(GeminiPart(text))
            )
        } + GeminiContent(
            role = "user",
            parts = listOf(GeminiPart(userPrompt))
        )

        val payload = GeminiRequest(
            systemInstruction = GeminiContent(
                role = "user",
                parts = listOf(GeminiPart("$systemPrompt\n\nLanguage requirement: $langInstruction"))
            ),
            contents = contents
        )

        val url = "https://generativelanguage.googleapis.com/v1beta/models/$safeModel:generateContent"
        val bodyJson = json.encodeToString(GeminiRequest.serializer(), payload)

        var attempt = 0
        val maxAttempts = 2
        while (attempt <= maxAttempts) {
            try {
                val request = Request.Builder()
                    .url(url)
                    .addHeader("x-goog-api-key", cleanKey)
                    .addHeader("Content-Type", "application/json")
                    .post(bodyJson.toRequestBody(mediaType))
                    .build()

                client.newCall(request).execute().use { response ->
                    val rawBody = response.body?.string().orEmpty()
                    if (response.isSuccessful) {
                        val parsed = json.decodeFromString(GeminiResponse.serializer(), rawBody)
                        val reply = parsed.candidates
                            .firstOrNull()
                            ?.content
                            ?.parts
                            ?.joinToString("\n") { it.text }
                            ?.trim()
                            .orEmpty()
                        return@withContext if (reply.isNotBlank()) {
                            GeminiResult.Success(reply)
                        } else {
                            GeminiResult.Error("Gemini returned an empty response.", response.code)
                        }
                    } else {
                        val errorMsg = runCatching {
                            json.decodeFromString(GeminiResponse.serializer(), rawBody).error?.message
                        }.getOrNull()?.takeIf { it.isNotBlank() }
                            ?: "HTTP ${response.code}: ${response.message}"

                        if ((response.code == 429 || response.code >= 500) && attempt < maxAttempts) {
                            attempt++
                            delay(700L * attempt)
                        } else {
                            return@withContext GeminiResult.Error(errorMsg, response.code)
                        }
                    }
                }
            } catch (e: IOException) {
                if (attempt < maxAttempts) {
                    attempt++
                    delay(600L * attempt)
                } else {
                    return@withContext GeminiResult.Error(
                        "Network error: ${e.localizedMessage ?: "Check your internet connection."}"
                    )
                }
            } catch (e: Exception) {
                return@withContext GeminiResult.Error(
                    "Unexpected AI response error: ${e.localizedMessage ?: "Unknown error"}"
                )
            }
        }
        GeminiResult.Error("Request failed after retries.")
    }

    suspend fun generateStructuredQuiz(
        apiKey: String,
        model: String,
        topic: String,
        questionCount: Int = 5,
        language: AppLanguage = AppLanguage.ENGLISH
    ): GeminiResult<GeneratedQuizDto> {
        val langNote = if (language == AppLanguage.AFAAN_OROMOO) {
            "Write all prompts, options, title, and explanations in Afaan Oromoo."
        } else {
            "Write all prompts, options, title, and explanations in English."
        }
        val prompt = """
            Create a $questionCount-question multiple choice quiz about "$topic".
            $langNote
            Return ONLY valid JSON matching this exact schema without markdown fences:
            {
              "title": "Quiz title",
              "description": "Brief description",
              "questions": [
                {
                  "prompt": "Question text",
                  "optionA": "First choice",
                  "optionB": "Second choice",
                  "optionC": "Third choice",
                  "optionD": "Fourth choice",
                  "correctOptionIndex": 0,
                  "explanation": "Why the answer is correct"
                }
              ]
            }
        """.trimIndent()

        return when (val result = generateText(
            apiKey = apiKey,
            model = model,
            systemPrompt = "You are an educational quiz generator that outputs strict valid JSON only.",
            history = emptyList(),
            userPrompt = prompt,
            language = language
        )) {
            is GeminiResult.Error -> result
            is GeminiResult.Success -> {
                val cleaned = result.data
                    .removePrefix("```json")
                    .removePrefix("```")
                    .removeSuffix("```")
                    .trim()
                val start = cleaned.indexOf('{')
                val end = cleaned.lastIndexOf('}')
                if (start < 0 || end <= start) {
                    return GeminiResult.Error("Could not parse structured quiz JSON from Gemini.")
                }
                val jsonSlice = cleaned.substring(start, end + 1)
                return try {
                    val dto = json.decodeFromString(GeneratedQuizDto.serializer(), jsonSlice)
                    if (dto.questions.isEmpty()) {
                        GeminiResult.Error("Generated quiz contained no questions.")
                    } else {
                        GeminiResult.Success(dto)
                    }
                } catch (e: Exception) {
                    GeminiResult.Error("Invalid quiz JSON format: ${e.localizedMessage}")
                }
            }
        }
    }

    companion object {
        val SUPPORTED_MODELS = listOf(
            "gemini-2.5-flash",
            "gemini-2.5-pro",
            "gemini-2.0-flash"
        )
    }
}
