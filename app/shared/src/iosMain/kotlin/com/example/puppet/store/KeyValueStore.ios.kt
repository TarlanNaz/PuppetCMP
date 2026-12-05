package com.example.puppet.store

import androidx.compose.runtime.Composable
import platform.Foundation.NSUserDefaults

@Composable
internal actual fun rememberKeyValueStore(): KeyValueStore = UserDefaultsStore

private object UserDefaultsStore : KeyValueStore {
    override fun getString(key: String): String? =
        NSUserDefaults.standardUserDefaults.stringForKey("puppet-forge.$key")

    override fun putString(key: String, value: String) {
        NSUserDefaults.standardUserDefaults.setObject(value, forKey = "puppet-forge.$key")
    }
}
