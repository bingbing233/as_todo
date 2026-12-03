package com.lbh.studiotodo

import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.components.service
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.vfs.VirtualFile

class CreateTodoFromEditorAction : DumbAwareAction() {
    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.EDT

    override fun update(event: AnActionEvent) {
        val editor = event.getData(CommonDataKeys.EDITOR)
        val canCreateTodo = event.project != null &&
            editor != null &&
            sourceFile(editor) != null &&
            !editor.selectionModel.selectedText.isNullOrBlank()
        event.presentation.setEnabledAndVisible(canCreateTodo)
    }

    override fun actionPerformed(event: AnActionEvent) {
        val project = event.project ?: return
        val editor = event.getData(CommonDataKeys.EDITOR) ?: return
        val file = sourceFile(editor) ?: return
        val selection = editor.selectionModel
        val selectedText = selection.selectedText ?: return
        val title = selectedText.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(" ")
        if (title.isEmpty()) {
            return
        }

        val position = editor.offsetToLogicalPosition(selection.selectionStart)
        val source = TodoSource(file.url, position.line, position.column)
        project.service<TodoTableModel>().addTodo(title, source)
    }

    private fun sourceFile(editor: Editor): VirtualFile? =
        FileDocumentManager.getInstance().getFile(editor.document)
            ?.takeIf { it.isValid && it.isInLocalFileSystem }
}
