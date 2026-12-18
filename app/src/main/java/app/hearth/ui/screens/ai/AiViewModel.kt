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

    val networkEnabled = aiEngine.networkEnabled
    val webLookup = aiEngine.internetKnowledgeEnabled
    fun setWebLookup(enabled: Boolean) = aiEngine.setInternetKnowledge(enabled)

    val progress = aiEngine.downloadProgress.asStateFlow()
    val downloadError = aiEngine.downloadError.asStateFlow()
    private val _messages = MutableStateFlow(aiEngine.chatHistory.value)
    fun download() {
        viewModelScope.launch {
            try { aiEngine.downloadModel(activeModel.value.id).collect {} }
            catch (e: Exception) {
                _messages.value += AiChatMessage(role = AiRole.ASSISTANT, text = e.localizedMessage ?: "Download failed")
            }
        }
    }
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

    fun sendMessage(userText: String, confirmed: String? = null) {
        if (_isGenerating.value || userText.isBlank()) return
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
                aiEngine.sendChatMessage(trimmed, confirmed).collect { response ->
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
            _messages.value = emptyList()
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }
}
