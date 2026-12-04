package com.lbh.studiotodo

import com.intellij.icons.AllIcons
import com.intellij.openapi.components.service
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.content.ContentFactory
import com.lbh.studiotodo.TodoBundle.message
import javax.swing.event.TableModelListener

class TodoToolWindowFactory : ToolWindowFactory, DumbAware {
    private val normalIcon = AllIcons.Toolwindows.ToolWindowTodo
    private val countIcons = listOf(normalIcon) +
        (1..9).map { TodoCountIcon(normalIcon, it.toString()) } +
        TodoCountIcon(normalIcon, "9+")

    override fun init(toolWindow: ToolWindow) {
        // IDE 会延迟创建面板，项目打开时要先用已保存的待办更新侧边栏。
        val model = toolWindow.project.service<TodoTableModel>()
        toolWindow.setStripeShortTitleProvider { message("toolwindow.stripe.Todo_List") }
        val listener = TableModelListener { updateBadge(toolWindow, model.pendingCount) }
        model.addTableModelListener(listener)
        Disposer.register(toolWindow.disposable) { model.removeTableModelListener(listener) }
        updateBadge(toolWindow, model.pendingCount)
    }

    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val panel = TodoPanel(project, project.service<TodoTableModel>())
        val content = ContentFactory.getInstance().createContent(panel, "", false)
        content.setDisposer(panel)
        content.setPreferredFocusableComponent(panel.titleField)
        toolWindow.contentManager.addContent(content)
    }

    private fun updateBadge(toolWindow: ToolWindow, pendingCount: Int) {
        val title = message("toolwindow.stripe.Todo_List")
        // IDE 用侧边栏的完整标题生成悬停提示，因此角标折叠后仍能查到实际数量。
        toolWindow.setStripeTitle(message("toolwindow.pending", title, pendingCount))
        toolWindow.setIcon(countIcons[pendingCount.coerceAtMost(countIcons.lastIndex)])
    }
}
