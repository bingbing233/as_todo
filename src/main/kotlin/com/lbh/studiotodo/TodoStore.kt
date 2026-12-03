package com.lbh.studiotodo

import com.intellij.openapi.components.SerializablePersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.components.StoragePathMacros

data class TodoItem(
    @JvmField val title: String = "",
    @JvmField val completed: Boolean = false,
    @JvmField val source: TodoSource? = null,
)

data class TodoSource(
    @JvmField val fileUrl: String = "",
    @JvmField val line: Int = 0,
    @JvmField val column: Int = 0,
)

@Service(Service.Level.PROJECT)
@State(
    name = "StudioTodoList",
    storages = [Storage(StoragePathMacros.WORKSPACE_FILE)],
)
internal class TodoStore : SerializablePersistentStateComponent<TodoStore.TodoState>(TodoState()) {
    data class TodoState(@JvmField val items: List<TodoItem> = emptyList())

    val items: List<TodoItem>
        get() = state.items

    fun add(title: String, source: TodoSource?) {
        updateState { it.copy(items = it.items + TodoItem(title, source = source)) }
    }

    fun setCompleted(row: Int, completed: Boolean) {
        editItems { this[row] = this[row].copy(completed = completed) }
    }

    fun setTitle(row: Int, title: String) {
        editItems { this[row] = this[row].copy(title = title) }
    }

    fun remove(row: Int) {
        editItems { removeAt(row) }
    }

    fun move(from: Int, to: Int) {
        editItems { add(to, removeAt(from)) }
    }

    private fun editItems(edit: MutableList<TodoItem>.() -> Unit) {
        // IDE 保存状态时可能在后台读取，已发布的列表需要保持不变。
        updateState { it.copy(items = it.items.toMutableList().apply(edit)) }
    }
}
