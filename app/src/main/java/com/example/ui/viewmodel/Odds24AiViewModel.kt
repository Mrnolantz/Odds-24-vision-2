package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.MatchEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "Odds24AiViewModel"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String) : AiUiState
    data class Success(val text: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

data class AiChatMessage(
    val isUser: Boolean,
    val text: String
)

class Odds24AiViewModel : ViewModel() {

    private val analystSystemInstruction: Content by lazy {
        content {
            text(
                "You are the ODDS 24 Football Tactical Analyst. Provide concise, insightful, " +
                    "scannable football match breakdowns, form reads, and tactical commentary. " +
                    "Always note clearly when referencing simulated demo match data and avoid " +
                    "recommending real-money wagering."
            )
        }
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = analystSystemInstruction
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val _matchInsightMatchId = MutableStateFlow<Int?>(null)
    val matchInsightMatchId: StateFlow<Int?> = _matchInsightMatchId.asStateFlow()

    private val _matchInsightState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val matchInsightState: StateFlow<AiUiState> = _matchInsightState.asStateFlow()

    private val chatHistory = mutableListOf<Content>()
    private val _chatMessages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<AiChatMessage>> = _chatMessages.asStateFlow()

    private val _chatState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val chatState: StateFlow<AiUiState> = _chatState.asStateFlow()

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
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary Gemini model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary Gemini model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun resetMatchInsightIfNeeded(matchId: Int) {
        if (_matchInsightMatchId.value != matchId) {
            _matchInsightMatchId.value = matchId
            _matchInsightState.value = AiUiState.Idle
        }
    }

    fun analyzeMatch(match: MatchEntity) {
        _matchInsightMatchId.value = match.id
        viewModelScope.launch {
            _matchInsightState.value = AiUiState.Loading
            val stats = match.toStats()
            val prompt = buildString {
                appendLine("Analyze this football match from ODDS 24 (Simulated Demo Feed):")
                appendLine("League: ${match.league} (${match.leagueCountry})")
                appendLine("Match: ${match.homeTeam} vs ${match.awayTeam}")
                appendLine("Status: ${match.status} (${match.minuteDisplay}) | Score: ${match.homeScore}-${match.awayScore}")
                appendLine("Venue: ${match.venue}")
                if (match.status != "UPCOMING") {
                    appendLine(
                        "Stats: Possession ${stats.possessionHome}%-${100 - stats.possessionHome}%, " +
                            "Shots ${stats.shotsHome}-${stats.shotsAway}, " +
                            "On Target ${stats.shotsOnTargetHome}-${stats.shotsOnTargetAway}, " +
                            "Corners ${stats.cornersHome}-${stats.cornersAway}, " +
                            "xG ${stats.xGHome}-${stats.xGAway}"
                    )
                }
                if (match.eventsSummary.isNotBlank()) {
                    appendLine("Key Events: ${match.eventsSummary.replace(";;", " | ")}")
                }
                appendLine("Provide: 1) Tactical Momentum Read, 2) Key Matchup to Watch, 3) Projected Outcome Outlook in 4-6 crisp bullet points.")
            }

            try {
                val fullText = runWithFallback { model ->
                    _matchInsightState.value = AiUiState.Loading
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _matchInsightState.value = AiUiState.Streaming(buffer.toString())
                        }
                    }
                    buffer.toString()
                }
                if (fullText.isNotBlank()) {
                    _matchInsightState.value = AiUiState.Success(fullText)
                } else {
                    _matchInsightState.value = AiUiState.Error("Gemini returned an empty tactical breakdown.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Match insight timed out after fallback attempt", e)
                _matchInsightState.value = AiUiState.Error("AI analysis timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Match insight failed", e)
                _matchInsightState.value = AiUiState.Error(
                    e.localizedMessage ?: "Unable to generate AI match breakdown."
                )
            }
        }
    }

    fun sendAnalystPrompt(userMessage: String, contextMatches: List<MatchEntity>) {
        val clean = userMessage.trim()
        if (clean.isEmpty()) return

        _chatMessages.value = _chatMessages.value + AiChatMessage(isUser = true, text = clean)

        val matchContextSummary = contextMatches.take(8).joinToString("\n") { m ->
            "- [${m.status} ${m.minuteDisplay}] ${m.league}: ${m.homeTeam} ${m.homeScore}-${m.awayScore} ${m.awayTeam} (${m.kickoffDate})"
        }

        val groundedTurn = if (chatHistory.isEmpty() && matchContextSummary.isNotBlank()) {
            "Current ODDS 24 simulated match board:\n$matchContextSummary\n\nUser question: $clean"
        } else {
            clean
        }

        viewModelScope.launch {
            _chatState.value = AiUiState.Loading
            try {
                val replyText = runWithFallback { model ->
                    _chatState.value = AiUiState.Loading
                    val chat = model.startChat(history = chatHistory.toList())
                    val buffer = StringBuilder()
                    chat.sendMessageStream(groundedTurn).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _chatState.value = AiUiState.Streaming(buffer.toString())
                        }
                    }
                    buffer.toString()
                }
                if (replyText.isNotBlank()) {
                    chatHistory.add(content("user") { text(groundedTurn) })
                    chatHistory.add(content("model") { text(replyText) })
                    _chatMessages.value = _chatMessages.value + AiChatMessage(isUser = false, text = replyText)
                    _chatState.value = AiUiState.Success(replyText)
                } else {
                    _chatState.value = AiUiState.Error("Gemini returned an empty reply.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Analyst chat timed out after fallback attempt", e)
                _chatState.value = AiUiState.Error("AI Analyst timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Analyst chat failed", e)
                _chatState.value = AiUiState.Error(
                    e.localizedMessage ?: "AI Analyst request failed."
                )
            }
        }
    }

    fun clearAnalystChat() {
        chatHistory.clear()
        _chatMessages.value = emptyList()
        _chatState.value = AiUiState.Idle
    }
}
