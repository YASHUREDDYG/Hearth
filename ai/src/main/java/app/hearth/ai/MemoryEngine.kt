package app.hearth.ai

import android.content.Context
import app.hearth.core.model.AiChatMessage
import app.hearth.core.model.AiRole
import org.json.JSONArray
import org.json.JSONObject

class MemoryEngine(context: Context) {
    private val preferences = runCatching { context.getSharedPreferences("hearth_ai_memory", Context.MODE_PRIVATE) }.getOrNull()

    fun load(limit: Int = 40): List<AiChatMessage> = runCatching {
        val array = JSONArray(preferences?.getString(KEY_MESSAGES, "[]") ?: "[]")
        (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val role = when (item.optString("role")) {
                "user" -> AiRole.USER
                "assistant" -> AiRole.ASSISTANT
                "system" -> AiRole.SYSTEM
                else -> return@mapNotNull null
            }
            AiChatMessage(role = role, text = item.optString("text"))
        }.takeLast(limit)
    }.getOrDefault(emptyList())

    fun save(messages: List<AiChatMessage>) {
        val array = JSONArray()
        messages.takeLast(40).forEach { message ->
            array.put(JSONObject().put("role", message.role.name.lowercase()).put("text", message.text))
        }
        preferences?.edit()?.putString(KEY_MESSAGES, array.toString())?.apply()
    }

    fun clear() { preferences?.edit()?.remove(KEY_MESSAGES)?.apply() }

    private companion object { const val KEY_MESSAGES = "messages" }
}
