package com.lbh.studiotodo

import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.lbh.studiotodo.TodoBundle.message
import javax.swing.table.AbstractTableModel

@Service(Service.Level.PROJECT)
internal class TodoTableModel(project: Project) : AbstractTableModel() {
    private val store = project.service<TodoStore>()

    val pendingCount: Int
        get() = store.items.count { !it.completed }

    override fun getRowCount(): Int = store.items.size

    override fun getColumnCount(): Int = 2

    override fun getColumnName(column: Int): String =
        if (column == COMPLETED_COLUMN) message("todo.column.completed") else message("todo.column.title")

    override fun getColumnClass(columnIndex: Int): Class<*> =
        if (columnIndex == COMPLETED_COLUMN) Boolean::class.javaObjectType else String::class.java

    override fun getValueAt(rowIndex: Int, columnIndex: Int): Any {
        val item = store.items[rowIndex]
        return if (columnIndex == COMPLETED_COLUMN) item.completed else item.title
    }

    override fun isCellEditable(rowIndex: Int, columnIndex: Int): Boolean = true

    override fun setValueAt(value: Any?, rowIndex: Int, columnIndex: Int) {
        val item = store.items.getOrNull(rowIndex) ?: return
        when (columnIndex) {
            COMPLETED_COLUMN -> {
                val completed = value as? Boolean ?: return
                if (completed != item.completed) {
                    store.setCompleted(rowIndex, completed)
                    fireTableRowsUpdated(rowIndex, rowIndex)
                }
            }
            TITLE_COLUMN -> {
                val title = (value as? String)?.trim().orEmpty()
                if (title.isNotEmpty() && title != item.title) {
                    store.setTitle(rowIndex, title)
                    fireTableCellUpdated(rowIndex, columnIndex)
                }
            }
        }
    }

    fun sourceAt(row: Int): TodoSource? = store.items.getOrNull(row)?.source

    fun addTodo(title: String, source: TodoSource? = null): Int {
        val index = getRowCount()
        store.add(title, source)
        fireTableRowsInserted(index, index)
        return index
    }

    fun removeTodo(row: Int) {
        store.remove(row)
        fireTableRowsDeleted(row, row)
    }

    fun moveTodo(from: Int, to: Int) {
        store.move(from, to)
        fireTableRowsUpdated(minOf(from, to), maxOf(from, to))
    }

    companion object {
        const val COMPLETED_COLUMN = 0
        const val TITLE_COLUMN = 1
    }
}
