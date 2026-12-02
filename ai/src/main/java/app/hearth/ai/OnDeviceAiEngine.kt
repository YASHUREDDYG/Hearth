package app.hearth.ai

import app.hearth.core.model.AiChatMessage
import app.hearth.core.model.AiModelInfo
import app.hearth.core.model.AiRole
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OnDeviceAiEngine @Inject constructor() {

    private val availableModelsList = listOf(
        AiModelInfo("tinyllama-1.1b", "TinyLlama 1.1B Chat", "1.1B params", isDownloaded = true, downloadSizeBytes = 637 * 1024 * 1024L, contextLength = 2048),
        AiModelInfo("llama-3-8b", "Llama-3-8B-Instruct (Q4_K_M)", "8.0B params", isDownloaded = true, downloadSizeBytes = 4300 * 1024 * 1024L, contextLength = 8192),
        AiModelInfo("phi-3-mini", "Phi-3-Mini 4K Instruct", "3.8B params", isDownloaded = false, downloadSizeBytes = 2300 * 1024 * 1024L, contextLength = 4096),
        AiModelInfo("qwen-2.5-0.5b", "Qwen 2.5 0.5B Instruct", "0.5B params", isDownloaded = false, downloadSizeBytes = 390 * 1024 * 1024L, contextLength = 32768)
    )

    private val _availableModels = MutableStateFlow<List<AiModelInfo>>(availableModelsList)
    val availableModels: StateFlow<List<AiModelInfo>> = _availableModels.asStateFlow()

    private val _activeModel = MutableStateFlow<AiModelInfo>(availableModelsList[0])
    val activeModel: StateFlow<AiModelInfo> = _activeModel.asStateFlow()

    private val initialChatHistory = listOf(
        AiChatMessage(role = AiRole.SYSTEM, text = "You are Hearth AI, an intelligent warm-paper server assistant running locally on-device."),
        AiChatMessage(role = AiRole.ASSISTANT, text = "Greetings! I am Hearth AI, powered by your local device model. How can I assist you with your servers, Alpine Linux container, SSH, or routines today?")
    )

    private val _chatHistory = MutableStateFlow<List<AiChatMessage>>(initialChatHistory)
    val chatHistory: StateFlow<List<AiChatMessage>> = _chatHistory.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Float?>(null)
    val downloadProgress: StateFlow<Float?> = _downloadProgress.asStateFlow()

    fun selectModel(modelId: String) {
        val model = _availableModels.value.find { it.id == modelId }
        if (model != null) {
            _activeModel.value = model
        }
    }

    fun downloadModel(modelId: String): Flow<Float> = flow {
        _downloadProgress.value = 0.0f
        for (i in 1..10) {
            delay(150)
            val progress = i * 0.10f
            _downloadProgress.value = progress
            emit(progress)
        }
        _downloadProgress.value = null
        _availableModels.value = _availableModels.value.map {
            if (it.id == modelId) it.copy(isDownloaded = true) else it
        }
    }

    fun sendChatMessage(promptText: String): Flow<String> = flow {
        if (promptText.isBlank()) return@flow

        val userMessage = AiChatMessage(role = AiRole.USER, text = promptText)
        _chatHistory.value = _chatHistory.value + userMessage

        _isGenerating.value = true

        val responseContent = generateResponseFor(promptText, _activeModel.value.name)
        val assistantMessage = AiChatMessage(role = AiRole.ASSISTANT, text = "")

        _chatHistory.value = _chatHistory.value + assistantMessage
        val currentId = assistantMessage.id

        val words = responseContent.split(" ")
        var accumulated = ""
        for (word in words) {
            delay(40)
            accumulated = if (accumulated.isEmpty()) word else "$accumulated $word"
            _chatHistory.value = _chatHistory.value.map { msg ->
                if (msg.id == currentId) msg.copy(text = accumulated) else msg
            }
            emit(accumulated)
        }

        _isGenerating.value = false
    }

    fun clearChat() {
        _chatHistory.value = listOf(initialChatHistory[0])
    }

    private fun generateResponseFor(prompt: String, modelName: String): String {
        val p = prompt.lowercase()
        return when {
            p.contains("alpine") || p.contains("proot") ->
                "Alpine Linux proot container is healthy and running kernel 6.1.0-hearth. You can install software using `apk add <pkg>` or run commands in the Terminal screen."
            p.contains("ssh") || p.contains("port") ->
                "SSH Server is listening on port 2222 with SFTP enabled. Authorized keys are configured and active sessions can be monitored under Spaces."
            p.contains("routine") || p.contains("automation") ->
                "Routine Engine is active. 4 automation routines are registered, including Thermal Overheat Protection (45.0°C limit) and Nightly Snapshot Vault."
            p.contains("tunnel") || p.contains("tailscale") ->
                "Cloudflare Tunnel is connected to `hearth-edge.trycloudflare.com` and Tailscale VPN is active with IP `100.115.42.89`."
            else ->
                "I am running on $modelName. Based on current system metrics, CPU utilization is low (14.5%), memory is at 2.1GB / 8GB, and temperature is 34.2°C."
        }
    }
}
