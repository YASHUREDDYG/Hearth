package app.hearth.ui.screens.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.hearth.ai.OnDeviceAiEngine
import app.hearth.core.model.AiChatMessage
import app.hearth.core.model.AiModelInfo
import app.hearth.core.model.AiRole
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AiViewModel @Inject constructor(
    private val aiEngine: OnDeviceAiEngine
) : ViewModel() {

    val activeModel: StateFlow<AiModelInfo> = aiEngine.activeModel
    val availableModels: StateFlow<List<AiModelInfo>> = aiEngine.availableModels

    private val _messages = MutableStateFlow<List<AiChatMessage>>(
        listOf(
            AiChatMessage(role = AiRole.SYSTEM, text = "You are Hearth AI, a warm paper server assistant."),
            AiChatMessage(role = AiRole.ASSISTANT, text = "Hello! I am Hearth AI, running on-device. How can I assist you with your Alpine container, SSH server, or automated routines today?")
        )
    )
    val messages: StateFlow<List<AiChatMessage>> = _messages.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    fun selectModel(modelId: String) {
        try {
            aiEngine.selectModel(modelId)
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun sendMessage(userText: String) {
        if (userText.isBlank()) return
        val trimmed = userText.trim()
        try {
            val current = _messages.value.toMutableList()
            current.add(AiChatMessage(role = AiRole.USER, text = trimmed))
            _messages.value = current
            _isGenerating.value = true
        } catch (e: Throwable) {
            e.printStackTrace()
        }

        viewModelScope.launch {
            try {
                aiEngine.sendChatMessage(trimmed).collect { response ->
                    val current = _messages.value.toMutableList()
                    val last = current.lastOrNull()
                    if (last != null && last.role == AiRole.ASSISTANT) {
                        current[current.lastIndex] = last.copy(text = response)
                    } else {
                        current.add(AiChatMessage(role = AiRole.ASSISTANT, text = response))
                    }
                    _messages.value = current
                }
            } catch (e: Throwable) {
                e.printStackTrace()
                try {
                    val current = _messages.value.toMutableList()
                    current.add(AiChatMessage(role = AiRole.ASSISTANT, text = "Error: ${e.localizedMessage ?: "Failed to generate AI response"}"))
                    _messages.value = current
                } catch (_: Throwable) {}
            } finally {
                _isGenerating.value = false
            }
        }
    }

    fun clearChat() {
        try {
            aiEngine.clearChat()
            _messages.value = listOf(
                AiChatMessage(role = AiRole.SYSTEM, text = "You are Hearth AI, a warm paper server assistant.")
            )
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }
}
