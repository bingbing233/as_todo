package com.lbh.studiotodo

import com.intellij.DynamicBundle
import org.jetbrains.annotations.Nls
import org.jetbrains.annotations.PropertyKey

internal object TodoBundle {
    private const val BUNDLE = "messages.StudioTodoBundle"
    private val bundle = DynamicBundle(TodoBundle::class.java, BUNDLE)

    @Nls
    fun message(@PropertyKey(resourceBundle = BUNDLE) key: String, vararg params: Any): String =
        bundle.getMessage(key, *params)
}
