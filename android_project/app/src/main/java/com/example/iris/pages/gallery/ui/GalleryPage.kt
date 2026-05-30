package com.example.iris.pages.gallery.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.iris.app.theme.IrisColors
import com.example.iris.app.theme.IrisTheme
import com.example.iris.widgets.common.CategoryChipRow
import com.example.iris.widgets.common.IrisCategories
import com.example.iris.widgets.gallery_grid.ui.GalleryGrid
import com.example.iris.widgets.gallery_grid.ui.GalleryItem
import com.example.iris.widgets.search_bar.ui.IrisSearchBar

/**
 * Placeholder state classes so the UI compiles without the real ViewModels.
 * Replace these with the actual ViewModel states when they are wired in.
 */
data class GallerySearchState(
    val query: String = "",
    val isLoading: Boolean = false,
    val results: List<GalleryItem> = emptyList(),
)

data class GalleryIndexState(
    val isIndexing: Boolean = false,
    val progress: Float = 0f,
    val indexedCount: Int = 0,
    val totalCount: Int = 0,
)

/**
 * Gallery Page — main browse & search screen.
 *
 * Layout (top → bottom):
 * 1. TopAppBar with "Iris" branding
 * 2. [IrisSearchBar] for semantic queries
 * 3. Optional [IndexProgressBar] when indexing is active
 * 4. [CategoryChipRow] for quick category filters
 * 5. [GalleryGrid] staggered image thumbnails
 *
 * @param onImageClick         Callback with image ID to navigate to detail.
 * @param onNavigateToSettings Callback to open settings screen.
 * @param searchState          Current search state (placeholder default).
 * @param indexState           Current indexing state (placeholder default).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryPage(
    onImageClick: (Long) -> Unit,
    onNavigateToSettings: () -> Unit,
    searchState: GallerySearchState = GallerySearchState(),
    indexState: GalleryIndexState = GalleryIndexState(),
    onQueryChange: (String) -> Unit = {},
    onSearch: () -> Unit = {},
    onImportImages: (List<android.net.Uri>, android.content.Context) -> Unit = { _, _ -> },
) {
    var query by remember { mutableStateOf(searchState.query) }
    var selectedCategory by remember { mutableIntStateOf(0) }

    val context = LocalContext.current
    val pickMedia = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(),
        onResult = { uris ->
            if (uris.isNotEmpty()) {
                onImportImages(uris, context)
            }
        }
    )

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("gallery_page"),
        containerColor = IrisColors.PrimaryBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = IrisColors.ActiveCyan)) {
                                append("Iris")
                            }
                        },
                        style = MaterialTheme.typography.headlineLarge,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = IrisColors.TextPrimary,
                ),
                modifier = Modifier.testTag("gallery_top_bar"),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    pickMedia.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                containerColor = IrisColors.ActiveCyan,
                contentColor = IrisColors.TextPrimary,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("gallery_fab_add_image")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add Images",
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // ── Search Bar ────────────────────────────────────
            IrisSearchBar(
                query = query,
                onQueryChange = { 
                    query = it
                    onQueryChange(it)
                },
                onSearch = onSearch,
                modifier = Modifier.padding(top = 4.dp),
            )

            Spacer(modifier = Modifier.height(8.dp))

            // ── Index Progress ────────────────────────────────
            AnimatedVisibility(
                visible = indexState.isIndexing,
                enter = expandVertically(tween(250)) + fadeIn(tween(250)),
                exit = shrinkVertically(tween(250)) + fadeOut(tween(250)),
            ) {
                IndexProgressBar(
                    progress = indexState.progress,
                    indexedCount = indexState.indexedCount,
                    totalCount = indexState.totalCount,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }

            // ── Category Chips ────────────────────────────────
            CategoryChipRow(
                categories = IrisCategories.defaults,
                selectedIndex = selectedCategory,
                onSelected = { selectedCategory = it },
            )

            // ── Gallery Grid ──────────────────────────────────
            GalleryGrid(
                items = searchState.results,
                onItemClick = onImageClick,
                isLoading = searchState.isLoading,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * Index Progress Bar — shown when background indexing is active.
 *
 * Displays a determinate progress bar with an indexing status label.
 */
@Composable
private fun IndexProgressBar(
    progress: Float,
    indexedCount: Int,
    totalCount: Int,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.testTag("index_progress_bar")) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = Icons.Outlined.Bolt,
                contentDescription = null,
                tint = IrisColors.WarningAmber,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Indexing images…",
                style = MaterialTheme.typography.labelMedium,
                color = IrisColors.WarningAmber,
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "$indexedCount / $totalCount",
                style = MaterialTheme.typography.labelSmall,
                color = IrisColors.TextSecondary,
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = IrisColors.WarningAmber,
            trackColor = IrisColors.DeepSurface,
        )
    }
}

// ── Previews ──────────────────────────────────────────────────────

@Preview(showBackground = true, backgroundColor = 0xFF070A13, showSystemUi = true)
@Composable
private fun GalleryPagePreview() {
    IrisTheme {
        GalleryPage(
            onImageClick = {},
            onNavigateToSettings = {},
            searchState = GallerySearchState(
                results = (1L..12L).map { id ->
                    GalleryItem(
                        id = id,
                        uri = "file:///android_asset/sample_$id.jpg",
                        score = if (id <= 6) (0.15f + id * 0.03f) else null,
                        aspectRatio = listOf(1f, 0.75f, 1.3f, 1f, 0.8f, 1.1f)[(id % 6).toInt()],
                    )
                },
            ),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF070A13)
@Composable
private fun GalleryPageIndexingPreview() {
    IrisTheme {
        GalleryPage(
            onImageClick = {},
            onNavigateToSettings = {},
            indexState = GalleryIndexState(
                isIndexing = true,
                progress = 0.45f,
                indexedCount = 450,
                totalCount = 1000,
            ),
        )
    }
}
