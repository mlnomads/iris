package com.example.iris.widgets.match_badge.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.iris.app.theme.IrisColors
import com.example.iris.app.theme.IrisCorners
import com.example.iris.app.theme.IrisTheme
import java.util.Locale

/**
 * Match Badge — raw cosine similarity score overlay for image thumbnails.
 *
 * Displays a compact raw similarity score badge color-coded by confidence:
 * • ≥ 0.28 → Cyan (high confidence)
 * • 0.18 - 0.27 → Amber (medium)
 * • < 0.18 → Grey (low)
 *
 * Animates on appear with an overshoot spring for a premium pop-in feel.
 *
 * @param score    Match score as a raw float cosine similarity in [-1, 1] range.
 * @param modifier Layout modifier (typically placed at bottom-end of thumbnail).
 */
@Composable
fun MatchBadge(
    score: Float,
    modifier: Modifier = Modifier,
) {
    val badgeColor = when {
        score >= 0.28f -> IrisColors.BadgeHigh
        score >= 0.18f -> IrisColors.BadgeMedium
        else -> IrisColors.BadgeLow
    }

    // Overshoot spring animation on appear
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }

    val scale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "matchBadgeScale",
    )

    val formattedScore = String.format(Locale.US, "%.2f", score)

    Box(
        modifier = modifier
            .scale(scale)
            .clip(IrisCorners.Badge)
            .background(badgeColor.copy(alpha = 0.9f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .testTag("match_badge_$formattedScore"),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = formattedScore,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (score >= 0.18f) IrisColors.PrimaryBackground else IrisColors.TextPrimary,
        )
    }
}

// ── Previews ──────────────────────────────────────────────────────

@Preview(showBackground = true, backgroundColor = 0xFF070A13)
@Composable
private fun MatchBadgeHighPreview() {
    IrisTheme {
        MatchBadge(score = 0.32f, modifier = Modifier.padding(8.dp))
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF070A13)
@Composable
private fun MatchBadgeMediumPreview() {
    IrisTheme {
        MatchBadge(score = 0.22f, modifier = Modifier.padding(8.dp))
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF070A13)
@Composable
private fun MatchBadgeLowPreview() {
    IrisTheme {
        MatchBadge(score = 0.12f, modifier = Modifier.padding(8.dp))
    }
}
