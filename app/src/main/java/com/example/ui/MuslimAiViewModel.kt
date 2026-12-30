package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.AppLanguage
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
import com.google.firebase.appcheck.FirebaseAppCheck
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "MuslimAiViewModel"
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
    "deadline exceeded"
)

data class MuslimAiMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

data class MuslimAiUiState(
    val messages: List<MuslimAiMessage> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isAppCheckError: Boolean = false,
    val appCheckProbeDetail: String? = null,
    val lastFailedPrompt: String? = null
)

class MuslimAiViewModel : ViewModel() {

    private val sharedSystemInstruction: Content = content("system") {
        text(
            "You are Muslim AI, a warm, clear, modern Islamic study companion inside KhatmFlow. " +
                "Write naturally like a thoughtful contemporary assistant in concise, easy-to-read paragraphs. " +
                "Never use raw formatting symbols such as #, ##, ###, **, ***, >, ---, ===, or ÷ anywhere in your replies. " +
                "When organizing steps or points, write a short plain title on its own line and use simple numbered lines (1. 2. 3.) or plain sentences with gentle spacing. " +
                "Keep answers compassionate, grounded in mainstream Quran and authentic Sunnah, and free of filler or robotic templates. " +
                "When answering in Amharic, use natural, fluent Ge'ez Amharic script. " +
                "Match the language of the user's question (or the requested app language when greeted). " +
                "For complex jurisprudential (fiqh) disputes or personal fatwas, present well-known scholarly views fairly " +
                "and gently advise verifying with a trusted local Islamic scholar."
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = sharedSystemInstruction
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400.
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val conversationHistory = mutableListOf<Content>()
    private var messageCounter = 0L

    private val _uiState = MutableStateFlow(MuslimAiUiState())
    val uiState: StateFlow<MuslimAiUiState> = _uiState.asStateFlow()

    private fun nextId(): String {
        messageCounter += 1
        return "msg_$messageCounter"
    }

    private fun rawErrorDetail(e: Exception): String = listOfNotNull(
        e.localizedMessage?.takeIf { it.isNotBlank() },
        e.message?.takeIf { it.isNotBlank() && it != e.localizedMessage },
        e.cause?.message?.takeIf { it.isNotBlank() && it != e.message }
    ).joinToString(" — ").ifBlank { e.javaClass.simpleName }

    private fun isAppCheckFailure(e: Exception): Boolean {
        val lower = rawErrorDetail(e).lowercase()
        return "app check" in lower ||
            "attestation" in lower ||
            Regex("\\b403\\b").containsMatchIn(lower) ||
            "permission_denied" in lower
    }

    private fun probeAppCheckToken() {
        runCatching {
            FirebaseAppCheck.getInstance().getAppCheckToken(false)
                .addOnCompleteListener { task ->
                    val detail = if (task.isSuccessful) {
                        val tokenLen = task.result?.token?.length ?: 0
                        "Probe: token fetched ($tokenLen chars) but server rejected it."
                    } else {
                        val msg = task.exception?.let { "${it.javaClass.simpleName}: ${it.message.orEmpty().take(120)}" }
                            ?: "unknown token error"
                        "Probe error: $msg"
                    }
                    _uiState.update { s ->
                        if (s.isAppCheckError) s.copy(appCheckProbeDetail = detail) else s
                    }
                }
        }.onFailure { err ->
            _uiState.update { s ->
                if (s.isAppCheckError) {
                    s.copy(appCheckProbeDetail = "Probe error: ${err.javaClass.simpleName}: ${err.message.orEmpty().take(100)}")
                } else {
                    s
                }
            }
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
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

    private fun formatAiError(e: Exception, preferredLanguage: AppLanguage): String {
        val rawDetail = rawErrorDetail(e)
        val lower = rawDetail.lowercase()
        val isAmharic = preferredLanguage == AppLanguage.AMHARIC

        return when {
            isAppCheckFailure(e) -> {
                val prefix = if (isAmharic) {
                    "የFirebase AI Logic / App Check ፈቃድ አልተረጋገጠም። እባክዎ የFirebase AI ማዋቀርን ያረጋግጡ።"
                } else {
                    "Firebase AI Logic / App Check attestation failed. Please verify Firebase AI setup."
                }
                val diag = com.example.appCheckDiagnostic
                "$prefix\n($rawDetail [$diag])"
            }
            "unable to resolve host" in lower || "failed to connect" in lower || "unknownhost" in lower || "network" in lower -> {
                val prefix = if (isAmharic) {
                    "የኢንተርኔት ግንኙነት የለም። እባክዎ ግንኙነትዎን ያረጋግጡና እንደገና ይሞክሩ።"
                } else {
                    "No internet connection. Please check your network and try again."
                }
                "$prefix\n($rawDetail)"
            }
            e is QuotaExceededException || Regex("\\b429\\b").containsMatchIn(lower) || "quota" in lower || "resource exhausted" in lower -> {
                val prefix = if (isAmharic) {
                    "አገልግሎቱ በአሁኑ ጊዜ በብዛት እየተጠቀመ ነው። እባክዎ ከጥቂት ጊዜ በኋላ እንደገና ይሞክሩ።"
                } else {
                    "Service quota or rate limit reached. Please try again shortly."
                }
                "$prefix\n($rawDetail)"
            }
            else -> rawDetail
        }
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun sendMessage(
        rawText: String,
        preferredLanguage: AppLanguage,
        appendUserMessage: Boolean = true
    ) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty() || _uiState.value.isLoading) return

        val assistantMsgId = nextId()
        val languageHint = when (preferredLanguage) {
            AppLanguage.AMHARIC -> " [Reply in Amharic unless the user writes in another language]"
            AppLanguage.ARABIC -> " [Reply in Arabic unless the user writes in another language]"
            AppLanguage.OROMIC -> " [Reply in Afaan Oromoo unless the user writes in another language]"
            AppLanguage.ENGLISH -> ""
        }
        val promptForModel = if (conversationHistory.isEmpty() && languageHint.isNotEmpty()) {
            "$trimmed$languageHint"
        } else {
            trimmed
        }

        _uiState.update { state ->
            val updatedMessages = if (appendUserMessage) {
                state.messages + MuslimAiMessage(id = nextId(), isUser = true, text = trimmed)
            } else {
                state.messages
            }
            state.copy(
                messages = updatedMessages,
                isLoading = true,
                errorMessage = null,
                isAppCheckError = false,
                appCheckProbeDetail = null,
                lastFailedPrompt = null
            )
        }

        viewModelScope.launch {
            var assistantAdded = false
            try {
                val replyText = runWithFallback { model ->
                    val streamFlow = if (conversationHistory.isEmpty()) {
                        model.generateContentStream(promptForModel)
                    } else {
                        model.startChat(history = conversationHistory.toList())
                            .sendMessageStream(promptForModel)
                    }
                    val buffer = StringBuilder()
                    streamFlow.collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            val snapshot = buffer.toString()
                            if (!assistantAdded) {
                                assistantAdded = true
                                _uiState.update { s ->
                                    s.copy(
                                        messages = s.messages + MuslimAiMessage(
                                            id = assistantMsgId,
                                            isUser = false,
                                            text = snapshot,
                                            isStreaming = true
                                        )
                                    )
                                }
                            } else {
                                _uiState.update { s ->
                                    s.copy(
                                        messages = s.messages.map { m ->
                                            if (m.id == assistantMsgId) m.copy(text = snapshot, isStreaming = true) else m
                                        }
                                    )
                                }
                            }
                        }
                    }
                    buffer.toString()
                }

                if (replyText.isNotBlank()) {
                    conversationHistory.add(content("user") { text(promptForModel) })
                    conversationHistory.add(content("model") { text(replyText) })
                    _uiState.update { s ->
                        val updated = if (assistantAdded) {
                            s.messages.map { m ->
                                if (m.id == assistantMsgId) m.copy(text = replyText, isStreaming = false) else m
                            }
                        } else {
                            s.messages + MuslimAiMessage(
                                id = assistantMsgId,
                                isUser = false,
                                text = replyText,
                                isStreaming = false
                            )
                        }
                        s.copy(
                            messages = updated,
                            isLoading = false,
                            errorMessage = null,
                            isAppCheckError = false,
                            appCheckProbeDetail = null
                        )
                    }
                } else {
                    _uiState.update { s ->
                        s.copy(
                            messages = s.messages.filterNot { it.id == assistantMsgId },
                            isLoading = false,
                            errorMessage = if (preferredLanguage == AppLanguage.AMHARIC) {
                                "ባዶ መልስ ተመልሷል። እባክዎ እንደገና ይሞክሩ።"
                            } else {
                                "Empty response received. Please try again."
                            },
                            lastFailedPrompt = trimmed
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Muslim AI request timed out after fallback", e)
                _uiState.update { s ->
                    s.copy(
                        messages = s.messages.filterNot { it.id == assistantMsgId },
                        isLoading = false,
                        errorMessage = if (preferredLanguage == AppLanguage.AMHARIC) {
                            "ጥያቄው ጊዜው አልፏል። እባክዎ ኢንተርኔትዎን ያረጋግጡና እንደገና ይሞክሩ።"
                        } else {
                            "Request timed out. Please check your connection and try again."
                        },
                        lastFailedPrompt = trimmed
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Muslim AI generation failed", e)
                val appCheckError = isAppCheckFailure(e)
                _uiState.update { s ->
                    s.copy(
                        messages = s.messages.filterNot { it.id == assistantMsgId },
                        isLoading = false,
                        errorMessage = formatAiError(e, preferredLanguage),
                        isAppCheckError = appCheckError,
                        appCheckProbeDetail = if (appCheckError) "Checking token status..." else null,
                        lastFailedPrompt = trimmed
                    )
                }
                if (appCheckError) {
                    probeAppCheckToken()
                }
            }
        }
    }

    fun retryLastFailed(preferredLanguage: AppLanguage) {
        val retryPrompt = _uiState.value.lastFailedPrompt ?: return
        _uiState.update { s ->
            s.copy(
                errorMessage = null,
                isAppCheckError = false,
                appCheckProbeDetail = null,
                lastFailedPrompt = null
            )
        }
        sendMessage(retryPrompt, preferredLanguage, appendUserMessage = false)
    }

    fun clearConversation() {
        conversationHistory.clear()
        _uiState.value = MuslimAiUiState()
    }
}
