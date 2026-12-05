package com.example.puppet.ui.screens.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.puppet.resources.Res
import com.example.puppet.resources.catalog
import com.example.puppet.resources.catalog_cached
import com.example.puppet.resources.export_favorites
import com.example.puppet.resources.favorites
import com.example.puppet.resources.favorites_empty
import com.example.puppet.resources.nothing_found
import com.example.puppet.resources.search_hint
import com.example.puppet.ui.components.LoadError
import com.example.puppet.ui.model.ModuleCardUi
import org.jetbrains.compose.resources.stringResource

private const val FOOTER_KEY = "__footer__"

@Composable
fun ModuleListScreen(
    state: ModuleListState,
    onIntent: (ModuleListIntent) -> Unit,
    favorites: List<ModuleCardUi>,
    favoriteSlugs: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onExportFavorites: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showingFavorites by rememberSaveable { mutableStateOf(false) }
    val catalogScroll = rememberLazyListState()
    val favoritesScroll = rememberLazyListState()
    Column(modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = !showingFavorites,
                onClick = { showingFavorites = false },
                label = { Text(stringResource(Res.string.catalog)) },
            )
            FilterChip(
                selected = showingFavorites,
                onClick = { showingFavorites = true },
                label = { Text(stringResource(Res.string.favorites)) },
            )
            if (showingFavorites && favorites.isNotEmpty()) {
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onExportFavorites) {
                    Icon(Icons.Filled.FileDownload, stringResource(Res.string.export_favorites))
                }
            }
        }
        if (showingFavorites) {
            if (favorites.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(stringResource(Res.string.favorites_empty))
                }
            } else {
                ModuleList(favorites, favoritesScroll, favoriteSlugs, onToggleFavorite, onIntent)
            }
            return@Column
        }
        OutlinedTextField(
            value = state.query,
            onValueChange = { onIntent(ModuleListIntent.QueryChanged(it)) },
            label = { Text(stringResource(Res.string.search_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        )
        if (state.fromCache) {
            Text(
                text = stringResource(Res.string.catalog_cached),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        when (state.status) {
            ListStatus.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            ListStatus.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                LoadError(onRetry = { onIntent(ModuleListIntent.Retry) })
            }

            ListStatus.Content -> if (state.items.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(stringResource(Res.string.nothing_found))
                }
            } else {
                ModuleList(state.items, catalogScroll, favoriteSlugs, onToggleFavorite, onIntent, state.append)
            }
        }
    }
}

@Composable
private fun ModuleList(
    modules: List<ModuleCardUi>,
    scroll: LazyListState,
    favoriteSlugs: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onIntent: (ModuleListIntent) -> Unit,
    append: AppendStatus = AppendStatus.End,
) {
    LazyColumn(
        state = scroll,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(modules, key = { it.slug }, contentType = { "module" }) { module ->
            ModuleCard(
                module = module,
                isFavorite = module.slug in favoriteSlugs,
                onToggleFavorite = { onToggleFavorite(module.slug) },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onIntent(ModuleListIntent.CardClicked(module.slug)) },
            )
        }
        if (append != AppendStatus.End) {
            item(key = FOOTER_KEY, contentType = "footer") {
                ListFooter(
                    failed = append == AppendStatus.Error,
                    loadedCount = modules.size,
                    onIntent = onIntent,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/**
 * Хвост списка. Когда до него долистали, он сам просит следующую страницу;
 * если догрузка упала — показывает ошибку и кнопку повтора.
 */
@Composable
private fun ListFooter(
    failed: Boolean,
    loadedCount: Int,
    onIntent: (ModuleListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        if (failed) {
            LoadError(onRetry = { onIntent(ModuleListIntent.Retry) })
        } else {
            // Ключ — число загруженных карточек: если страница не заполнила экран
            // и хвост остался на виду, эффект сработает ещё раз и догрузит следующую.
            LaunchedEffect(loadedCount) { onIntent(ModuleListIntent.EndReached) }
            CircularProgressIndicator()
        }
    }
}
