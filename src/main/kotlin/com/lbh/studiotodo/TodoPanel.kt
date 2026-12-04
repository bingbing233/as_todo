package com.lbh.studiotodo

import com.intellij.icons.AllIcons
import com.intellij.openapi.Disposable
import com.intellij.openapi.fileEditor.OpenFileDescriptor
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.ComboBox
import com.intellij.openapi.ui.Messages
import com.intellij.openapi.vfs.VirtualFileManager
import com.intellij.ui.DocumentAdapter
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.components.JBTextField
import com.intellij.ui.table.JBTable
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import com.lbh.studiotodo.TodoBundle.message
import com.lbh.studiotodo.TodoTableModel.Companion.COMPLETED_COLUMN
import com.lbh.studiotodo.TodoTableModel.Companion.TITLE_COLUMN
import java.awt.BorderLayout
import java.awt.Component
import java.awt.FlowLayout
import java.awt.font.TextAttribute
import javax.swing.DefaultCellEditor
import javax.swing.Icon
import javax.swing.JButton
import javax.swing.JPanel
import javax.swing.JTable
import javax.swing.ListSelectionModel
import javax.swing.RowFilter
import javax.swing.event.DocumentEvent
import javax.swing.event.TableModelListener
import javax.swing.table.DefaultTableCellRenderer
import javax.swing.table.DefaultTableModel
import javax.swing.table.TableRowSorter

internal class TodoPanel(
    private val project: Project,
    private val model: TodoTableModel,
) : JPanel(BorderLayout(0, JBUI.scale(8))), Disposable {
    val titleField = JBTextField().apply {
        emptyText.setText(message("todo.input.placeholder"))
    }
    private val pendingLabel = JBLabel()
    private val pendingCountListener = TableModelListener { updatePendingCount() }
    private val filterBox = ComboBox(TodoFilter.entries.toTypedArray())
    private val sorter = TableRowSorter(model).apply {
        setSortable(COMPLETED_COLUMN, false)
        setSortable(TITLE_COLUMN, false)
        sortsOnUpdates = true
    }
    private val table = createTable()
    private val addButton = JButton(message("todo.add"))
    private val moveUpButton = actionButton(AllIcons.Actions.MoveUp, message("todo.move.up"))
    private val moveDownButton = actionButton(AllIcons.Actions.MoveDown, message("todo.move.down"))
    private val deleteButton = actionButton(AllIcons.General.Delete, message("todo.delete"))
    private val openSourceButton = actionButton(AllIcons.Actions.EditSource, message("todo.open.source"))
    private val currentFilter: TodoFilter
        get() = filterBox.selectedItem as? TodoFilter ?: TodoFilter.ALL

    init {
        border = JBUI.Borders.empty(8)
        add(JPanel(BorderLayout(0, JBUI.scale(8))).apply {
            add(JPanel(BorderLayout(JBUI.scale(8), 0)).apply {
                add(titleField, BorderLayout.CENTER)
                add(addButton, BorderLayout.LINE_END)
            }, BorderLayout.NORTH)
            add(JPanel(BorderLayout(JBUI.scale(8), 0)).apply {
                add(pendingLabel, BorderLayout.LINE_START)
                add(filterBox, BorderLayout.LINE_END)
            }, BorderLayout.CENTER)
        }, BorderLayout.NORTH)
        add(JBScrollPane(table), BorderLayout.CENTER)
        add(JPanel(FlowLayout(FlowLayout.LEADING, JBUI.scale(4), 0)).apply {
            add(moveUpButton)
            add(moveDownButton)
            add(deleteButton)
            add(openSourceButton)
        }, BorderLayout.SOUTH)
        bindActions()
        addButton.isEnabled = false
        updatePendingCount()
        updateFilter()
    }

    override fun dispose() {
        model.removeTableModelListener(pendingCountListener)
        table.rowSorter = null
        table.model = DefaultTableModel()
    }

    private fun createTable(): JBTable = object : JBTable(model) {
        override fun createToolTip() = super.createToolTip().apply {
            putClientProperty("html.disable", true)
        }
    }.apply {
        tableHeader = null
        rowSorter = sorter
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION)
        setShowGrid(false)
        surrendersFocusOnKeystroke = true
        putClientProperty("terminateEditOnFocusLost", true)
        columnModel.getColumn(COMPLETED_COLUMN).apply {
            val width = JBUI.scale(32)
            minWidth = width
            maxWidth = width
            preferredWidth = width
        }
        columnModel.getColumn(TITLE_COLUMN).apply {
            cellRenderer = TodoTitleRenderer()
            cellEditor = TodoTitleEditor()
        }
    }

    private fun actionButton(icon: Icon, label: String) = JButton(icon).apply {
        toolTipText = label
        accessibleContext.accessibleName = label
        margin = JBUI.insets(2, 5)
    }

    private fun bindActions() {
        titleField.document.addDocumentListener(object : DocumentAdapter() {
            override fun textChanged(e: DocumentEvent) {
                addButton.isEnabled = titleField.text.isNotBlank()
            }
        })
        titleField.addActionListener { addTodo() }
        addButton.addActionListener { addTodo() }
        deleteButton.addActionListener { deleteSelected() }
        openSourceButton.addActionListener { openSelectedSource() }
        moveUpButton.addActionListener { moveSelected(-1) }
        moveDownButton.addActionListener { moveSelected(1) }
        filterBox.addActionListener { updateFilter() }
        table.selectionModel.addListSelectionListener { updateSelectionActions() }
        model.addTableModelListener(pendingCountListener)
    }

    private fun updatePendingCount() {
        pendingLabel.text = message("todo.pending.count", model.pendingCount)
    }

    private fun updateFilter() {
        val filter = currentFilter
        sorter.rowFilter = filter.completed?.let { completed ->
            object : RowFilter<TodoTableModel, Int>() {
                override fun include(entry: Entry<out TodoTableModel, out Int>): Boolean =
                    entry.getValue(COMPLETED_COLUMN) == completed
            }
        }
        table.emptyText.setText(filter.emptyMessage)
        updateSelectionActions()
    }

    private fun addTodo() {
        val title = titleField.text.trim()
        if (title.isEmpty()) {
            return
        }
        val row = model.addTodo(title)
        selectRow(table.convertRowIndexToView(row))
        titleField.text = ""
        titleField.requestFocusInWindow()
    }

    private fun deleteSelected() {
        val row = table.selectedRow
        if (row < 0) {
            return
        }
        val modelRow = table.convertRowIndexToModel(row)
        model.removeTodo(modelRow)
        selectRow(minOf(row, table.rowCount - 1))
    }

    private fun selectedSource(): TodoSource? {
        val row = table.selectedRow
        return if (row >= 0) model.sourceAt(table.convertRowIndexToModel(row)) else null
    }

    private fun openSelectedSource() {
        val source = selectedSource() ?: return
        val file = VirtualFileManager.getInstance().findFileByUrl(source.fileUrl)
        val descriptor = file?.let { OpenFileDescriptor(project, it, source.line, source.column) }
        if (descriptor == null || !descriptor.canNavigate()) {
            Messages.showInfoMessage(project, message("todo.open.source.unavailable"), message("todo.open.source"))
            return
        }
        descriptor.navigate(true)
    }

    private fun moveSelected(offset: Int) {
        if (currentFilter != TodoFilter.ALL) {
            return
        }
        val from = table.selectedRow
        val to = from + offset
        if (from >= 0 && to in 0 until table.rowCount) {
            model.moveTodo(from, to)
            selectRow(to)
        }
    }

    private fun selectRow(row: Int) {
        if (row >= 0) {
            table.setRowSelectionInterval(row, row)
            table.scrollRectToVisible(table.getCellRect(row, TITLE_COLUMN, true))
        }
        updateSelectionActions()
    }

    private fun updateSelectionActions() {
        val row = table.selectedRow
        val canReorder = currentFilter == TodoFilter.ALL
        deleteButton.isEnabled = row >= 0
        openSourceButton.isEnabled = selectedSource() != null
        moveUpButton.isEnabled = canReorder && row > 0
        moveDownButton.isEnabled = canReorder && row >= 0 && row < table.rowCount - 1
    }
}

private enum class TodoFilter(private val label: String, val completed: Boolean?, val emptyMessage: String) {
    ALL(message("todo.filter.all"), null, message("todo.empty.all")),
    PENDING(message("todo.filter.pending"), false, message("todo.empty.pending")),
    COMPLETED(message("todo.filter.completed"), true, message("todo.empty.completed"));

    override fun toString(): String = label
}

private class TodoTitleRenderer : DefaultTableCellRenderer() {
    init {
        putClientProperty("html.disable", true)
    }

    override fun getTableCellRendererComponent(
        table: JTable, value: Any?, isSelected: Boolean, hasFocus: Boolean, row: Int, column: Int,
    ): Component {
        // 渲染器会在各行之间复用，需要先恢复当前主题的默认文字颜色。
        foreground = null
        super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column)
        if (table.getValueAt(row, COMPLETED_COLUMN) == true) {
            font = table.font.deriveFont(mapOf(TextAttribute.STRIKETHROUGH to TextAttribute.STRIKETHROUGH_ON))
            if (!isSelected) {
                foreground = UIUtil.getInactiveTextColor()
            }
        }
        val cellWidth = table.columnModel.getColumn(column).width - table.columnModel.columnMargin
        toolTipText = text.takeIf { preferredSize.width > cellWidth }
        return this
    }
}

private class TodoTitleEditor(private val titleField: JBTextField = JBTextField()) : DefaultCellEditor(titleField) {
    override fun getTableCellEditorComponent(
        table: JTable, value: Any?, isSelected: Boolean, row: Int, column: Int,
    ): Component {
        titleField.putClientProperty("JComponent.outline", null)
        titleField.toolTipText = null
        return super.getTableCellEditorComponent(table, value, isSelected, row, column)
    }

    override fun stopCellEditing(): Boolean {
        if (titleField.text.isBlank()) {
            titleField.putClientProperty("JComponent.outline", "error")
            titleField.toolTipText = message("todo.title.required")
            return false
        }
        return super.stopCellEditing()
    }
}
