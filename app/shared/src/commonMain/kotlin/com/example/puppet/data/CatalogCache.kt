package com.example.puppet.data

import com.example.puppet.domain.ModulesPage
import com.example.puppet.domain.PuppetModule
import com.example.puppet.store.KeyValueStore
import com.example.puppet.store.readJson
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

internal class CatalogCache(private val store: KeyValueStore, private val json: Json) {
    private val lock = Mutex()
    private val snapshot by lazy { store.readJson<Snapshot>(json, KEY) ?: Snapshot() }

    suspend fun page(query: String, offset: Int): ModulesPage? = lock.withLock {
        val saved = snapshot.pages[pageKey(query, offset)]
        if (saved != null) return@withLock saved.copy(fromCache = true)
        if (query.isEmpty() || offset != 0 || snapshot.pages.isEmpty()) return@withLock null

        val matches = snapshot.pages.values.flatMap { it.items }.distinctBy { it.slug }.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.owner.contains(query, ignoreCase = true) ||
                it.slug.contains(query, ignoreCase = true)
        }
        ModulesPage(items = matches, nextOffset = null, fromCache = true)
    }

    suspend fun module(slug: String): PuppetModule? = lock.withLock {
        snapshot.details[slug] ?: snapshot.pages.values.toList().asReversed()
            .firstNotNullOfOrNull { page -> page.items.firstOrNull { it.slug == slug } }
    }

    suspend fun neighbours(slug: String): List<PuppetModule>? = lock.withLock {
        snapshot.neighbours[slug]
    }

    suspend fun savePage(query: String, offset: Int, page: ModulesPage) = lock.withLock {
        snapshot.pages.record(pageKey(query, offset), page, limit = 24, keep = pageKey("", 0))
        persist()
    }

    suspend fun saveModule(module: PuppetModule) = lock.withLock {
        snapshot.details.record(module.slug, module, limit = 80)
        persist()
    }

    suspend fun saveNeighbours(slug: String, modules: List<PuppetModule>) = lock.withLock {
        snapshot.neighbours.record(slug, modules, limit = 30)
        persist()
    }

    private fun persist() {
        // Успешный ответ остаётся доступен в памяти, если запись на диск недоступна.
        runCatching { store.putString(KEY, json.encodeToString(snapshot)) }
    }

    private fun pageKey(query: String, offset: Int): String = "$offset:$query"

    private fun <V> MutableMap<String, V>.record(key: String, value: V, limit: Int, keep: String? = null) {
        remove(key)
        put(key, value)
        if (size > limit) remove(keys.first { it != keep })
    }

    @Serializable
    private data class Snapshot(
        val pages: MutableMap<String, ModulesPage> = linkedMapOf(),
        val details: MutableMap<String, PuppetModule> = linkedMapOf(),
        val neighbours: MutableMap<String, List<PuppetModule>> = linkedMapOf(),
    )

    private companion object {
        const val KEY = "catalog"
    }
}
