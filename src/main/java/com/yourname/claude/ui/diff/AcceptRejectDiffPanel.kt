package com.yourname.claude.ui.diff

import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.editor.Document
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.Messages
import com.intellij.openapi.vfs.VirtualFile
import java.awt.FlowLayout
import javax.swing.JButton
import javax.swing.JPanel

/**
 * Panel with Accept/Reject buttons for a diff.
 */
class AcceptRejectDiffPanel(
    private val project: Project,
    private val file: VirtualFile?,
    private val oldText: String?,
    private val newText: String?
) : JPanel(FlowLayout(FlowLayout.RIGHT)) {

    init {
        val acceptButton = JButton("Accept").apply {
            addActionListener { acceptDiff() }
        }
        val rejectButton = JButton("Reject").apply {
            addActionListener { rejectDiff() }
        }
        add(acceptButton)
        add(rejectButton)
    }

    private fun acceptDiff() {
        if (file == null || newText == null) {
            Messages.showErrorDialog("No file or new text available.", "Accept Failed")
            return
        }
        WriteCommandAction.runWriteCommandAction(project) {
            val document = FileDocumentManager.getInstance().getDocument(file)
            document?.setText(newText)
        }
        Messages.showInfoMessage("Changes applied to ${file.name}", "Accepted")
    }

    private fun rejectDiff() {
        Messages.showInfoMessage("Diff rejected.", "Rejected")
        // Hide the diff panel?
        isVisible = false
    }
}