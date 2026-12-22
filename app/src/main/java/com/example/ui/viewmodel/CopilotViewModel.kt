package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.ChhaonCopilotService
import com.example.data.ai.CopilotMode
import com.example.data.ai.GroundingSource
import com.example.domain.ReferenceCatalog
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.liveAudioConversationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val COPILOT_TAG = "CopilotVM"

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false,
    val sources: List<GroundingSource> = emptyList(),
    val searchQueries: List<String> = emptyList(),
    val modelLabel: String? = null
)

sealed interface CopilotState {
    data object Idle : CopilotState
    data object Loading : CopilotState
    data class Error(val message: String) : CopilotState
}

sealed interface VoiceUiState {
    data object Idle : VoiceUiState
    data object Connecting : VoiceUiState
    data class Active(
        val userTranscript: String = "",
        val assistantTranscript: String = "",
        val notice: String? = null
    ) : VoiceUiState
    data class Error(val message: String) : VoiceUiState
}

@OptIn(PublicPreviewAPI::class)
class CopilotViewModel(
    private val service: ChhaonCopilotService = ChhaonCopilotService()
) : ViewModel() {

    private val _messages = MutableStateFlow(
        listOf(
            ChatMessage(
                id = "welcome",
                isUser = false,
                text = "Namaste! I'm Chhaon Copilot, your environmental assistant. Switch between Quick, Balanced, and Deep modes, toggle live Web Search or Google Maps grounding for local nurseries and shade info, or tap the Voice button for a hands-free conversation."
            )
        )
    )
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _status = MutableStateFlow<CopilotState>(CopilotState.Idle)
    val status: StateFlow<CopilotState> = _status.asStateFlow()

    private val _selectedMode = MutableStateFlow(CopilotMode.STANDARD)
    val selectedMode: StateFlow<CopilotMode> = _selectedMode.asStateFlow()

    private val _useSearchGrounding = MutableStateFlow(true)
    val useSearchGrounding: StateFlow<Boolean> = _useSearchGrounding.asStateFlow()

    private val _useMapsGrounding = MutableStateFlow(false)
    val useMapsGrounding: StateFlow<Boolean> = _useMapsGrounding.asStateFlow()

    private val _voiceState = MutableStateFlow<VoiceUiState>(VoiceUiState.Idle)
    val voiceState: StateFlow<VoiceUiState> = _voiceState.asStateFlow()

    private val history = mutableListOf<Content>()
    private var liveSession: LiveSession? = null
    private var voiceJob: Job? = null
    private val userTranscriptBuffer = StringBuilder()
    private val modelTranscriptBuffer = StringBuilder()

    fun setMode(mode: CopilotMode) {
        _selectedMode.value = mode
    }

    fun toggleSearchGrounding() {
        _useSearchGrounding.value = !_useSearchGrounding.value
    }

    fun toggleMapsGrounding() {
        _useMapsGrounding.value = !_useMapsGrounding.value
    }

    fun enableMapsGrounding() {
        _useMapsGrounding.value = true
    }

    fun sendMessage(
        userPrompt: String,
        cityName: String = "Pune",
        countryCode: String = "IN",
        languageCode: String = "en"
    ) {
        val trimmed = userPrompt.trim()
        if (trimmed.isEmpty() || _status.value is CopilotState.Loading) return

        val cityLabel = "$cityName, $countryCode"
        val cityOption = ReferenceCatalog.findCity(cityName)
        val activeMode = _selectedMode.value
        val searchEnabled = _useSearchGrounding.value
        val mapsEnabled = _useMapsGrounding.value

        val userMsg = ChatMessage(
            id = "u_${System.currentTimeMillis()}",
            isUser = true,
            text = trimmed
        )
        val assistantId = "a_${System.currentTimeMillis()}"
        _messages.value = _messages.value + userMsg + ChatMessage(
            id = assistantId,
            isUser = false,
            text = "",
            isStreaming = true,
            modelLabel = activeMode.label
        )
        _status.value = CopilotState.Loading

        val contextualPrompt = if (history.isEmpty()) {
            "[Active location: $cityLabel]\n$trimmed"
        } else {
            trimmed
        }

        viewModelScope.launch {
            try {
                val reply = service.streamReply(
                    history = history.toList(),
                    userPrompt = contextualPrompt,
                    mode = activeMode,
                    useSearchGrounding = searchEnabled,
                    useMapsGrounding = mapsEnabled,
                    latitude = cityOption.latitude,
                    longitude = cityOption.longitude,
                    languageCode = languageCode,
                    onChunk = { accumulated, sources ->
                        _messages.value = _messages.value.map { msg ->
                            if (msg.id == assistantId) {
                                msg.copy(
                                    text = accumulated,
                                    isStreaming = true,
                                    sources = sources
                                )
                            } else msg
                        }
                    }
                )
                if (reply.text.isNotBlank()) {
                    history.add(content("user") { text(contextualPrompt) })
                    history.add(content("model") { text(reply.text) })
                    _messages.value = _messages.value.map { msg ->
                        if (msg.id == assistantId) {
                            msg.copy(
                                text = reply.text,
                                isStreaming = false,
                                sources = reply.sources,
                                searchQueries = reply.searchQueries,
                                modelLabel = activeMode.label
                            )
                        } else msg
                    }
                    _status.value = CopilotState.Idle
                } else {
                    _messages.value = _messages.value.filterNot { it.id == assistantId }
                    _status.value = CopilotState.Error("Copilot returned an empty response. Please try again.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(COPILOT_TAG, "Copilot timed out", e)
                _messages.value = _messages.value.filterNot { it.id == assistantId }
                _status.value = CopilotState.Error("Request timed out. Please check your connection and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(COPILOT_TAG, "Copilot error", e)
                _messages.value = _messages.value.filterNot { it.id == assistantId }
                _status.value = CopilotState.Error(e.localizedMessage ?: "Unable to reach Chhaon Copilot.")
            }
        }
    }

    fun startVoiceConversation(cityLabel: String, languageCode: String = "en") {
        if (_voiceState.value is VoiceUiState.Connecting || _voiceState.value is VoiceUiState.Active) {
            return
        }
        userTranscriptBuffer.clear()
        modelTranscriptBuffer.clear()
        _voiceState.value = VoiceUiState.Connecting

        voiceJob = viewModelScope.launch {
            try {
                val liveModel = service.createLiveVoiceModel(cityLabel, languageCode)
                val session = liveModel.connect()
                liveSession = session

                _voiceState.value = VoiceUiState.Active()
                val conversationConfig = liveAudioConversationConfig {
                    enableInterruptions = true
                    transcriptHandler = { inputTranscript, outputTranscript ->
                        val inText = inputTranscript?.text.orEmpty()
                        val outText = outputTranscript?.text.orEmpty()
                        if (inText.isNotBlank()) {
                            userTranscriptBuffer.append(inText)
                        }
                        if (outText.isNotBlank()) {
                            modelTranscriptBuffer.append(outText)
                        }
                        val current = _voiceState.value
                        if (current is VoiceUiState.Active) {
                            _voiceState.value = current.copy(
                                userTranscript = userTranscriptBuffer.toString().trim().takeLast(280),
                                assistantTranscript = modelTranscriptBuffer.toString().trim().takeLast(420)
                            )
                        }
                    }
                    goAwayHandler = { goAway ->
                        val current = _voiceState.value
                        if (current is VoiceUiState.Active) {
                            val seconds = goAway.timeLeft?.inWholeSeconds
                            val msg = if (seconds != null) {
                                "Session ending soon (${seconds}s left). Tap End to reconnect."
                            } else {
                                "Session ending soon. Tap End to reconnect."
                            }
                            _voiceState.value = current.copy(notice = msg)
                        }
                    }
                }
                session.startAudioConversation(conversationConfig)
            } catch (e: CancellationException) {
                throw e
            } catch (e: SecurityException) {
                Log.e(COPILOT_TAG, "Microphone permission denied", e)
                _voiceState.value = VoiceUiState.Error("Microphone permission is required for live voice conversations.")
                cleanupSession()
            } catch (e: Exception) {
                Log.e(COPILOT_TAG, "Live voice error", e)
                _voiceState.value = VoiceUiState.Error(
                    e.localizedMessage ?: "Could not start Gemini Live voice session. Please try again."
                )
                cleanupSession()
            }
        }
    }

    fun stopVoiceConversation(saveTranscriptToChat: Boolean = true) {
        val userSaved = userTranscriptBuffer.toString().trim()
        val modelSaved = modelTranscriptBuffer.toString().trim()
        voiceJob?.cancel()
        voiceJob = null
        viewModelScope.launch {
            cleanupSession()
        }
        if (saveTranscriptToChat && (userSaved.isNotBlank() || modelSaved.isNotBlank())) {
            val additions = buildList {
                if (userSaved.isNotBlank()) {
                    add(
                        ChatMessage(
                            id = "vu_${System.currentTimeMillis()}",
                            isUser = true,
                            text = userSaved,
                            modelLabel = "Voice"
                        )
                    )
                }
                if (modelSaved.isNotBlank()) {
                    add(
                        ChatMessage(
                            id = "va_${System.currentTimeMillis()}",
                            isUser = false,
                            text = modelSaved,
                            modelLabel = "Live Voice"
                        )
                    )
                }
            }
            _messages.value = _messages.value + additions
        }
        userTranscriptBuffer.clear()
        modelTranscriptBuffer.clear()
        _voiceState.value = VoiceUiState.Idle
    }

    fun dismissVoiceError() {
        if (_voiceState.value is VoiceUiState.Error) {
            _voiceState.value = VoiceUiState.Idle
        }
    }

    private suspend fun cleanupSession() {
        val session = liveSession
        liveSession = null
        if (session != null) {
            runCatching { session.stopAudioConversation() }
            runCatching { session.close() }
        }
    }

    fun clearError() {
        if (_status.value is CopilotState.Error) {
            _status.value = CopilotState.Idle
        }
    }

    fun resetConversation() {
        history.clear()
        _status.value = CopilotState.Idle
        _messages.value = listOf(
            ChatMessage(
                id = "welcome_${System.currentTimeMillis()}",
                isUser = false,
                text = "Conversation cleared. How can I help your community grow greener today?"
            )
        )
    }

    override fun onCleared() {
        voiceJob?.cancel()
        val session = liveSession
        liveSession = null
        if (session != null) {
            runCatching { session.stopAudioConversation() }
        }
        super.onCleared()
    }
}
