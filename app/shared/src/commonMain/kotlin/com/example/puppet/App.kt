package com.example.puppet

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.text.intl.Locale
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.puppet.locale.AppEnvironment
import com.example.puppet.platform.ExportResult
import com.example.puppet.platform.rememberFavoritesExporter
import com.example.puppet.resources.Res
import com.example.puppet.resources.action_toggle_theme
import com.example.puppet.resources.export_download
import com.example.puppet.resources.export_failed
import com.example.puppet.resources.export_saved
import com.example.puppet.resources.language_switch
import com.example.puppet.resources.storage_error
import com.example.puppet.store.rememberKeyValueStore
import com.example.puppet.ui.AppTheme
import com.example.puppet.ui.components.AppScaffold
import com.example.puppet.ui.navigation.AppNavDisplay
import com.example.puppet.ui.navigation.NavigationHistory
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

@Composable
fun App(history: NavigationHistory? = null) {
    val store = rememberKeyValueStore()
    val exporter = rememberFavoritesExporter()
    val graph = viewModel { AppGraph(store, history) }
    val navigator = graph.navigator
    val navStack by navigator.navStack.collectAsStateWithLifecycle()
    val settings by graph.settings.collectAsStateWithLifecycle()
    val favorites by graph.favoriteModules.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    DisposableEffect(navigator) {
        val stopObserving = navigator.observeHistory()
        onDispose { stopObserving() }
    }

    AppEnvironment(settings.language) {
        val storageError = stringResource(Res.string.storage_error)
        LaunchedEffect(graph, storageError) {
            graph.onStorageError.collect { snackbar.showSnackbar(storageError) }
        }
        AppTheme(settings.darkTheme) {
            AppScaffold(
                onBack = navigator::back.takeIf { navStack.size > 1 },
                snackbar = snackbar,
                actions = {
                    TextButton(
                        onClick = {
                            val current = settings.language ?: Locale.current.language
                            graph.setSettings(settings.copy(language = if (current == "en") "ru" else "en"))
                        },
                    ) {
                        Text(stringResource(Res.string.language_switch))
                    }
                    IconButton(onClick = { graph.setSettings(settings.copy(darkTheme = !settings.darkTheme)) }) {
                        Icon(
                            imageVector = if (settings.darkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = stringResource(Res.string.action_toggle_theme),
                        )
                    }
                },
            ) { modifier ->
                AppNavDisplay(
                    modifier = modifier,
                    navigator = navigator,
                    listViewModelFactory = graph.listViewModelFactory,
                    detailViewModelFactory = graph.detailViewModelFactory,
                    favorites = favorites,
                    onToggleFavorite = graph::toggleFavorite,
                    onExportFavorites = {
                        scope.launch {
                            val text = favorites.joinToString(separator = "\n", postfix = "\n") { it.slug }
                            val result = exporter("puppet-forge-favorites.txt", text)
                            val message = when (result) {
                                is ExportResult.Saved -> getString(Res.string.export_saved, result.path)
                                ExportResult.DownloadStarted -> getString(Res.string.export_download)
                                ExportResult.Failed -> getString(Res.string.export_failed)
                            }
                            snackbar.showSnackbar(message)
                        }
                    },
                )
            }
        }
    }
}
