package com.yourname.claude.config

import com.intellij.openapi.options.Configurable
import com.intellij.openapi.ui.ComboBox
import com.intellij.ui.components.JBPasswordField
import com.intellij.ui.components.JBTextField
import com.intellij.util.ui.FormBuilder
import javax.swing.JCheckBox
import javax.swing.JComponent
import javax.swing.JPanel
import com.intellij.openapi.ui.TextFieldWithBrowseButton

/**
 * Configurable UI for plugin settings in Settings > Tools > Claude Code.
 */
class ClaudeConfigurable : Configurable {

    private lateinit var apiKeyField: JBPasswordField
    private lateinit var baseUrlField: JBTextField
    private lateinit var modelCombo: ComboBox<String>
    private lateinit var timeoutField: JBTextField
    private lateinit var maxTokensField: JBTextField
    private lateinit var autoCollectCheckBox: JCheckBox
    private lateinit var useLocalCliCheckBox: JCheckBox
    private lateinit var localCliPathField: TextFieldWithBrowseButton

    private val settings = ClaudeSettings.getInstance()

    override fun createComponent(): JComponent {
        apiKeyField = JBPasswordField()
        apiKeyField.text = settings.apiKey
        apiKeyField.isEnabled = !settings.useLocalCli

        baseUrlField = JBTextField(settings.baseUrl, 30)
        baseUrlField.isEnabled = !settings.useLocalCli

        modelCombo = ComboBox(arrayOf("ark-code-latest", "kimi-k2.5", "deepseek-v3.2", "claude-3-opus", "claude-3-sonnet"))
        modelCombo.selectedItem = settings.model
        modelCombo.isEnabled = !settings.useLocalCli

        timeoutField = JBTextField(settings.timeoutSeconds.toString(), 10)
        maxTokensField = JBTextField(settings.maxTokens.toString(), 10)
        autoCollectCheckBox = JCheckBox("Automatically collect code context", settings.autoCollectContext)

        useLocalCliCheckBox = JCheckBox("Use local Claude Code CLI (like VSCode)", settings.useLocalCli)
        useLocalCliCheckBox.addActionListener {
            val enabled = !useLocalCliCheckBox.isSelected
            apiKeyField.isEnabled = enabled
            baseUrlField.isEnabled = enabled
            modelCombo.isEnabled = enabled
            localCliPathField.isEnabled = useLocalCliCheckBox.isSelected
        }

        localCliPathField = TextFieldWithBrowseButton().apply {
            text = settings.localCliPath
            addBrowseFolderListener(
                "Select Claude Code CLI",
                "Select the claude or claude-code executable",
                null,
                null
            )
            isEnabled = settings.useLocalCli
        }

        return FormBuilder.createFormBuilder()
            .addComponent(useLocalCliCheckBox)
            .addLabeledComponent("Local CLI Path:", localCliPathField)
            .addTooltip("Path to claude-code executable (e.g., claude.exe, claude-code)")
            .addSeparator()
            .addLabeledComponent("API Key:", apiKeyField)
            .addTooltip("Your Claude API key from console.anthropic.com (only for API mode)")
            .addLabeledComponent("Base URL:", baseUrlField)
            .addTooltip("API endpoint, e.g., https://api.anthropic.com (only for API mode)")
            .addLabeledComponent("Model:", modelCombo)
            .addTooltip("Select AI model (only for API mode)")
            .addLabeledComponent("Timeout (seconds):", timeoutField)
            .addLabeledComponent("Max Context Tokens:", maxTokensField)
            .addComponent(autoCollectCheckBox)
            .addComponentFillVertically(JPanel(), 0)
            .panel
    }

    override fun isModified(): Boolean {
        return String(apiKeyField.password) != settings.apiKey ||
                baseUrlField.text != settings.baseUrl ||
                modelCombo.selectedItem != settings.model ||
                timeoutField.text.toIntOrNull() != settings.timeoutSeconds ||
                maxTokensField.text.toIntOrNull() != settings.maxTokens ||
                autoCollectCheckBox.isSelected != settings.autoCollectContext ||
                useLocalCliCheckBox.isSelected != settings.useLocalCli ||
                localCliPathField.text != settings.localCliPath
    }

    override fun apply() {
        settings.apiKey = String(apiKeyField.password)
        settings.baseUrl = baseUrlField.text.trim()
        settings.model = modelCombo.selectedItem as String
        settings.timeoutSeconds = timeoutField.text.toIntOrNull() ?: 60
        settings.maxTokens = maxTokensField.text.toIntOrNull() ?: 8000
        settings.autoCollectContext = autoCollectCheckBox.isSelected
        settings.useLocalCli = useLocalCliCheckBox.isSelected
        settings.localCliPath = localCliPathField.text.trim()
    }

    override fun reset() {
        apiKeyField.text = settings.apiKey
        baseUrlField.text = settings.baseUrl
        modelCombo.selectedItem = settings.model
        timeoutField.text = settings.timeoutSeconds.toString()
        maxTokensField.text = settings.maxTokens.toString()
        autoCollectCheckBox.setSelected(settings.autoCollectContext)
        useLocalCliCheckBox.setSelected(settings.useLocalCli)
        localCliPathField.text = settings.localCliPath

        // Update enabled states
        val apiEnabled = !settings.useLocalCli
        apiKeyField.isEnabled = apiEnabled
        baseUrlField.isEnabled = apiEnabled
        modelCombo.isEnabled = apiEnabled
        localCliPathField.isEnabled = settings.useLocalCli
    }

    override fun getDisplayName(): String = "Claude Code"
}