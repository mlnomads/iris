package com.example.iris.widgets.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.iris.app.theme.IrisColors
import com.example.iris.app.theme.IrisCorners
import com.example.iris.app.theme.IrisTheme

/**
 * Glassmorphic Card — frosted glass container.
 *
 * Emulates the glassmorphism effect with:
 * • Semi-transparent background fill
 * • Subtle 1px white-alpha border
 * • Background blur (rendered by the system compositor)
 *
 * @param modifier    Layout modifier.
 * @param shape       Corner shape — default card corners (16 dp).
 * @param blurRadius  Backdrop blur radius in dp.
 * @param fillColor   Background fill — override for different opacity levels.
 * @param borderColor Border tint color.
 * @param content     Composable content inside the card.
 */
@Composable
fun GlassmorphicCard(
    modifier: Modifier = Modifier,
    shape: Shape = IrisCorners.Card,
    blurRadius: Dp = 24.dp,
    fillColor: Color = IrisColors.GlassSurface,
    borderColor: Color = IrisColors.GlassBorder,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(shape)
            .blur(blurRadius)
            .background(fillColor, shape)
            .border(width = 1.dp, color = borderColor, shape = shape)
            .testTag("glassmorphic_card"),
    ) {
        // Inner container without blur so children render crisply
        Box(
            modifier = Modifier.background(Color.Transparent),
        ) {
            content()
        }
    }
}

/**
 * Variant with a subtle gradient overlay for extra depth.
 */
@Composable
fun GlassmorphicGradientCard(
    modifier: Modifier = Modifier,
    shape: Shape = IrisCorners.Card,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        IrisColors.GlassSurface,
                        IrisColors.GlassSurfaceStrong,
                    ),
                ),
                shape = shape,
            )
            .border(width = 1.dp, color = IrisColors.GlassBorder, shape = shape)
            .testTag("glassmorphic_gradient_card"),
    ) {
        content()
    }
}

// ── Previews ──────────────────────────────────────────────────────

@Preview(showBackground = true, backgroundColor = 0xFF070A13)
@Composable
private fun GlassmorphicCardPreview() {
    IrisTheme {
        GlassmorphicCard(
            modifier = Modifier.padding(16.dp),
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = "Frosted Glass",
                    style = MaterialTheme.typography.titleMedium,
                    color = IrisColors.TextPrimary,
                )
                Text(
                    text = "Deep-space glassmorphism",
                    style = MaterialTheme.typography.bodyMedium,
                    color = IrisColors.TextSecondary,
                )
            }
        }
    }
}
