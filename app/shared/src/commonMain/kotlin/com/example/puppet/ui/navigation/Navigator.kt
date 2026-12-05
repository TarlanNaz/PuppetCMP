package com.example.puppet.ui.navigation

import com.example.puppet.Screen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

interface NavigationHistory {
    val stack: List<Screen>
    fun push(stack: List<Screen>)
    fun back()
    fun observe(onChange: (List<Screen>) -> Unit): () -> Unit
}

class Navigator(private val history: NavigationHistory? = null) {
    private val _navStack = MutableStateFlow(history?.stack ?: listOf(Screen.List))
    val navStack = _navStack.asStateFlow()

    fun addToBackStack(screen: Screen) {
        val current = _navStack.value
        if (screen == current.last()) return
        val next = current.filterNot { it == screen } + screen
        history?.push(next)
        _navStack.value = next
    }

    fun back() {
        val current = _navStack.value
        if (current.size == 1) return
        if (history == null) {
            _navStack.value = current.dropLast(1)
        } else {
            history.back()
        }
    }

    fun observeHistory(): () -> Unit =
        history?.observe { _navStack.value = it } ?: {}
}
