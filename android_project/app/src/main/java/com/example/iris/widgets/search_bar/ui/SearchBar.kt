package com.example.iris.widgets.search_bar.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.iris.app.theme.IrisColors
import com.example.iris.app.theme.IrisCorners
import com.example.iris.app.theme.IrisTheme

/**
 * Iris Search Bar — glassmorphic search input.
 *
 * Features:
 * • Semi-transparent backdrop with glass border
 * • Leading search icon, trailing clear button
 * • Bottom accent line animates to Active Cyan when focused
 * • IME search action triggers [onSearch]
 *
 * @param query       Current query text.
 * @param onQueryChange Callback for text changes.
 * @param onSearch    Callback when search is triggered (IME action or enter).
 * @param placeholder Hint text displayed when query is empty.
 * @param modifier    Layout modifier.
 */
@Composable
fun IrisSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search your photos…",
) {
    val focusManager = LocalFocusManager.current
    var isFocused by remember { mutableStateOf(false) }

    // Animated accent line color
    val accentColor by animateColorAsState(
        targetValue = if (isFocused) IrisColors.ActiveCyan else IrisColors.GlassBorder,
        animationSpec = tween(250),
        label = "searchBarAccent",
    )

    val borderColor by animateColorAsState(
        targetValue = if (isFocused) IrisColors.ActiveCyan.copy(alpha = 0.4f) else IrisColors.GlassBorder,
        animationSpec = tween(250),
        label = "searchBarBorder",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("iris_search_bar"),
    ) {
        // Glass container
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(IrisCorners.SearchBar)
                .background(IrisColors.GlassSurface)
                .border(1.dp, borderColor, IrisCorners.SearchBar),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Search icon
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = if (isFocused) IrisColors.ActiveCyan else IrisColors.TextSecondary,
                    modifier = Modifier.size(20.dp),
                )

                Spacer(modifier = Modifier.width(12.dp))

                // Text field
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = IrisColors.TextDisabled,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isFocused = it.isFocused }
                            .testTag("search_text_field"),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = IrisColors.TextPrimary,
                        ),
                        singleLine = true,
                        cursorBrush = SolidColor(IrisColors.ActiveCyan),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                onSearch()
                                focusManager.clearFocus()
                            },
                        ),
                    )
                }

                // Clear button
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("search_clear_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = IrisColors.TextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Bottom accent line
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(accentColor),
            )
        }
    }
}

// ── Previews ──────────────────────────────────────────────────────

@Preview(showBackground = true, backgroundColor = 0xFF070A13)
@Composable
private fun SearchBarEmptyPreview() {
    IrisTheme {
        IrisSearchBar(
            query = "",
            onQueryChange = {},
            onSearch = {},
            modifier = Modifier.padding(vertical = 16.dp),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF070A13)
@Composable
private fun SearchBarWithTextPreview() {
    IrisTheme {
        IrisSearchBar(
            query = "sunset over mountains",
            onQueryChange = {},
            onSearch = {},
            modifier = Modifier.padding(vertical = 16.dp),
        )
    }
}
