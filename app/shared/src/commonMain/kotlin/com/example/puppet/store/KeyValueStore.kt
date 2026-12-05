package com.example.puppet.store

import androidx.compose.runtime.Composable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

internal interface KeyValueStore {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
}

@Composable
internal expect fun rememberKeyValueStore(): KeyValueStore

internal fun KeyValueStore.readString(key: String): String? =
    runCatching { getString(key) }.getOrNull()

internal inline fun <reified T> KeyValueStore.readJson(json: Json, key: String): T? {
    val value = readString(key) ?: return null
    return try {
        json.decodeFromString<T>(value)
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }
}
