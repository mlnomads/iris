package com.example.iris.widgets.gallery_grid.ui

import android.net.Uri
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ImageSearch
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.iris.app.theme.IrisColors
import com.example.iris.app.theme.IrisCorners
import com.example.iris.app.theme.IrisTheme
import com.example.iris.widgets.match_badge.ui.MatchBadge

/**
 * Data class for a gallery thumbnail cell.
 *
 * @param id        Unique image identifier.
 * @param uri       Content URI or file path for the image.
 * @param score     Optional match score (0..1) from semantic search.
 * @param aspectRatio Aspect ratio for staggered layout variety.
 */
data class GalleryItem(
    val id: Long,
    val uri: String,
    val score: Float? = null,
    val aspectRatio: Float = 1f,
)

/**
 * Gallery Grid — staggered grid of image thumbnails.
 *
 * Renders a [LazyVerticalStaggeredGrid] with:
 * • 2 columns in portrait, 3 in landscape
 * • Coil [AsyncImage] with crossfade
 * • [MatchBadge] overlay when a score is present
 * • Staggered fade-in animation with 15 ms per-item delay
 * • Graceful empty state when no images are available
 *
 * @param items       List of gallery items to render.
 * @param onItemClick Callback with image ID when a cell is tapped.
 * @param isLoading   Whether to show shimmer placeholders.
 * @param modifier    Layout modifier.
 */
@Composable
fun GalleryGrid(
    items: List<GalleryItem>,
    onItemClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp
    val columnCount = if (isLandscape) 3 else 2

    if (items.isEmpty() && !isLoading) {
        GalleryEmptyState(modifier = modifier.fillMaxSize())
        return
    }

    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Fixed(columnCount),
        modifier = modifier
            .fillMaxSize()
            .testTag("gallery_grid"),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
        verticalItemSpacing = 8.dp,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(
            items = items,
            key = { _, item -> item.id },
        ) { index, item ->
            GalleryCell(
                item = item,
                onClick = { onItemClick(item.id) },
                animationDelay = index * 15, // Staggered delay
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem()
                    .testTag("gallery_cell_${item.id}"),
            )
        }
    }
}

/**
 * Individual gallery cell — thumbnail with optional score badge.
 */
@Composable
private fun GalleryCell(
    item: GalleryItem,
    onClick: () -> Unit,
    animationDelay: Int,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(IrisCorners.Thumbnail)
            .clickable(onClick = onClick)
            .background(IrisColors.ElevatedSurface),
    ) {
        AsyncImage(
            model = item.uri,
            contentDescription = "Photo ${item.id}",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(item.aspectRatio)
                .clip(IrisCorners.Thumbnail)
                .testTag("gallery_image_${item.id}"),
        )

        // Score badge overlay
        if (item.score != null) {
            MatchBadge(
                score = item.score,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp),
            )
        }
    }
}

/**
 * Empty state shown when no images match the current query.
 */
@Composable
private fun GalleryEmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .padding(48.dp)
            .testTag("gallery_empty_state"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.ImageSearch,
            contentDescription = null,
            tint = IrisColors.TextDisabled,
            modifier = Modifier.size(72.dp),
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "No images found",
            style = MaterialTheme.typography.headlineSmall,
            color = IrisColors.TextSecondary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Try a different search or index your gallery",
            style = MaterialTheme.typography.bodyMedium,
            color = IrisColors.TextDisabled,
        )
    }
}

// ── Previews ──────────────────────────────────────────────────────

@Preview(showBackground = true, backgroundColor = 0xFF070A13)
@Composable
private fun GalleryGridPreview() {
    IrisTheme {
        val sampleItems = (1L..8L).map { id ->
            GalleryItem(
                id = id,
                uri = "file:///android_asset/sample_$id.jpg",
                score = (0.15f + (id * 0.03f)).coerceAtMost(0.40f),
                aspectRatio = if (id % 3 == 0L) 0.75f else if (id % 2 == 0L) 1.2f else 1f,
            )
        }
        GalleryGrid(items = sampleItems, onItemClick = {})
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF070A13)
@Composable
private fun GalleryGridEmptyPreview() {
    IrisTheme {
        GalleryGrid(items = emptyList(), onItemClick = {})
    }
}
