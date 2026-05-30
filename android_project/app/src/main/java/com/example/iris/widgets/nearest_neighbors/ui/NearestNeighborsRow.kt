package com.example.iris.widgets.nearest_neighbors.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.iris.app.theme.IrisColors
import com.example.iris.app.theme.IrisCorners
import com.example.iris.app.theme.IrisTheme
import com.example.iris.widgets.match_badge.ui.MatchBadge

/**
 * A neighbor thumbnail — similar image with match score.
 *
 * @param id    Unique image identifier.
 * @param uri   Image content URI or file path.
 * @param score Similarity score in 0..1 range.
 */
data class NeighborItem(
    val id: Long,
    val uri: String,
    val score: Float,
)

/**
 * Nearest Neighbors Row — horizontal strip of similar images.
 *
 * Displays a "Similar Images" header with a "See All >" link,
 * followed by a [LazyRow] of 80×80 dp square thumbnails.
 * Items animate in with a staggered horizontal slide.
 *
 * @param neighbors   List of similar image items.
 * @param onItemClick Callback with image ID when a thumbnail is tapped.
 * @param onSeeAll    Callback when "See All" is tapped.
 * @param modifier    Layout modifier.
 */
@Composable
fun NearestNeighborsRow(
    neighbors: List<NeighborItem>,
    onItemClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onSeeAll: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("nearest_neighbors_row"),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Similar Images",
                style = MaterialTheme.typography.titleMedium,
                color = IrisColors.TextPrimary,
            )

            if (onSeeAll != null) {
                TextButton(
                    onClick = onSeeAll,
                    modifier = Modifier.testTag("see_all_button"),
                ) {
                    Text(
                        text = "See All >",
                        style = MaterialTheme.typography.labelLarge,
                        color = IrisColors.ActiveCyan,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Thumbnails row
        if (neighbors.isEmpty()) {
            Text(
                text = "No similar images found",
                style = MaterialTheme.typography.bodySmall,
                color = IrisColors.TextDisabled,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.testTag("neighbors_lazy_row"),
            ) {
                itemsIndexed(
                    items = neighbors,
                    key = { _, item -> item.id },
                ) { index, neighbor ->
                    NeighborThumbnail(
                        item = neighbor,
                        onClick = { onItemClick(neighbor.id) },
                        modifier = Modifier
                            .animateItem()
                            .testTag("neighbor_thumb_${neighbor.id}"),
                    )
                }
            }
        }
    }
}

/**
 * Single neighbor thumbnail — 80×80 dp with score badge.
 */
@Composable
private fun NeighborThumbnail(
    item: NeighborItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(80.dp)
            .clip(IrisCorners.Thumbnail)
            .background(IrisColors.ElevatedSurface)
            .clickable(onClick = onClick),
    ) {
        AsyncImage(
            model = item.uri,
            contentDescription = "Similar image ${item.id}",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(80.dp)
                .clip(IrisCorners.Thumbnail),
        )

        MatchBadge(
            score = item.score,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(4.dp),
        )
    }
}

// ── Previews ──────────────────────────────────────────────────────

@Preview(showBackground = true, backgroundColor = 0xFF070A13)
@Composable
private fun NearestNeighborsRowPreview() {
    IrisTheme {
        NearestNeighborsRow(
            neighbors = (1L..6L).map { id ->
                NeighborItem(
                    id = id,
                    uri = "file:///android_asset/sample_$id.jpg",
                    score = (0.15f + id * 0.03f).coerceAtMost(0.40f),
                )
            },
            onItemClick = {},
            onSeeAll = {},
            modifier = Modifier.padding(vertical = 16.dp),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF070A13)
@Composable
private fun NearestNeighborsRowEmptyPreview() {
    IrisTheme {
        NearestNeighborsRow(
            neighbors = emptyList(),
            onItemClick = {},
            modifier = Modifier.padding(vertical = 16.dp),
        )
    }
}
