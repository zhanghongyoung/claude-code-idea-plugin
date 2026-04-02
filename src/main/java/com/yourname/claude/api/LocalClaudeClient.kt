package com.yourname.claude.api

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.Service
import com.intellij.openapi.diagnostic.Logger
import com.yourname.claude.config.ClaudeSettings
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

/**
 * Client for local Claude Code CLI (like VSCode extension).
 * Communicates with local claude-code executable via process.
 */
@Service(Service.Level.APP)
class LocalClaudeClient {

    private val logger = Logger.getInstance(LocalClaudeClient::class.java)
    private val settings = ClaudeSettings.getInstance()
    private val mapper: ObjectMapper = jacksonObjectMapper()

    /**
     * Send prompt to local Claude Code CLI with streaming response.
     */
    fun streamRequest(
        prompt: String,
        onChunk: (String) -> Unit,
        onComplete: (Throwable?) -> Unit
    ) {
        ApplicationManager.getApplication().executeOnPooledThread {
            try {
                val processBuilder = createProcessBuilder(prompt)
                val process = processBuilder.start()

                // Read output stream
                BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isBlank()) continue

                        try {
                            // Parse JSON stream response
                            val node = mapper.readValue<Map<String, Any>>(line)
                            when (node["type"] as? String) {
                                "content" -> {
                                    val content = node["content"] as? String
                                    if (content != null) {
                                        ApplicationManager.getApplication().invokeLater {
                                            onChunk(content)
                                        }
                                    }
                                }
                                "error" -> {
                                    val error = node["error"] as? String
                                    logger.warn("Claude CLI error: $error")
                                }
                                "done" -> {
                                    break
                                }
                            }
                        } catch (e: Exception) {
                            // If not JSON, treat as plain text
                            if (line.isNotBlank()) {
                                ApplicationManager.getApplication().invokeLater {
                                    onChunk("$line\n")
                                }
                            }
                        }
                    }
                }

                // Wait for process completion
                val exited = process.waitFor(settings.timeoutSeconds.toLong(), TimeUnit.SECONDS)
                if (exited) {
                    if (process.exitValue() == 0) {
                        ApplicationManager.getApplication().invokeLater { onComplete(null) }
                    } else {
                        // Read error stream for more details
                        val errorOutput = try {
                            BufferedReader(InputStreamReader(process.errorStream)).use { it.readText() }
                        } catch (e: Exception) {
                            "Exit code: ${process.exitValue()}"
                        }
                        ApplicationManager.getApplication().invokeLater {
                            onComplete(RuntimeException("Claude CLI failed: $errorOutput"))
                        }
                    }
                } else {
                    process.destroyForcibly()
                    ApplicationManager.getApplication().invokeLater {
                        onComplete(RuntimeException("Claude CLI timeout after ${settings.timeoutSeconds} seconds"))
                    }
                }
            } catch (e: Exception) {
                logger.error("Local Claude CLI error", e)
                ApplicationManager.getApplication().invokeLater { onComplete(e) }
            }
        }
    }

    /**
     * Create ProcessBuilder with proper environment for Claude Code CLI.
     */
    private fun createProcessBuilder(prompt: String): ProcessBuilder {
        val cliPath = detectCliPath()
        val isWindows = System.getProperty("os.name").lowercase().contains("win")

        val command = mutableListOf<String>()

        if (isWindows && cliPath.endsWith(".exe")) {
            // On Windows, set git-bash path if needed
            command.add(cliPath)
            command.add("--print")
            command.add("--output-format=stream-json")
            command.add(prompt)
        } else {
            // Unix-like systems
            command.add(cliPath)
            command.add("--print")
            command.add("--output-format=stream-json")
            command.add(prompt)
        }

        val processBuilder = ProcessBuilder(command)

        // Set environment variables
        val env = processBuilder.environment()

        // Set git-bash path for Windows if not already set
        if (isWindows && env["CLAUDE_CODE_GIT_BASH_PATH"] == null) {
            val gitBashPath = findGitBashPath()
            if (gitBashPath.isNotBlank()) {
                env["CLAUDE_CODE_GIT_BASH_PATH"] = gitBashPath
            }
        }

        // Set current directory to user home or project directory
        processBuilder.directory(java.io.File(System.getProperty("user.home")))

        // Redirect error stream to merge with output
        processBuilder.redirectErrorStream(true)

        return processBuilder
    }

    /**
     * Find git-bash path for Windows.
     */
    private fun findGitBashPath(): String {
        val commonPaths = listOf(
            "C:\\Program Files\\Git\\bin\\bash.exe",
            "C:\\Program Files (x86)\\Git\\bin\\bash.exe",
            "C:\\Users\\${System.getProperty("user.name")}\\AppData\\Local\\Programs\\Git\\bin\\bash.exe",
            "E:\\Git\\Git\\bin\\bash.exe",  // Found path
            System.getenv("CLAUDE_CODE_GIT_BASH_PATH") ?: ""
        )

        for (path in commonPaths) {
            if (path.isNotBlank() && java.io.File(path).exists()) {
                logger.info("Found git-bash at: $path")
                return path
            }
        }
        logger.warn("Git-bash not found, Claude Code may fail on Windows")
        return ""
    }

    /**
     * Detect Claude Code CLI path.
     * Priority:
     * 1. User configured path
     * 2. Common locations
     * 3. PATH environment
     */
    fun detectCliPath(): String {
        // First check user configuration
        if (settings.localCliPath.isNotBlank()) {
            return settings.localCliPath
        }

        // Common locations
        val commonPaths = listOf(
            "claude-code",
            "claude",
            "claude.exe",
            "C:\\Program Files\\Claude\\claude.exe",
            "C:\\Users\\${System.getProperty("user.name")}\\AppData\\Local\\Programs\\Claude\\claude.exe",
            "/usr/local/bin/claude-code",
            "/usr/bin/claude-code",
            "/opt/homebrew/bin/claude-code"
        )

        // Try to find in PATH
        for (path in commonPaths) {
            try {
                val process = ProcessBuilder(path, "--version").start()
                if (process.waitFor(2, TimeUnit.SECONDS)) {
                    if (process.exitValue() == 0) {
                        return path
                    }
                }
                process.destroy()
            } catch (e: Exception) {
                // Continue trying
            }
        }

        // Default fallback
        return "claude"
    }

    companion object {
        fun getInstance(): LocalClaudeClient {
            return ApplicationManager.getApplication().getService(LocalClaudeClient::class.java)
        }
    }
}