package com.example.puppet.store

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
internal actual fun rememberKeyValueStore(): KeyValueStore {
    val context = LocalContext.current.applicationContext
    return remember(context) {
        val preferences = context.getSharedPreferences("puppet-forge", Context.MODE_PRIVATE)
        object : KeyValueStore {
            override fun getString(key: String): String? = preferences.getString(key, null)
            override fun putString(key: String, value: String) {
                check(preferences.edit().putString(key, value).commit())
            }
        }
    }
}
