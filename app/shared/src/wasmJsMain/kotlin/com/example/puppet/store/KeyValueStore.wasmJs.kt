@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package com.example.puppet.store

import androidx.compose.runtime.Composable

@Composable
internal actual fun rememberKeyValueStore(): KeyValueStore = LocalStorageStore

private object LocalStorageStore : KeyValueStore {
    override fun getString(key: String): String? = getLocalString("puppet-forge.$key")

    override fun putString(key: String, value: String) {
        setLocalString("puppet-forge.$key", value)
    }
}

private fun getLocalString(key: String): String? = js("window.localStorage.getItem(key)")

private fun setLocalString(key: String, value: String) {
    js("window.localStorage.setItem(key, value)")
}
