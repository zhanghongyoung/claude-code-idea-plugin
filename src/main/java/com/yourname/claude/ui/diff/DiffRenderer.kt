package com.yourname.claude.ui.diff

import com.intellij.openapi.editor.colors.EditorColorsManager
import com.intellij.openapi.editor.colors.EditorColorsScheme
import com.intellij.ui.JBColor
import java.awt.*
import javax.swing.*

/**
 * Renders diff preview with green additions and red deletions.
 */
class DiffRenderer {

    fun renderDiff(diffText: String): JComponent {
        val panel = JPanel()
        panel.layout = BoxLayout(panel, BoxLayout.Y_AXIS)
        panel.background = JBColor.background()

        val lines = diffText.split("\n")
        for (line in lines) {
            val label = JLabel(line)
            label.font = Font(Font.MONOSPACED, Font.PLAIN, 12)
            label.foreground = when {
                line.startsWith("+") -> JBColor(0x22863a, 0x22863a)
                line.startsWith("-") -> JBColor(0xcb2431, 0xcb2431)
                else -> JBColor.foreground()
            }
            panel.add(label)
        }
        return panel
    }

    fun createInlineDiffPanel(oldCode: String, newCode: String): JPanel {
        val panel = JPanel(GridBagLayout())
        val gbc = GridBagConstraints()
        gbc.fill = GridBagConstraints.BOTH
        gbc.weightx = 0.5
        gbc.weighty = 1.0

        val oldScroll = JScrollPane(createTextArea(oldCode, false))
        val newScroll = JScrollPane(createTextArea(newCode, true))

        panel.add(oldScroll, gbc)
        gbc.gridx = 1
        panel.add(newScroll, gbc)

        return panel
    }

    private fun createTextArea(text: String, isNew: Boolean): JTextArea {
        return JTextArea(text).apply {
            font = Font(Font.MONOSPACED, Font.PLAIN, 12)
            isEditable = false
            background = if (isNew) JBColor(0xe6ffed, 0x0d3518) else JBColor(0xffebe9, 0x3c1a1a)
        }
    }
}