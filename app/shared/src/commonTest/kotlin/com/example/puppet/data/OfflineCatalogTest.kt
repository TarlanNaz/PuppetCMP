package com.example.puppet.data

import com.example.puppet.data.network.ForgeApi
import com.example.puppet.data.network.configureForgeClient
import com.example.puppet.store.KeyValueStore
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest

class OfflineCatalogTest {
    private val json = createForgeJson()
    private val store = TestKeyValueStore()

    @Test
    fun previouslyLoadedPagesAndFavoritesOpenAfterRestartWithoutNetwork() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val favorites = FavoritesStore(store, json)
        val online = repository(favorites, dispatcher) { offset ->
            val slug = if (offset == 0) "owner-first" else "owner-second"
            val next = if (offset == 0) "\"page-2\"" else "null"
            HttpStatusCode.OK to """
                {"pagination":{"offset":$offset,"limit":20,"next":$next,"total":2},
                 "results":[{"slug":"$slug","name":"module-$offset","downloads":100}]}
            """.trimIndent()
        }
        online.use {
            assertFalse(it.getModulesPage("", 0).fromCache)
            val secondPage = it.getModulesPage("", 20)
            favorites.toggle(secondPage.items.single())
        }

        val restoredFavorites = FavoritesStore(store, json)
        val offline = repository(restoredFavorites, dispatcher) {
            throw Error("Fail to fetch", IllegalStateException("Offline"))
        }
        offline.use {
            val first = it.getModulesPage("", 0)
            assertTrue(first.fromCache)
            assertEquals(20, first.nextOffset)
            assertEquals("owner-second", it.getModulesPage("", 20).items.single().slug)
            assertEquals("owner-second", it.getModulesPage("second", 0).items.single().slug)
        }

        // Избранное открывает карточки и после потери кэша каталога.
        store.putString("catalog", "broken json")
        val afterCacheLoss = repository(restoredFavorites, dispatcher) { error("Offline") }
        afterCacheLoss.use {
            assertEquals("owner-second", restoredFavorites.modules.value.single().slug)
            assertEquals("owner-second", it.getModule("owner-second")?.slug)
            assertFailsWith<IllegalStateException> { it.getModulesPage("", 0) }
        }
    }

    private fun repository(
        favorites: FavoritesStore,
        dispatcher: CoroutineDispatcher,
        response: (Int) -> Pair<HttpStatusCode, String>,
    ): ModuleRepositoryImpl {
        val engine = MockEngine { request ->
            val (status, body) = response(request.url.parameters["offset"]?.toInt() ?: 0)
            respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
        }
        return ModuleRepositoryImpl(
            api = ForgeApi(HttpClient(engine) { configureForgeClient(json) }, "https://forge.test"),
            parser = ForgeParser(json),
            catalog = CatalogCache(store, json),
            favorites = favorites,
            workDispatcher = dispatcher,
        )
    }
}

internal class TestKeyValueStore : KeyValueStore {
    private val entries = mutableMapOf<String, String>()

    override fun getString(key: String): String? = entries[key]

    override fun putString(key: String, value: String) {
        entries[key] = value
    }
}
