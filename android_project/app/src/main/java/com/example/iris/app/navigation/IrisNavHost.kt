package com.example.iris.app.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.iris.pages.detail.ui.DetailPage
import com.example.iris.pages.gallery.ui.GalleryPage
import com.example.iris.pages.settings.ui.SettingsPage
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.iris.features.search_images.model.SearchViewModel
import com.example.iris.features.index_gallery.model.IndexViewModel
import com.example.iris.features.search_images.model.SearchEvent
import com.example.iris.features.index_gallery.model.IndexStatus
import com.example.iris.pages.gallery.ui.GallerySearchState
import com.example.iris.pages.gallery.ui.GalleryIndexState
import com.example.iris.widgets.gallery_grid.ui.GalleryItem

/**
 * Navigation route constants for the Iris app.
 */
object IrisRoutes {
    const val GALLERY = "gallery"
    const val DETAIL = "detail/{imageId}"
    const val SETTINGS = "settings"

    /** Build a detail route for a specific image. */
    fun detailRoute(imageId: Long): String = "detail/$imageId"
}

/**
 * Iris Navigation Host — central navigation graph.
 *
 * Manages three destinations:
 * 1. **Gallery** — main search & browse screen
 * 2. **Detail** — full-screen image viewer
 * 3. **Settings** — configuration dashboard
 *
 * Transitions use a 250 ms standard curve for enter/exit.
 *
 * @param navController The [NavHostController] managing back stack.
 * @param modifier      Layout modifier.
 */
@Composable
fun IrisNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = IrisRoutes.GALLERY,
        modifier = modifier,
        enterTransition = {
            fadeIn(tween(250)) + slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(250),
            )
        },
        exitTransition = {
            fadeOut(tween(250)) + slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(250),
            )
        },
        popEnterTransition = {
            fadeIn(tween(250)) + slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = tween(250),
            )
        },
        popExitTransition = {
            fadeOut(tween(250)) + slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = tween(250),
            )
        },
    ) {
        // ── Gallery ───────────────────────────────────────────
        composable(route = IrisRoutes.GALLERY) {
            val searchViewModel: SearchViewModel = hiltViewModel()
            val indexViewModel: IndexViewModel = hiltViewModel()

            val searchState by searchViewModel.uiState.collectAsStateWithLifecycle()
            val indexState by indexViewModel.uiState.collectAsStateWithLifecycle()

            val gallerySearchState = GallerySearchState(
                query = searchState.query,
                isLoading = searchState.isSearching,
                results = searchState.results.map { searchResult ->
                    GalleryItem(
                        id = searchResult.image.id,
                        uri = searchResult.image.filePath,
                        score = if (searchState.query.length >= 2) searchResult.matchScore else null,
                        aspectRatio = if (searchResult.image.width > 0 && searchResult.image.height > 0) {
                            searchResult.image.width.toFloat() / searchResult.image.height.toFloat()
                        } else {
                            1f
                        }
                    )
                }
            )

            val galleryIndexState = GalleryIndexState(
                isIndexing = indexState.status == IndexStatus.INDEXING,
                progress = if (indexState.totalImages > 0) indexState.processedImages.toFloat() / indexState.totalImages.toFloat() else 0f,
                indexedCount = indexState.processedImages,
                totalCount = indexState.totalImages
            )

            GalleryPage(
                onImageClick = { imageId ->
                    navController.navigate(IrisRoutes.detailRoute(imageId))
                },
                onNavigateToSettings = {
                    navController.navigate(IrisRoutes.SETTINGS)
                },
                searchState = gallerySearchState,
                indexState = galleryIndexState,
                onQueryChange = { text ->
                    searchViewModel.onEvent(SearchEvent.UpdateQuery(text))
                },
                onSearch = {
                    searchViewModel.onEvent(SearchEvent.TriggerSearch)
                },
                onImportImages = { uris, context ->
                    searchViewModel.onEvent(SearchEvent.ImportImages(uris, context))
                }
            )
        }

        // ── Detail ────────────────────────────────────────────
        composable(
            route = IrisRoutes.DETAIL,
            arguments = listOf(
                navArgument("imageId") { type = NavType.LongType },
            ),
        ) { backStackEntry ->
            val imageId = backStackEntry.arguments?.getLong("imageId") ?: 0L
            DetailPage(
                imageId = imageId,
                onBack = { navController.popBackStack() },
                onNeighborClick = { neighborId ->
                    navController.navigate(IrisRoutes.detailRoute(neighborId))
                },
            )
        }

        // ── Settings ──────────────────────────────────────────
        composable(route = IrisRoutes.SETTINGS) {
            SettingsPage(
                onBack = { navController.popBackStack() },
            )
        }
    }
}
