package com.example.puppet.data

import com.example.puppet.domain.PuppetModule
import com.example.puppet.store.KeyValueStore
import com.example.puppet.store.readJson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json

internal class FavoritesStore(private val store: KeyValueStore, private val json: Json) {
    private val saved = MutableStateFlow(store.readJson<List<PuppetModule>>(json, KEY).orEmpty())
    val modules = saved.asStateFlow()

    fun toggle(module: PuppetModule) {
        val current = saved.value
        val updated = if (current.any { it.slug == module.slug }) {
            current.filterNot { it.slug == module.slug }
        } else {
            current + module
        }
        store.putString(KEY, json.encodeToString(updated))
        saved.value = updated
    }

    private companion object {
        const val KEY = "favorites"
    }
}
