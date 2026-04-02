package com.yourname.claude.api

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.Service
import com.yourname.claude.config.ClaudeSettings

/**
 * Unified service for Claude communication.
 * Routes requests to either local CLI or remote API based on settings.
 */
@Service(Service.Level.APP)
class ClaudeService {

    private val settings = ClaudeSettings.getInstance()
    private val apiClient = ClaudeApiClient.getInstance()
    private val localClient = LocalClaudeClient.getInstance()

    /**
     * Send prompt and stream response.
     */
    fun streamRequest(
        prompt: String,
        onChunk: (String) -> Unit,
        onComplete: (Throwable?) -> Unit
    ) {
        if (settings.useLocalCli) {
            localClient.streamRequest(prompt, onChunk, onComplete)
        } else {
            apiClient.streamRequest(prompt, onChunk, onComplete)
        }
    }

    /**
     * Check if local CLI mode is configured and available.
     */
    fun isLocalCliAvailable(): Boolean {
        if (!settings.useLocalCli) return false
        // Try to detect CLI
        try {
            val path = localClient.detectCliPath()
            return path.isNotBlank()
        } catch (e: Exception) {
            return false
        }
    }

    companion object {
        fun getInstance(): ClaudeService {
            return ApplicationManager.getApplication().getService(ClaudeService::class.java)
        }
    }
}