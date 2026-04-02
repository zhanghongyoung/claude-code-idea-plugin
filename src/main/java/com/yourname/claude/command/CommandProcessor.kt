package com.yourname.claude.command

import com.intellij.openapi.project.Project
import com.yourname.claude.context.ContextManager

/**
 * Processes slash commands like /focus, /review, /compact, etc.
 */
class CommandProcessor(private val project: Project) {

    private val contextManager = ContextManager.getInstance()

    fun process(command: String): String {
        val trimmed = command.trim()
        if (!trimmed.startsWith("/")) {
            return "Command must start with '/'"
        }

        val parts = trimmed.split("\\s+".toRegex())
        val cmd = parts[0].substring(1).lowercase()
        val args = parts.drop(1)

        return when (cmd) {
            "focus" -> handleFocus(args)
            "review" -> handleReview(args)
            "compact" -> handleCompact()
            "drop" -> handleDrop(args)
            "clear" -> handleClear()
            "undo" -> handleUndo()
            else -> "Unknown command: $cmd. Available: /focus, /review, /review --fix, /compact, /drop N, /clear, /undo"
        }
    }

    private fun handleFocus(args: List<String>): String {
        if (args.isEmpty()) {
            return "Usage: /focus <file_or_path>"
        }
        val target = args.joinToString(" ")
        // In real implementation, would focus on specific file or path
        return "Focused on: $target"
    }

    private fun handleReview(args: List<String>): String {
        val fix = args.contains("--fix")
        val context = contextManager.collectContext(project)
        if (context.isEmpty()) {
            return "No code context available. Please select some code or open files."
        }
        return if (fix) {
            "Reviewing code with auto-fix...\n$context"
        } else {
            "Reviewing code...\n$context"
        }
    }

    private fun handleCompact(): String {
        // Compact context by removing older messages
        contextManager.compactContext()
        return "Context compacted."
    }

    private fun handleDrop(args: List<String>): String {
        if (args.isEmpty()) {
            return "Usage: /drop <N>"
        }
        val n = args[0].toIntOrNull()
        if (n == null || n <= 0) {
            return "Invalid number: ${args[0]}"
        }
        // Drop last N messages from context
        contextManager.dropMessages(n)
        return "Dropped last $n messages."
    }

    private fun handleClear(): String {
        contextManager.clearContext()
        return "Context cleared."
    }

    private fun handleUndo(): String {
        // Undo last AI change (if any)
        return "Undo not implemented yet."
    }
}