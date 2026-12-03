package com.lbh.studiotodo

import com.intellij.icons.AllIcons
import com.intellij.openapi.components.service
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.BadgeIcon
import com.intellij.ui.content.ContentFactory
import com.intellij.util.ui.JBUI
import javax.swing.event.TableModelListener

class TodoToolWindowFactory : ToolWindowFactory, DumbAware {
    private val normalIcon = AllIcons.Toolwindows.ToolWindowTodo
    private val reminderIcon = BadgeIcon(normalIcon, JBUI.CurrentTheme.IconBadge.INFORMATION)

    override fun init(toolWindow: ToolWindow) {
        // IDE 会延迟创建面板，项目打开时要先用已保存的待办更新侧边栏。
        val model = toolWindow.project.service<TodoTableModel>()
        val listener = TableModelListener { updateIcon(toolWindow, model) }
        model.addTableModelListener(listener)
        Disposer.register(toolWindow.disposable) { model.removeTableModelListener(listener) }
        updateIcon(toolWindow, model)
    }

    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val panel = TodoPanel(project, project.service<TodoTableModel>())
        val content = ContentFactory.getInstance().createContent(panel, "", false)
        content.setDisposer(panel)
        content.setPreferredFocusableComponent(panel.titleField)
        toolWindow.contentManager.addContent(content)
    }

    private fun updateIcon(toolWindow: ToolWindow, model: TodoTableModel) {
        toolWindow.setIcon(if (model.pendingCount > 0) reminderIcon else normalIcon)
    }
}
