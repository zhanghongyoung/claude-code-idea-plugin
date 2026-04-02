package com.yourname.claude.ui

import com.intellij.ide.ui.laf.darcula.DarculaUIUtil
import com.intellij.openapi.Disposable
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.SimpleToolWindowPanel
import com.intellij.ui.JBColor
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.components.JBTextArea
import com.intellij.util.ui.JBUI
import com.yourname.claude.api.ClaudeService
import com.yourname.claude.command.CommandProcessor
import com.yourname.claude.config.ChatHistoryService
import com.yourname.claude.context.ContextManager
import java.awt.BorderLayout
import java.awt.Dimension
import java.awt.Font
import java.awt.event.KeyAdapter
import java.awt.event.KeyEvent
import javax.swing.*
import javax.swing.border.EmptyBorder

/**
 * Main panel for Claude chat tool window.
 */
class ClaudeToolWindowPanel(private val project: Project) : SimpleToolWindowPanel(true, true), Disposable {

    private val claudeService = ClaudeService.getInstance()
    private val contextManager = ContextManager.getInstance()
    private val commandProcessor = CommandProcessor(project)

    private val chatPanel = JPanel().apply {
        layout = BoxLayout(this, BoxLayout.Y_AXIS)
        border = EmptyBorder(JBUI.insets(8))
        background = JBColor.background()
    }
    private val scrollPane = JBScrollPane(chatPanel).apply {
        verticalScrollBar.unitIncrement = 16
        border = null
    }
    private val inputArea = JBTextArea().apply {
        lineWrap = true
        wrapStyleWord = true
        font = Font(Font.MONOSPACED, Font.PLAIN, 12)
        border = JBUI.Borders.compound(
            JBUI.Borders.customLine(JBColor.border(), 1),
            JBUI.Borders.empty(8)
        )
        preferredSize = Dimension(100, 60)
        minimumSize = Dimension(100, 60)
        maximumSize = Dimension(Int.MAX_VALUE, 120)
    }
    private val sendButton = JButton("Send").apply {
        font = JBUI.Fonts.label().deriveFont(Font.BOLD)
        addActionListener { sendMessage() }
    }
    private val inputPanel = JPanel(BorderLayout()).apply {
        border = EmptyBorder(JBUI.insets(8, 0, 0, 0))
        add(inputArea, BorderLayout.CENTER)
        add(sendButton, BorderLayout.EAST)
    }

    private var currentResponsePanel: MessageBubblePanel? = null
    private var currentResponseText = StringBuilder()
    private val messageHistory = mutableListOf<Pair<String, String>>()

    init {
        layout = BorderLayout()
        add(scrollPane, BorderLayout.CENTER)
        add(inputPanel, BorderLayout.SOUTH)

        inputArea.addKeyListener(object : KeyAdapter() {
            override fun keyPressed(e: KeyEvent) {
                if (e.keyCode == KeyEvent.VK_ENTER && e.isControlDown) {
                    sendMessage()
                    e.consume()
                }
            }
        })

        loadHistory()
    }

    private fun sendMessage() {
        val text = inputArea.text.trim()
        if (text.isEmpty()) return

        // Process commands
        if (text.startsWith("/")) {
            val result = commandProcessor.process(text)
            addMessage("user", text)
            addMessage("assistant", result)
            inputArea.text = ""
            return
        }

        // Normal chat
        addMessage("user", text)
        inputArea.text = ""

        // Build prompt with context
        val context = contextManager.collectContext(project)
        val prompt = if (context.isNotEmpty()) "$context\n\n$text" else text

        // Create assistant message panel
        val assistantPanel = MessageBubblePanel("assistant", "")
        chatPanel.add(assistantPanel)
        chatPanel.revalidate()
        chatPanel.repaint()
        scrollToBottom()

        currentResponsePanel = assistantPanel
        currentResponseText.clear()

        claudeService.streamRequest(
            prompt = prompt,
            onChunk = { chunk ->
                currentResponseText.append(chunk)
                assistantPanel.updateText(currentResponseText.toString())
                scrollToBottom()
            },
            onComplete = { error ->
                if (error != null) {
                    assistantPanel.appendText("\n\n[Error: ${error.message}]")
                }
                currentResponsePanel = null
                saveHistory()
            }
        )
    }

    fun addMessage(role: String, text: String) {
        val panel = MessageBubblePanel(role, text)
        chatPanel.add(panel)
        chatPanel.revalidate()
        chatPanel.repaint()
        scrollToBottom()
        messageHistory.add(Pair(role, text))
        saveHistory()
    }

    private fun scrollToBottom() {
        SwingUtilities.invokeLater {
            val viewport = scrollPane.viewport
            viewport.viewPosition = java.awt.Point(0, chatPanel.height - viewport.height)
        }
    }

    private fun saveHistory() {
        val service = ChatHistoryService.getInstance()
        service.saveHistory(messageHistory)
    }

    private fun loadHistory() {
        val service = ChatHistoryService.getInstance()
        val loaded = service.loadHistory()
        messageHistory.clear()
        messageHistory.addAll(loaded)
        // Recreate UI panels for each message
        for ((role, text) in loaded) {
            val panel = MessageBubblePanel(role, text)
            chatPanel.add(panel)
        }
        chatPanel.revalidate()
        chatPanel.repaint()
    }

    override fun dispose() {
        // Cleanup resources if needed
    }

    fun setInputText(text: String) {
        inputArea.text = text
    }
}