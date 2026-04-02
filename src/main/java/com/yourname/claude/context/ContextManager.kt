package com.yourname.claude.context

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.Service
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.PsiFile
import com.intellij.psi.PsiManager
import java.util.*

/**
 * Manages context (selected code, open files) and handles token truncation.
 */
@Service(Service.Level.APP)
class ContextManager {

    private val maxTokens = 8000 // Adjust as needed
    private val contextHistory = LinkedList<String>()

    fun collectContext(project: Project): String {
        val builder = StringBuilder()

        // 1. Currently selected code
        val selected = getSelectedCode(project)
        if (selected.isNotEmpty()) {
            builder.append("// Selected code:\n")
            builder.append(selected)
            builder.append("\n\n")
        }

        // 2. Currently open files (first few lines)
        val openFiles = getOpenFilesPreview(project)
        if (openFiles.isNotEmpty()) {
            builder.append("// Open files preview:\n")
            builder.append(openFiles)
            builder.append("\n\n")
        }

        // 3. Recent chat history (truncated)
        if (contextHistory.isNotEmpty()) {
            builder.append("// Previous conversation:\n")
            builder.append(contextHistory.joinToString("\n"))
            builder.append("\n\n")
        }

        val context = builder.toString().trim()
        return truncateToTokens(context)
    }

    fun addToHistory(role: String, content: String) {
        contextHistory.add("$role: $content")
        if (contextHistory.size > 20) {
            contextHistory.removeFirst()
        }
        truncateHistory()
    }

    fun compactContext() {
        // Keep only last 5 messages
        while (contextHistory.size > 5) {
            contextHistory.removeFirst()
        }
    }

    fun dropMessages(n: Int) {
        repeat(n.coerceAtMost(contextHistory.size)) {
            contextHistory.removeLastOrNull()
        }
    }

    fun clearContext() {
        contextHistory.clear()
    }

    private fun getSelectedCode(project: Project): String {
        val editor = FileEditorManager.getInstance(project).selectedTextEditor
        val selection = editor?.selectionModel?.selectedText
        return selection ?: ""
    }

    private fun getOpenFilesPreview(project: Project): String {
        val openFiles = FileEditorManager.getInstance(project).openFiles
        val builder = StringBuilder()
        for (file in openFiles.take(3)) {
            val content = getFilePreview(file, project)
            builder.append("// File: ${file.name}\n")
            builder.append(content)
            builder.append("\n---\n")
        }
        return builder.toString()
    }

    private fun getFilePreview(file: VirtualFile, project: Project): String {
        return try {
            val psiFile = PsiManager.getInstance(project).findFile(file)
            val text = psiFile?.text ?: String(file.contentsToByteArray())
            val lines = text.lines()
            if (lines.size > 50) {
                lines.take(50).joinToString("\n") + "\n// ... (truncated)"
            } else {
                text
            }
        } catch (e: Exception) {
            ""
        }
    }

    private fun truncateToTokens(text: String): String {
        // Simple token estimation: split by whitespace and punctuation
        val tokens = text.split("\\s+".toRegex()).size
        if (tokens <= maxTokens) return text

        // Truncate by characters (crude)
        val targetChars = (text.length * maxTokens / tokens).coerceAtLeast(1000)
        return text.take(targetChars) + "\n// ... (truncated due to token limit)"
    }

    private fun truncateHistory() {
        var totalTokens = contextHistory.sumOf { it.split("\\s+".toRegex()).size }
        while (totalTokens > maxTokens && contextHistory.isNotEmpty()) {
            val removed = contextHistory.removeFirst()
            totalTokens -= removed.split("\\s+".toRegex()).size
        }
    }

    companion object {
        fun getInstance(): ContextManager {
            return ApplicationManager.getApplication().getService(ContextManager::class.java)
        }
    }
}