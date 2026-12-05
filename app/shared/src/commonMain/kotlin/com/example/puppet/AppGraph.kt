package com.example.puppet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.puppet.data.CatalogCache
import com.example.puppet.data.FavoritesStore
import com.example.puppet.data.createForgeJson
import com.example.puppet.data.createModuleRepository
import com.example.puppet.store.KeyValueStore
import com.example.puppet.store.readJson
import com.example.puppet.ui.navigation.NavigationHistory
import com.example.puppet.ui.navigation.Navigator
import com.example.puppet.ui.screens.detail.ModuleDetailViewModelFactory
import com.example.puppet.ui.screens.list.ModuleListViewModelFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

internal class AppGraph(
    private val store: KeyValueStore,
    history: NavigationHistory?,
) : ViewModel() {
    private val json = createForgeJson()
    private val favorites = FavoritesStore(store, json)
    private val repository = createModuleRepository(CatalogCache(store, json), favorites)
    private val settingsState = MutableStateFlow(store.readJson<AppSettings>(json, SETTINGS_KEY) ?: AppSettings())
    private val storageErrors = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val favoriteWrites = Mutex()
    private val settingsWrites = Mutex()

    val navigator = Navigator(history)
    val favoriteModules = favorites.modules
    val settings = settingsState.asStateFlow()
    val onStorageError = storageErrors.asSharedFlow()
    val listViewModelFactory = ModuleListViewModelFactory(navigator, repository)
    val detailViewModelFactory = ModuleDetailViewModelFactory(navigator, repository)

    init {
        addCloseable(repository)
    }

    fun toggleFavorite(slug: String) {
        viewModelScope.launch {
            favoriteWrites.withLock {
                val module = repository.availableModule(slug) ?: return@withLock
                save { favorites.toggle(module) }
            }
        }
    }

    fun setSettings(settings: AppSettings) {
        settingsState.value = settings
        viewModelScope.launch {
            settingsWrites.withLock {
                save { store.putString(SETTINGS_KEY, json.encodeToString(settings)) }
            }
        }
    }

    private suspend fun save(write: () -> Unit) {
        if (withContext(Dispatchers.Default) { runCatching(write).isFailure }) {
            storageErrors.tryEmit(Unit)
        }
    }

    private companion object {
        const val SETTINGS_KEY = "settings"
    }
}

@Serializable
internal data class AppSettings(val darkTheme: Boolean = false, val language: String? = null)
