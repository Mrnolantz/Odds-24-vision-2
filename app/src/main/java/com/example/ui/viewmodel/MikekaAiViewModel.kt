package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ui.i18n.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.UUID

private const val TAG = "MikekaAiViewModel"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L
private const val MAX_FIRESTORE_IMAGE_BASE64 = 240_000

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AiChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

sealed interface AiChatUiState {
    data object Idle : AiChatUiState
    data object Loading : AiChatUiState
    data class Streaming(val partial: String) : AiChatUiState
    data class Error(val message: String) : AiChatUiState
}

data class GeneratedNewsDraft(
    val title: String,
    val league: String,
    val summary: String,
    val eventType: String,
    val imagePrompt: String
)

sealed interface NewsDraftUiState {
    data object Idle : NewsDraftUiState
    data object Loading : NewsDraftUiState
    data class Ready(val draft: GeneratedNewsDraft) : NewsDraftUiState
    data class Error(val message: String) : NewsDraftUiState
}

sealed interface NewsImageUiState {
    data object Idle : NewsImageUiState
    data object Loading : NewsImageUiState
    data class Success(val bitmap: Bitmap, val base64: String) : NewsImageUiState
    data class Error(val message: String) : NewsImageUiState
}

class MikekaAiViewModel : ViewModel() {

    private val chatSystemPrompt = content {
        text(
            "You are ODDS 24 AI, a sharp, friendly, grounded football and community betting-slip assistant inside the ODDS 24 social app. " +
                "Respond in the exact language requested by the user (default Kiswahili if ambiguous). " +
                "Help users analyze betting slip risk, brainstorm group discussion topics, suggest smart bankroll discipline, " +
                "explain football tactics/markets (Over 2.5, BTTS/GG, Handicap), and never claim guaranteed wins or pretend to show live real-time scores. " +
                "Keep answers crisp, well-structured, and easy to scan on mobile."
        )
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = chatSystemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryChatModel by lazy {
        createChatModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val newsJsonSchema = Schema.obj(
        mapOf(
            "title" to Schema.string("Short punchy sports headline (max 95 characters)"),
            "league" to Schema.string("League or competition name (e.g. Premier League, Ligi Kuu Bara, UEFA Champions League)"),
            "summary" to Schema.string("Clear editorial news summary in 2-4 concise sentences"),
            "eventType" to Schema.string("One of: Breaking, Mechi, Usajili, Jeraha, Uchambuzi"),
            "imagePrompt" to Schema.string("Vivid photorealistic sports-editorial English image prompt describing the stadium, players/action silhouette, dramatic lighting, no text or watermarks")
        )
    )

    private val newsSystemPrompt = content {
        text(
            "You are a sports newsroom editor for ODDS 24. " +
                "Generate realistic, engaging football news/event announcement cards for a sports social feed based on the user's topic. " +
                "Write title, league, summary, and eventType in the requested language (Kiswahili for SW, English for EN). " +
                "Write imagePrompt in English, photorealistic editorial football photography style, zero text overlays, zero watermarks, zero logos. " +
                "Do not invent guaranteed betting outcomes or falsely claim unverified live scores as official facts; frame previews/scenarios clearly."
        )
    }

    private fun createNewsModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = newsSystemPrompt,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = newsJsonSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryNewsModel by lazy {
        createNewsModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackNewsModel by lazy {
        createNewsModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val newsImageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(AspectRatio.LANDSCAPE_16x9)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
        )
    }

    private val _messages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val messages: StateFlow<List<AiChatMessage>> = _messages.asStateFlow()

    private val _chatState = MutableStateFlow<AiChatUiState>(AiChatUiState.Idle)
    val chatState: StateFlow<AiChatUiState> = _chatState.asStateFlow()

    private val _newsDraftState = MutableStateFlow<NewsDraftUiState>(NewsDraftUiState.Idle)
    val newsDraftState: StateFlow<NewsDraftUiState> = _newsDraftState.asStateFlow()

    private val _newsImageState = MutableStateFlow<NewsImageUiState>(NewsImageUiState.Idle)
    val newsImageState: StateFlow<NewsImageUiState> = _newsImageState.asStateFlow()

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun sendChatMessage(
        userPrompt: String,
        language: AppLanguage,
        slipsCount: Int,
        groupsCount: Int,
        favoriteTeams: List<String>
    ) {
        val clean = userPrompt.trim()
        if (clean.isEmpty()) return
        if (_chatState.value is AiChatUiState.Loading || _chatState.value is AiChatUiState.Streaming) return

        val userMsg = AiChatMessage(isUser = true, text = clean)
        val assistantMsgId = UUID.randomUUID().toString()
        val historySnapshot = _messages.value.takeLast(8)
        _messages.value = _messages.value + userMsg + AiChatMessage(
            id = assistantMsgId,
            isUser = false,
            text = "",
            isStreaming = true
        )
        _chatState.value = AiChatUiState.Loading

        val langLabel = if (language == AppLanguage.SW) "Kiswahili" else "English"
        val teamsCtx = favoriteTeams.take(5).joinToString(", ").ifBlank { "none listed" }
        val conversationBlock = buildString {
            append("Reply language: $langLabel.\n")
            append("Community context: $slipsCount mikeka posted, $groupsCount groups active, user favorite teams: $teamsCtx.\n")
            if (historySnapshot.isNotEmpty()) {
                append("Recent conversation:\n")
                historySnapshot.forEach { m ->
                    val role = if (m.isUser) "User" else "Assistant"
                    append("$role: ${m.text.take(400)}\n")
                }
            }
            append("Current user question: $clean")
        }

        viewModelScope.launch {
            try {
                val fullText = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
                    val accumulated = StringBuilder()
                    model.generateContentStream(conversationBlock).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            val partial = accumulated.toString()
                            _chatState.value = AiChatUiState.Streaming(partial)
                            _messages.value = _messages.value.map { msg ->
                                if (msg.id == assistantMsgId) {
                                    msg.copy(text = partial, isStreaming = true)
                                } else msg
                            }
                        }
                    }
                    accumulated.toString()
                }
                if (fullText.isNotBlank()) {
                    _messages.value = _messages.value.map { msg ->
                        if (msg.id == assistantMsgId) {
                            msg.copy(text = fullText.trim(), isStreaming = false)
                        } else msg
                    }
                    _chatState.value = AiChatUiState.Idle
                } else {
                    _messages.value = _messages.value.filterNot { it.id == assistantMsgId }
                    _chatState.value = AiChatUiState.Error(
                        if (language == AppLanguage.SW) "AI haijarudisha jibu. Jaribu tena." else "AI returned an empty response."
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI chat timed out", e)
                _messages.value = _messages.value.filterNot { it.id == assistantMsgId }
                _chatState.value = AiChatUiState.Error(
                    if (language == AppLanguage.SW) "Muda wa majibu umeisha. Tafadhali jaribu tena." else "Request timed out. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI chat failed", e)
                _messages.value = _messages.value.filterNot { it.id == assistantMsgId }
                _chatState.value = AiChatUiState.Error(
                    e.localizedMessage ?: if (language == AppLanguage.SW) "Hitilafu ya AI imetokea." else "AI request failed."
                )
            }
        }
    }

    fun clearChat() {
        _messages.value = emptyList()
        _chatState.value = AiChatUiState.Idle
    }

    fun clearChatError() {
        if (_chatState.value is AiChatUiState.Error) {
            _chatState.value = AiChatUiState.Idle
        }
    }

    fun generateNewsDraft(topic: String, language: AppLanguage) {
        val clean = topic.trim()
        if (clean.isEmpty()) return
        if (_newsDraftState.value is NewsDraftUiState.Loading) return

        val langLabel = if (language == AppLanguage.SW) "Kiswahili" else "English"
        val prompt = "Language: $langLabel. Create a football news/event social post about: $clean"

        viewModelScope.launch {
            _newsDraftState.value = NewsDraftUiState.Loading
            _newsImageState.value = NewsImageUiState.Idle
            try {
                val rawJson = runWithFallback(primaryNewsModel, fallbackNewsModel) { model ->
                    val sb = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            sb.append(delta)
                        }
                    }
                    sb.toString()
                }
                val json = JSONObject(rawJson)
                val draft = GeneratedNewsDraft(
                    title = json.optString("title").trim().take(120),
                    league = json.optString("league", "Soka la Dunia").trim().take(60),
                    summary = json.optString("summary").trim().take(800),
                    eventType = json.optString("eventType", "Habari").trim().take(40),
                    imagePrompt = json.optString("imagePrompt").trim().ifBlank {
                        "Editorial wide-angle night football stadium action shot under bright floodlights, dramatic sports photography, no text, no watermarks"
                    }
                )
                if (draft.title.isBlank() || draft.summary.isBlank()) {
                    _newsDraftState.value = NewsDraftUiState.Error(
                        if (language == AppLanguage.SW) "AI imeshindwa kuunda habari kamili." else "AI returned incomplete news content."
                    )
                } else {
                    _newsDraftState.value = NewsDraftUiState.Ready(draft)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "News draft timed out", e)
                _newsDraftState.value = NewsDraftUiState.Error(
                    if (language == AppLanguage.SW) "Muda umeisha kuunda habari. Jaribu tena." else "Timed out generating news draft."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "News draft failed", e)
                _newsDraftState.value = NewsDraftUiState.Error(
                    e.localizedMessage ?: if (language == AppLanguage.SW) "Imeshindwa kuunda habari na AI." else "Failed to generate news draft."
                )
            }
        }
    }

    fun generateNewsImage(imagePrompt: String, language: AppLanguage) {
        val clean = imagePrompt.trim()
        if (clean.isEmpty()) return
        if (_newsImageState.value is NewsImageUiState.Loading) return

        viewModelScope.launch {
            _newsImageState.value = NewsImageUiState.Loading
            try {
                val bitmap = withTimeout(IMAGE_TIMEOUT_MS) {
                    val response = newsImageModel.generateContent(clean)
                    response.candidates.firstOrNull()
                        ?.content?.parts?.filterIsInstance<ImagePart>()
                        ?.firstOrNull()
                        ?.image
                }
                if (bitmap != null) {
                    val encoded = withContext(Dispatchers.Default) {
                        compressBitmapToBase64(bitmap)
                    }
                    _newsImageState.value = NewsImageUiState.Success(bitmap, encoded)
                } else {
                    _newsImageState.value = NewsImageUiState.Error(
                        if (language == AppLanguage.SW) "Hakuna picha iliyorudishwa na AI." else "No image was returned by the model."
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Image generation timed out", e)
                _newsImageState.value = NewsImageUiState.Error(
                    if (language == AppLanguage.SW) "Kutengeneza picha kumechukua zaidi ya sekunde 60." else "Image generation timed out after 60 seconds."
                )
            } catch (e: QuotaExceededException) {
                Log.e(TAG, "Image generation quota exceeded", e)
                _newsImageState.value = NewsImageUiState.Error(
                    if (language == AppLanguage.SW) {
                        "Kikomo cha picha za AI kimefikiwa (inahitaji mpango wa Firebase Blaze). Unaweza kuchapisha habari bila picha."
                    } else {
                        "AI image quota exceeded (requires Firebase Blaze plan). You can still publish text news."
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation failed", e)
                _newsImageState.value = NewsImageUiState.Error(
                    e.localizedMessage ?: if (language == AppLanguage.SW) "Imeshindwa kuunda picha." else "Image generation failed."
                )
            }
        }
    }

    fun resetNewsStudio() {
        _newsDraftState.value = NewsDraftUiState.Idle
        _newsImageState.value = NewsImageUiState.Idle
    }

    private fun compressBitmapToBase64(bitmap: Bitmap): String {
        val maxWidth = 640
        val scaled = if (bitmap.width > maxWidth) {
            val ratio = maxWidth.toFloat() / bitmap.width.toFloat()
            val targetHeight = (bitmap.height * ratio).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(bitmap, maxWidth, targetHeight, true)
        } else {
            bitmap
        }

        val qualities = listOf(68, 52, 38, 28)
        for (q in qualities) {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, q, out)
            val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            if (encoded.length <= MAX_FIRESTORE_IMAGE_BASE64) {
                return encoded
            }
        }
        return ""
    }
}
