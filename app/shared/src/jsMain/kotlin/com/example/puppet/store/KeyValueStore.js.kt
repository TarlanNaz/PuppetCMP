package com.example.puppet.store

import androidx.compose.runtime.Composable
import kotlinx.browser.localStorage

@Composable
internal actual fun rememberKeyValueStore(): KeyValueStore = LocalStorageStore

private object LocalStorageStore : KeyValueStore {
    override fun getString(key: String): String? = localStorage.getItem("puppet-forge.$key")

    override fun putString(key: String, value: String) {
        localStorage.setItem("puppet-forge.$key", value)
    }
}
