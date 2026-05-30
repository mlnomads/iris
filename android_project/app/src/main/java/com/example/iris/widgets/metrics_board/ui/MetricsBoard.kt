package com.example.iris.widgets.metrics_board.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.iris.app.theme.IrisColors
import com.example.iris.app.theme.IrisCorners
import com.example.iris.app.theme.IrisTheme

/**
 * Single metric for the dashboard.
 *
 * @param icon  Material icon for the metric category.
 * @param value Formatted display value (e.g., "2,451").
 * @param label Descriptive label (e.g., "Total Images").
 */
data class MetricItem(
    val icon: ImageVector,
    val value: String,
    val label: String,
)

/**
 * Metrics Board — 3×2 stats dashboard.
 *
 * Six glassmorphic metric cards arranged in a grid.
 * Values use [AnimatedContent] for smooth digit transitions
 * when data refreshes.
 *
 * @param metrics  List of 6 metric items.
 * @param modifier Layout modifier.
 */
@Composable
fun MetricsBoard(
    metrics: List<MetricItem>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("metrics_board"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Render as 3-column rows
        metrics.chunked(3).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                rowItems.forEach { metric ->
                    MetricCard(
                        metric = metric,
                        modifier = Modifier.weight(1f),
                    )
                }
                // Fill remaining slots if row is incomplete
                repeat(3 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * Individual metric card with animated value display.
 */
@Composable
private fun MetricCard(
    metric: MetricItem,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(IrisCorners.Card)
            .background(IrisColors.GlassSurface)
            .border(1.dp, IrisColors.GlassBorder, IrisCorners.Card)
            .padding(16.dp)
            .testTag("metric_card_${metric.label}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Icon
        Icon(
            imageVector = metric.icon,
            contentDescription = metric.label,
            tint = IrisColors.ActiveCyan,
            modifier = Modifier.size(24.dp),
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Animated value
        AnimatedContent(
            targetState = metric.value,
            transitionSpec = {
                (slideInVertically { -it } + fadeIn()) togetherWith
                        (slideOutVertically { it } + fadeOut())
            },
            label = "metricValue_${metric.label}",
        ) { value ->
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = IrisColors.TextPrimary,
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Label
        Text(
            text = metric.label,
            style = MaterialTheme.typography.labelSmall,
            color = IrisColors.TextSecondary,
        )
    }
}

/** Default metric items for preview / empty state. */
object DefaultMetrics {
    fun create(
        totalImages: Int = 0,
        indexedImages: Int = 0,
        vectorDimensions: Int = 512,
        dbSizeMb: Float = 0f,
        avgQueryMs: Long = 0,
        totalTags: Int = 0,
    ): List<MetricItem> = listOf(
        MetricItem(Icons.Outlined.Image, totalImages.formatCompact(), "Total Images"),
        MetricItem(Icons.Outlined.Analytics, indexedImages.formatCompact(), "Indexed"),
        MetricItem(Icons.Outlined.Memory, vectorDimensions.toString(), "Dimensions"),
        MetricItem(Icons.Outlined.Storage, "${dbSizeMb}MB", "DB Size"),
        MetricItem(Icons.Outlined.Speed, "${avgQueryMs}ms", "Avg Query"),
        MetricItem(Icons.Outlined.Tag, totalTags.formatCompact(), "Tags"),
    )

    private fun Int.formatCompact(): String = when {
        this >= 1_000_000 -> "${this / 1_000_000f}M"
        this >= 1_000 -> String.format("%.1fK", this / 1_000f)
        else -> toString()
    }
}

// ── Previews ──────────────────────────────────────────────────────

@Preview(showBackground = true, backgroundColor = 0xFF070A13)
@Composable
private fun MetricsBoardPreview() {
    IrisTheme {
        MetricsBoard(
            metrics = DefaultMetrics.create(
                totalImages = 2451,
                indexedImages = 2100,
                vectorDimensions = 512,
                dbSizeMb = 45.2f,
                avgQueryMs = 12,
                totalTags = 186,
            ),
            modifier = Modifier.padding(16.dp),
        )
    }
}
