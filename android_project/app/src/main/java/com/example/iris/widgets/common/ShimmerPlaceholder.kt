package com.example.iris.widgets.common

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.iris.app.theme.IrisColors
import com.example.iris.app.theme.IrisCorners
import com.example.iris.app.theme.IrisTheme

/**
 * Shimmer Placeholder — skeleton loading animation.
 *
 * A smooth 1200 ms infinite linear sweep that travels left-to-right
 * over a dark base, creating a polished "breathing" loading effect.
 *
 * @param modifier Layout modifier.
 * @param height   Explicit height for the placeholder block.
 * @param shape    Corner shape — defaults to thumbnail corners.
 */
@Composable
fun ShimmerPlaceholder(
    modifier: Modifier = Modifier,
    height: Dp = 120.dp,
    shape: Shape = IrisCorners.Thumbnail,
) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateX by transition.animateFloat(
        initialValue = -300f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmerTranslateX",
    )

    val shimmerBrush = Brush.linearGradient(
        colors = listOf(
            IrisColors.ShimmerBase,
            IrisColors.ShimmerHighlight,
            IrisColors.ShimmerBase,
        ),
        start = Offset(translateX, 0f),
        end = Offset(translateX + 300f, 0f),
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(shimmerBrush)
            .testTag("shimmer_placeholder"),
    )
}

// ── Previews ──────────────────────────────────────────────────────

@Preview(showBackground = true, backgroundColor = 0xFF070A13)
@Composable
private fun ShimmerPlaceholderPreview() {
    IrisTheme {
        ShimmerPlaceholder(height = 160.dp)
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF070A13)
@Composable
private fun ShimmerPlaceholderRoundedPreview() {
    IrisTheme {
        ShimmerPlaceholder(
            height = 48.dp,
            shape = RoundedCornerShape(24.dp),
        )
    }
}
