package com.example.iris.widgets.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.iris.app.theme.IrisColors
import com.example.iris.app.theme.IrisCorners
import com.example.iris.app.theme.IrisTheme

/**
 * Category Chip Row — horizontal scrollable filter chips.
 *
 * Displays category labels as pill-shaped filter chips.
 * Only one chip can be selected at a time; tap toggles.
 *
 * @param categories     List of category labels.
 * @param selectedIndex  Currently selected index (-1 = none).
 * @param onSelected     Callback when a chip is tapped.
 * @param modifier       Layout modifier.
 */
@Composable
fun CategoryChipRow(
    categories: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("category_chip_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        categories.forEachIndexed { index, label ->
            val isSelected = index == selectedIndex

            val containerColor by animateColorAsState(
                targetValue = if (isSelected) IrisColors.ActiveCyan.copy(alpha = 0.15f)
                else Color.Transparent,
                animationSpec = tween(250),
                label = "chipBg_$index",
            )
            val borderColor by animateColorAsState(
                targetValue = if (isSelected) IrisColors.ActiveCyan
                else IrisColors.GlassBorder,
                animationSpec = tween(250),
                label = "chipBorder_$index",
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) IrisColors.ActiveCyan
                else IrisColors.TextSecondary,
                animationSpec = tween(250),
                label = "chipText_$index",
            )

            FilterChip(
                selected = isSelected,
                onClick = { onSelected(if (isSelected) -1 else index) },
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = textColor,
                    )
                },
                shape = IrisCorners.Chip,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = containerColor,
                    selectedContainerColor = containerColor,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    borderColor = borderColor,
                    selectedBorderColor = borderColor,
                    enabled = true,
                    selected = isSelected,
                ),
                modifier = Modifier.testTag("category_chip_$index"),
            )
        }
    }
}

/** Default category presets used across the app. */
object IrisCategories {
    val defaults = listOf("All", "Nature", "Food", "Documents", "People", "Architecture")
}

// ── Previews ──────────────────────────────────────────────────────

@Preview(showBackground = true, backgroundColor = 0xFF070A13)
@Composable
private fun CategoryChipRowPreview() {
    IrisTheme {
        var selected by remember { mutableIntStateOf(0) }
        CategoryChipRow(
            categories = IrisCategories.defaults,
            selectedIndex = selected,
            onSelected = { selected = it },
        )
    }
}
