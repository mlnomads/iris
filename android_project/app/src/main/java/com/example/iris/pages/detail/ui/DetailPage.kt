package com.example.iris.pages.detail.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.iris.app.theme.IrisColors
import com.example.iris.app.theme.IrisCorners
import com.example.iris.app.theme.IrisTheme
import com.example.iris.widgets.common.GlassmorphicCard
import com.example.iris.widgets.match_badge.ui.MatchBadge
import com.example.iris.widgets.nearest_neighbors.ui.NeighborItem
import com.example.iris.widgets.nearest_neighbors.ui.NearestNeighborsRow

/**
 * Placeholder detail data — replace with actual data source.
 */
data class DetailImageData(
    val id: Long = 0,
    val fileName: String = "IMG_2024.jpg",
    val filePath: String = "",
    val fileSize: String = "3.2 MB",
    val resolution: String = "4032 × 3024",
    val semanticTag: String? = "Mountain Landscape",
    val matchScore: Float? = 0.32f,
    val neighbors: List<NeighborItem> = emptyList(),
)

/**
 * Detail Page — full-screen image viewer with metadata.
 *
 * Layout:
 * 1. TopAppBar with back button and filename
 * 2. Zoomable full-width image (pinch-to-zoom via graphicsLayer)
 * 3. Metadata bar with semantic tag, score, resolution, file size
 * 4. Action bar (Share, Delete, Tag, Info)
 * 5. NearestNeighborsRow for similar images
 *
 * @param imageId       The ID of the image to display.
 * @param onBack        Back navigation callback.
 * @param onNeighborClick Callback with neighbor image ID.
 * @param imageData     Placeholder image data for standalone compilation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailPage(
    imageId: Long,
    onBack: () -> Unit,
    onNeighborClick: (Long) -> Unit,
    imageData: DetailImageData = DetailImageData(id = imageId),
) {
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("detail_page"),
        containerColor = IrisColors.PrimaryBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = imageData.fileName,
                        style = MaterialTheme.typography.titleMedium,
                        color = IrisColors.TextPrimary,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = IrisColors.TextPrimary,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                ),
                modifier = Modifier.testTag("detail_top_bar"),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
        ) {
            // ── Zoomable Image ────────────────────────────────
            ZoomableImage(
                uri = imageData.filePath,
                contentDescription = imageData.fileName,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .padding(horizontal = 16.dp)
                    .clip(IrisCorners.Card)
                    .testTag("detail_image"),
            )

            Spacer(modifier = Modifier.height(16.dp))

            // ── Metadata Bar ──────────────────────────────────
            MetadataBar(
                semanticTag = imageData.semanticTag,
                matchScore = imageData.matchScore,
                resolution = imageData.resolution,
                fileSize = imageData.fileSize,
                modifier = Modifier.padding(horizontal = 16.dp),
            )

            Spacer(modifier = Modifier.height(16.dp))

            // ── Action Bar ────────────────────────────────────
            ActionBar(
                onShare = { /* TODO */ },
                onDelete = { /* TODO */ },
                onTag = { /* TODO */ },
                onInfo = { /* TODO */ },
                modifier = Modifier.padding(horizontal = 16.dp),
            )

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(color = IrisColors.Divider)
            Spacer(modifier = Modifier.height(16.dp))

            // ── Similar Images ────────────────────────────────
            NearestNeighborsRow(
                neighbors = imageData.neighbors,
                onItemClick = onNeighborClick,
                onSeeAll = { /* TODO */ },
                modifier = Modifier.padding(bottom = 32.dp),
            )
        }
    }
}

/**
 * Zoomable image with pinch-to-zoom and pan support.
 */
@Composable
private fun ZoomableImage(
    uri: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .background(IrisColors.ElevatedSurface)
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(1f, 4f)
                    if (scale > 1f) {
                        offsetX += pan.x
                        offsetY += pan.y
                    } else {
                        offsetX = 0f
                        offsetY = 0f
                    }
                }
            },
    ) {
        AsyncImage(
            model = uri,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offsetX,
                    translationY = offsetY,
                ),
        )
    }
}

/**
 * Metadata bar showing semantic tag, score, resolution, and file size.
 */
@Composable
private fun MetadataBar(
    semanticTag: String?,
    matchScore: Float?,
    resolution: String,
    fileSize: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(IrisCorners.Card)
            .background(IrisColors.GlassSurface)
            .border(1.dp, IrisColors.GlassBorder, IrisCorners.Card)
            .padding(16.dp)
            .testTag("metadata_bar"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Semantic tag
        Column(modifier = Modifier.weight(1f)) {
            if (semanticTag != null) {
                Text(
                    text = semanticTag,
                    style = MaterialTheme.typography.titleSmall,
                    color = IrisColors.ActiveCyan,
                )
                Spacer(modifier = Modifier.height(2.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                MetadataChip(text = resolution)
                Spacer(modifier = Modifier.width(8.dp))
                MetadataChip(text = fileSize)
            }
        }

        // Score badge
        if (matchScore != null) {
            MatchBadge(score = matchScore)
        }
    }
}

/**
 * Small monospaced metadata chip.
 */
@Composable
private fun MetadataChip(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = IrisColors.TextSecondary,
        modifier = modifier
            .clip(IrisCorners.Badge)
            .background(IrisColors.DeepSurface)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

/**
 * Action bar with Share, Delete, Tag, Info buttons.
 */
@Composable
private fun ActionBar(
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onTag: () -> Unit,
    onInfo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("detail_action_bar"),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        ActionButton(icon = Icons.Outlined.Share, label = "Share", onClick = onShare, testTag = "action_share")
        ActionButton(icon = Icons.Outlined.Delete, label = "Delete", onClick = onDelete, testTag = "action_delete")
        ActionButton(icon = Icons.Outlined.Label, label = "Tag", onClick = onTag, testTag = "action_tag")
        ActionButton(icon = Icons.Outlined.Info, label = "Info", onClick = onInfo, testTag = "action_info")
    }
}

/**
 * Individual action button with icon and label.
 */
@Composable
private fun ActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.testTag(testTag),
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = IrisColors.TextSecondary,
                modifier = Modifier.size(24.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = IrisColors.TextDisabled,
        )
    }
}

// ── Previews ──────────────────────────────────────────────────────

@Preview(showBackground = true, backgroundColor = 0xFF070A13, showSystemUi = true)
@Composable
private fun DetailPagePreview() {
    IrisTheme {
        DetailPage(
            imageId = 1L,
            onBack = {},
            onNeighborClick = {},
            imageData = DetailImageData(
                id = 1L,
                fileName = "IMG_20241215_sunset.jpg",
                semanticTag = "Mountain Sunset",
                matchScore = 0.34f,
                resolution = "4032 × 3024",
                fileSize = "3.2 MB",
                neighbors = (2L..7L).map { id ->
                    NeighborItem(
                        id = id,
                        uri = "file:///android_asset/sample_$id.jpg",
                        score = (0.15f + id * 0.03f).coerceAtMost(0.40f),
                    )
                },
            ),
        )
    }
}
