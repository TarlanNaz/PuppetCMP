package com.example.puppet

import com.example.puppet.ui.navigation.NavigationHistory

internal object BrowserHistory : NavigationHistory {
    override val stack: List<Screen>
        get() = decodeStack(BrowserRoutes.current())

    override fun push(stack: List<Screen>) {
        BrowserRoutes.push(stack.filterIsInstance<Screen.Detail>().joinToString("\n") { it.slug })
    }

    override fun back() {
        BrowserRoutes.back()
    }

    override fun observe(onChange: (List<Screen>) -> Unit): () -> Unit {
        BrowserRoutes.listen { onChange(decodeStack(it)) }
        return BrowserRoutes::stopListening
    }

    private fun decodeStack(encoded: String): List<Screen> =
        listOf(Screen.List) + encoded.lineSequence().filter { it.isNotEmpty() }.map { Screen.Detail(it) }
}

internal expect object BrowserRoutes {
    fun current(): String
    fun push(encoded: String)
    fun back()
    fun listen(onChange: (String) -> Unit)
    fun stopListening()
}
