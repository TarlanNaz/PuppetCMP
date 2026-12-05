package com.example.puppet.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.puppet.Screen
import com.example.puppet.domain.PuppetModule
import com.example.puppet.resources.Res
import com.example.puppet.resources.select_module
import com.example.puppet.ui.model.toCardsUi
import com.example.puppet.ui.screens.detail.ModuleDetailScreen
import com.example.puppet.ui.screens.detail.ModuleDetailViewModel
import com.example.puppet.ui.screens.detail.ModuleDetailViewModelFactory
import com.example.puppet.ui.screens.list.ModuleListScreen
import com.example.puppet.ui.screens.list.ModuleListViewModel
import com.example.puppet.ui.screens.list.ModuleListViewModelFactory
import org.jetbrains.compose.resources.stringResource

private const val TRANSITION_MS = 300

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun AppNavDisplay(
    modifier: Modifier,
    navigator: Navigator,
    listViewModelFactory: ModuleListViewModelFactory,
    detailViewModelFactory: ModuleDetailViewModelFactory,
    favorites: List<PuppetModule>,
    onToggleFavorite: (String) -> Unit,
    onExportFavorites: () -> Unit,
) {
    val backStack by navigator.navStack.collectAsStateWithLifecycle()
    val favoriteSlugs = remember(favorites) { favorites.mapTo(HashSet()) { it.slug } }
    val favoriteCards = remember(favorites) { favorites.toCardsUi() }
    val listDetail = rememberListDetailSceneStrategy<Screen>()
    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = navigator::back,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        sceneStrategies = listOf(listDetail),
        transitionSpec = { slide(SlideDirection.Start) },
        popTransitionSpec = { slide(SlideDirection.End) },
        predictivePopTransitionSpec = { slide(SlideDirection.End) },
        entryProvider = entryProvider {
            entry<Screen.List>(
                metadata = ListDetailSceneStrategy.listPane(
                    detailPlaceholder = {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(Res.string.select_module),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                ),
            ) {
                val viewModel: ModuleListViewModel = viewModel(factory = listViewModelFactory)
                val state by viewModel.state.collectAsStateWithLifecycle()
                ModuleListScreen(
                    state = state,
                    onIntent = viewModel::onIntent,
                    favorites = favoriteCards,
                    favoriteSlugs = favoriteSlugs,
                    onToggleFavorite = onToggleFavorite,
                    onExportFavorites = onExportFavorites,
                )
            }
            entry<Screen.Detail>(metadata = ListDetailSceneStrategy.detailPane()) { key ->
                val viewModel: ModuleDetailViewModel = viewModel(
                    key = "detail-${key.slug}",
                    factory = detailViewModelFactory,
                    extras = ModuleDetailViewModelFactory.extrasFor(key.slug),
                )
                val state by viewModel.state.collectAsStateWithLifecycle()
                ModuleDetailScreen(
                    state = state,
                    onIntent = viewModel::onIntent,
                    isFavorite = key.slug in favoriteSlugs,
                    onToggleFavorite = { onToggleFavorite(key.slug) },
                )
            }
        },
    )
}

private fun AnimatedContentTransitionScope<*>.slide(
    direction: SlideDirection,
): ContentTransform =
    (slideIntoContainer(direction, tween(TRANSITION_MS)) + fadeIn(tween(TRANSITION_MS)))
        .togetherWith(
            slideOutOfContainer(direction, tween(TRANSITION_MS)) + fadeOut(tween(TRANSITION_MS)),
        )
