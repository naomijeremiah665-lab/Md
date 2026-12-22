package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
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

private const val TAG = "JarvisViewModel"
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

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val sender: MessageSender,
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

enum class MessageSender {
    USER, JARVIS
}

sealed interface JarvisUiState {
    data object Idle : JarvisUiState
    data object Loading : JarvisUiState
    data class Streaming(val text: String) : JarvisUiState
    data class Success(val text: String) : JarvisUiState
    data class Error(val message: String) : JarvisUiState
}

class JarvisViewModel : ViewModel() {

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val imageModel by lazy {
        Firebase.ai.generativeModel("gemini-nano-banana-2.1")
    }

    private val _messages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                sender = MessageSender.JARVIS,
                text = "Greetings, Sir. I am J.A.R.V.I.S., your advanced AI tactical interface. All core systems are online and fully operational. How may I assist you?"
            )
        )
    )
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _uiState = MutableStateFlow<JarvisUiState>(JarvisUiState.Idle)
    val uiState: StateFlow<JarvisUiState> = _uiState.asStateFlow()

    private val _hologramResult = MutableStateFlow<String?>(null)
    val hologramResult: StateFlow<String?> = _hologramResult.asStateFlow()

    private val _systemStatus = MutableStateFlow(
        SystemStatus(
            cpuLoad = "14.2%",
            coreTemp = "36.8°C",
            arcReactorOutput = "98.4%",
            defenseGrid = "ACTIVE",
            networkPing = "12ms"
        )
    )
    val systemStatus: StateFlow<SystemStatus> = _systemStatus.asStateFlow()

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
            Log.w(TAG, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun sendMessage(prompt: String) {
        if (prompt.isBlank()) return

        val userMsg = ChatMessage(sender = MessageSender.USER, text = prompt)
        _messages.value = _messages.value + userMsg

        viewModelScope.launch {
            _uiState.value = JarvisUiState.Loading
            try {
                val fullText = runWithFallback { model ->
                    val accumulated = StringBuilder()
                    val chatHistory = _messages.value.dropLast(1).map { msg ->
                        content(if (msg.sender == MessageSender.USER) "user" else "model") {
                            text(msg.text)
                        }
                    }
                    val chat = model.startChat(history = chatHistory)
                    chat.sendMessageStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            _uiState.value = JarvisUiState.Streaming(accumulated.toString())
                        }
                    }
                    accumulated.toString()
                }

                if (fullText.isNotBlank()) {
                    _uiState.value = JarvisUiState.Success(fullText)
                    _messages.value = _messages.value + ChatMessage(sender = MessageSender.JARVIS, text = fullText)
                } else {
                    val err = "Systems returned empty response stream."
                    _uiState.value = JarvisUiState.Error(err)
                    _messages.value = _messages.value + ChatMessage(sender = MessageSender.JARVIS, text = "Warning: $err")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat generation timed out", e)
                val err = "Request timed out. Arc reactor network latency detected."
                _uiState.value = JarvisUiState.Error(err)
                _messages.value = _messages.value + ChatMessage(sender = MessageSender.JARVIS, text = err)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat generation failed", e)
                val err = e.localizedMessage ?: "Unknown transmission error."
                _uiState.value = JarvisUiState.Error(err)
                _messages.value = _messages.value + ChatMessage(sender = MessageSender.JARVIS, text = "Protocol Error: $err")
            }
        }
    }

    fun generateHologramBlueprint(blueprintPrompt: String) {
        if (blueprintPrompt.isBlank()) return
        viewModelScope.launch {
            _uiState.value = JarvisUiState.Loading
            try {
                val response = withTimeout(30_000L) {
                    imageModel.generateContent("Create a detailed futuristic sci-fi technical HUD blueprint image description and tactical analysis for: $blueprintPrompt")
                }
                val text = response.text ?: "Hologram generated successfully."
                _hologramResult.value = text
                _uiState.value = JarvisUiState.Success(text)
                _messages.value = _messages.value + ChatMessage(
                    sender = MessageSender.JARVIS,
                    text = "Hologram blueprint compiled for: '$blueprintPrompt'\n\nAnalysis:\n$text"
                )
            } catch (e: Exception) {
                Log.e(TAG, "Hologram generation failed", e)
                _uiState.value = JarvisUiState.Error(e.localizedMessage ?: "Hologram failure")
            }
        }
    }
}

data class SystemStatus(
    val cpuLoad: String,
    val coreTemp: String,
    val arcReactorOutput: String,
    val defenseGrid: String,
    val networkPing: String
)
