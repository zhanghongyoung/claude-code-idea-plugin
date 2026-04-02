package com.yourname.claude.config

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.util.xmlb.XmlSerializerUtil

/**
 * Persistent settings for Claude Code plugin.
 */
@State(name = "ClaudeSettings", storages = [Storage("claude.xml")])
class ClaudeSettings : PersistentStateComponent<ClaudeSettings> {

    var apiKey: String = ""
    var baseUrl: String = "https://api.anthropic.com"
    var model: String = "ark-code-latest"
    var timeoutSeconds: Int = 60
    var maxTokens: Int = 8000
    var autoCollectContext: Boolean = true
    var useLocalCli: Boolean = true
    var localCliPath: String = ""

    override fun getState(): ClaudeSettings = this

    override fun loadState(state: ClaudeSettings) {
        XmlSerializerUtil.copyBean(state, this)
    }

    companion object {
        fun getInstance(): ClaudeSettings {
            return ApplicationManager.getApplication().getService(ClaudeSettings::class.java)
        }
    }
}