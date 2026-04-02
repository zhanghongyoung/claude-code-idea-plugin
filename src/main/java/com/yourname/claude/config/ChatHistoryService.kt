package com.yourname.claude.config

import com.intellij.ide.util.PropertiesComponent
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.Service

/**
 * Saves and loads chat history across IDE restarts.
 */
@Service(Service.Level.APP)
class ChatHistoryService {

    companion object {
        private const val KEY_HISTORY = "claude.chat.history"
        private const val MAX_HISTORY = 50

        fun getInstance(): ChatHistoryService {
            return ApplicationManager.getApplication().getService(ChatHistoryService::class.java)
        }
    }

    fun saveHistory(messages: List<Pair<String, String>>) {
        val serialized = messages.joinToString("|||") { (role, content) ->
            "$role||$content"
        }
        PropertiesComponent.getInstance().setValue(KEY_HISTORY, serialized, "")
    }

    fun loadHistory(): List<Pair<String, String>> {
        val serialized = PropertiesComponent.getInstance().getValue(KEY_HISTORY)
        if (serialized.isNullOrBlank()) return emptyList()
        return serialized.split("|||").mapNotNull { part ->
            val sep = part.indexOf("||")
            if (sep <= 0) null
            else Pair(part.substring(0, sep), part.substring(sep + 2))
        }.take(MAX_HISTORY)
    }

    fun clearHistory() {
        PropertiesComponent.getInstance().setValue(KEY_HISTORY, null)
    }
}