package com.yourname.claude.ui

import com.intellij.icons.AllIcons
import com.intellij.openapi.editor.colors.EditorColorsManager
import com.intellij.openapi.editor.colors.EditorColorsScheme
import com.intellij.openapi.editor.ex.util.EditorUtil
import com.intellij.openapi.ui.Messages
import com.intellij.ui.JBColor
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPanel
import com.intellij.util.ui.JBUI
import com.yourname.claude.ui.diff.DiffRenderer
import java.awt.*
import java.awt.datatransfer.StringSelection
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import javax.swing.*
import javax.swing.border.EmptyBorder

/**
 * Panel for a single chat message bubble.
 */
class MessageBubblePanel(role: String, text: String) : JBPanel<MessageBubblePanel>() {

    private val contentPanel = JPanel(BorderLayout())
    private val textPane = JTextPane().apply {
        isEditable = false
        contentType = "text/html"
        background = JBColor.background()
        border = EmptyBorder(JBUI.insets(8))
        putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, true)
    }
    private val copyButton = JLabel(AllIcons.Actions.Copy).apply {
        cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        toolTipText = "Copy"
        border = EmptyBorder(JBUI.insets(4))
        isVisible = false
        addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                val clipboard = Toolkit.getDefaultToolkit().systemClipboard
                val selection = StringSelection(textPane.text)
                clipboard.setContents(selection, null)
                Messages.showInfoMessage("Copied to clipboard", "Copy")
            }
        })
    }
    private val diffRenderer = DiffRenderer()

    init {
        layout = BorderLayout()
        border = EmptyBorder(JBUI.insets(8, 0, 8, 0))
        background = JBColor.background()

        // Role indicator
        val roleLabel = JBLabel(if (role == "user") "You" else "Claude").apply {
            font = JBUI.Fonts.smallFont()
            foreground = JBColor.GRAY
            border = EmptyBorder(JBUI.insets(0, 0, 4, 0))
        }

        // Bubble panel
        val bubble = JPanel(BorderLayout()).apply {
            background = if (role == "user") USER_BUBBLE_COLOR else ASSISTANT_BUBBLE_COLOR
            border = JBUI.Borders.compound(
                JBUI.Borders.customLine(JBColor.border(), 1),
                JBUI.Borders.empty(12)
            )
        }

        // Parse text for code blocks and diffs
        val (parsedText, hasCode) = parseMessage(text)
        textPane.text = parsedText

        bubble.add(textPane, BorderLayout.CENTER)

        // Copy button for code blocks
        if (hasCode) {
            val buttonPanel = JPanel(FlowLayout(FlowLayout.RIGHT)).apply {
                background = bubble.background
                border = EmptyBorder(JBUI.insets(4, 0, 0, 0))
            }
            buttonPanel.add(copyButton)
            bubble.add(buttonPanel, BorderLayout.SOUTH)
            copyButton.isVisible = true
        }

        // Layout
        val alignment = if (role == "user") FlowLayout.RIGHT else FlowLayout.LEFT
        val wrapper = JPanel(FlowLayout(alignment)).apply {
            background = JBColor.background()
            add(bubble)
        }

        contentPanel.add(roleLabel, BorderLayout.NORTH)
        contentPanel.add(wrapper, BorderLayout.CENTER)
        contentPanel.background = JBColor.background()

        add(contentPanel, BorderLayout.CENTER)
        updateText(text)
    }

    fun updateText(newText: String) {
        val (parsedText, hasCode) = parseMessage(newText)
        textPane.text = parsedText
        copyButton.isVisible = hasCode
        revalidate()
        repaint()
    }

    fun appendText(additional: String) {
        val current = textPane.text
        updateText(current + additional)
    }

    private fun parseMessage(text: String): Pair<String, Boolean> {
        var hasCode = false
        val builder = StringBuilder()
        builder.append("<html><body style='font-family: monospace; font-size: 12pt; color: ${getForegroundHex()};'>")

        val lines = text.split("\n")
        var inCodeBlock = false
        var codeBlockContent = StringBuilder()
        var language = ""

        for (line in lines) {
            if (line.startsWith("```")) {
                if (inCodeBlock) {
                    // End code block
                    builder.append(renderCodeBlock(codeBlockContent.toString(), language))
                    codeBlockContent.clear()
                    inCodeBlock = false
                    hasCode = true
                } else {
                    // Start code block
                    inCodeBlock = true
                    language = line.substring(3).trim()
                }
                continue
            }
            if (inCodeBlock) {
                codeBlockContent.append(line).append("\n")
            } else {
                // Check for diff lines
                if (line.startsWith("+") || line.startsWith("-") || line.startsWith(" ")) {
                    builder.append(renderDiffLine(line))
                } else {
                    builder.append(escapeHtml(line)).append("<br/>")
                }
            }
        }
        if (inCodeBlock) {
            builder.append(renderCodeBlock(codeBlockContent.toString(), language))
            hasCode = true
        }
        builder.append("</body></html>")
        return Pair(builder.toString(), hasCode)
    }

    private fun escapeHtml(text: String): String {
        return text.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }

    private fun getForegroundHex(): String {
        val scheme = EditorColorsManager.getInstance().globalScheme
        val color = scheme.defaultForeground
        return String.format("#%02x%02x%02x", color.red, color.green, color.blue)
    }

    private fun renderCodeBlock(code: String, language: String): String {
        val escaped = escapeHtml(code)
        val bgColor = if (EditorColorsManager.getInstance().isDarkEditor) "#2b2b2b" else "#f5f5f5"
        return """
            <div style='background-color: $bgColor; border: 1px solid #ccc; padding: 8px; margin: 4px 0;'>
                <div style='color: #888; font-size: 10pt; margin-bottom: 4px;'>$language</div>
                <pre style='margin: 0; white-space: pre-wrap;'>$escaped</pre>
            </div>
        """.trimIndent()
    }

    private fun renderDiffLine(line: String): String {
        val color = when {
            line.startsWith("+") -> "#22863a"
            line.startsWith("-") -> "#cb2431"
            else -> getForegroundHex()
        }
        return "<span style='color: $color;'>${escapeHtml(line)}</span><br/>"
    }

    companion object {
        private val USER_BUBBLE_COLOR = JBColor(0xE3F2FD, 0x2D3E50)
        private val ASSISTANT_BUBBLE_COLOR = JBColor(0xF5F5F5, 0x3C3C3C)
    }
}