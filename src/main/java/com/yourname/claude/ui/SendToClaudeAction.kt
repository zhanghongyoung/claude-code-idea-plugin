package com.yourname.claude.ui

import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindowManager
import com.yourname.claude.context.ContextManager

/**
 * Editor right-click action to send selected code to Claude.
 */
class SendToClaudeAction : AnAction() {

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val editor = e.getData(CommonDataKeys.EDITOR)
        val selection = editor?.selectionModel?.selectedText

        if (selection.isNullOrBlank()) {
            // No selection, maybe send current file
            val file = e.getData(CommonDataKeys.VIRTUAL_FILE)
            if (file != null) {
                val content = String(file.contentsToByteArray())
                sendToClaude(project, "File: ${file.name}\n\n$content")
            }
        } else {
            sendToClaude(project, selection)
        }
    }

    private fun sendToClaude(project: Project, text: String) {
        // Ensure tool window is open
        val toolWindow = ToolWindowManager.getInstance(project).getToolWindow("Claude")
        toolWindow?.show()

        // Get or create chat panel
        val contentManager = toolWindow?.contentManager ?: return
        val content = contentManager.contents.firstOrNull()
        val panel = content?.component as? ClaudeToolWindowPanel
        panel?.addMessage("user", text)
    }

    override fun update(e: AnActionEvent) {
        val project = e.project
        val editor = e.getData(CommonDataKeys.EDITOR)
        val file = e.getData(CommonDataKeys.VIRTUAL_FILE)
        e.presentation.isEnabled = project != null && (editor != null || file != null)
    }
}

