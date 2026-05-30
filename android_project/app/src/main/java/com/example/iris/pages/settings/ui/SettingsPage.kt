@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.iris.pages.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.outlined.ClearAll
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.iris.app.theme.IrisColors
import com.example.iris.app.theme.IrisCorners
import com.example.iris.app.theme.IrisTheme
import com.example.iris.widgets.metrics_board.ui.DefaultMetrics
import com.example.iris.widgets.metrics_board.ui.MetricsBoard

/**
 * Settings Page — configuration dashboard.
 *
 * Sections:
 * 1. **Model Configuration** — model name, thread count slider, GPU toggle
 * 2. **Database Statistics** — MetricsBoard with live stats
 * 3. **Indexing Controls** — auto-index toggle, batch size, re-index/clear
 * 4. **About** — app version and info
 *
 * @param onBack Callback to navigate back.
 */
@Composable
fun SettingsPage(
    onBack: () -> Unit,
) {
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_page"),
        containerColor = IrisColors.PrimaryBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineSmall,
                        color = IrisColors.TextPrimary,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button"),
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
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // ── Model Configuration ───────────────────────────
            ModelConfigSection()

            HorizontalDivider(color = IrisColors.Divider)

            // ── Database Statistics ───────────────────────────
            DatabaseStatsSection()

            HorizontalDivider(color = IrisColors.Divider)

            // ── Indexing Controls ─────────────────────────────
            IndexingControlsSection()

            HorizontalDivider(color = IrisColors.Divider)

            // ── About ─────────────────────────────────────────
            AboutSection()

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

// ── Sections ──────────────────────────────────────────────────────

@Composable
private fun ModelConfigSection() {
    var threadCount by remember { mutableFloatStateOf(4f) }
    var gpuEnabled by remember { mutableStateOf(false) }

    SettingsCard(title = "Model Configuration") {
        // Model info
        SettingsRow(label = "Model") {
            Text(
                text = "MobileCLIP-S2",
                style = MaterialTheme.typography.labelLarge,
                color = IrisColors.ActiveCyan,
            )
        }

        SettingsRow(label = "Size") {
            Text(
                text = "35 MB",
                style = MaterialTheme.typography.labelMedium,
                color = IrisColors.TextSecondary,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Thread slider
        Text(
            text = "Inference Threads: ${threadCount.toInt()}",
            style = MaterialTheme.typography.bodyMedium,
            color = IrisColors.TextPrimary,
        )
        Slider(
            value = threadCount,
            onValueChange = { threadCount = it },
            valueRange = 1f..8f,
            steps = 6,
            colors = SliderDefaults.colors(
                thumbColor = IrisColors.ActiveCyan,
                activeTrackColor = IrisColors.ActiveCyan,
                inactiveTrackColor = IrisColors.DeepSurface,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("thread_slider"),
        )

        // GPU toggle
        SettingsRow(label = "GPU Acceleration") {
            Switch(
                checked = gpuEnabled,
                onCheckedChange = { gpuEnabled = it },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = IrisColors.PrimaryBackground,
                    checkedTrackColor = IrisColors.ActiveCyan,
                    uncheckedThumbColor = IrisColors.TextSecondary,
                    uncheckedTrackColor = IrisColors.DeepSurface,
                ),
                modifier = Modifier.testTag("gpu_toggle"),
            )
        }
    }
}

@Composable
private fun DatabaseStatsSection() {
    Column {
        SectionHeader(title = "Database Statistics")
        Spacer(modifier = Modifier.height(12.dp))
        MetricsBoard(
            metrics = DefaultMetrics.create(
                totalImages = 2451,
                indexedImages = 2100,
                vectorDimensions = 512,
                dbSizeMb = 45.2f,
                avgQueryMs = 12,
                totalTags = 186,
            ),
        )
    }
}

@Composable
private fun IndexingControlsSection() {
    var autoIndex by remember { mutableStateOf(true) }
    var batchSize by remember { mutableFloatStateOf(32f) }

    SettingsCard(title = "Indexing Controls") {
        // Auto-index toggle
        SettingsRow(label = "Auto-Index New Photos") {
            Switch(
                checked = autoIndex,
                onCheckedChange = { autoIndex = it },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = IrisColors.PrimaryBackground,
                    checkedTrackColor = IrisColors.SuccessGreen,
                    uncheckedThumbColor = IrisColors.TextSecondary,
                    uncheckedTrackColor = IrisColors.DeepSurface,
                ),
                modifier = Modifier.testTag("auto_index_toggle"),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Batch size slider
        Text(
            text = "Batch Size: ${batchSize.toInt()}",
            style = MaterialTheme.typography.bodyMedium,
            color = IrisColors.TextPrimary,
        )
        Slider(
            value = batchSize,
            onValueChange = { batchSize = it },
            valueRange = 8f..128f,
            steps = 6,
            colors = SliderDefaults.colors(
                thumbColor = IrisColors.ActiveCyan,
                activeTrackColor = IrisColors.ActiveCyan,
                inactiveTrackColor = IrisColors.DeepSurface,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("batch_size_slider"),
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Action buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = { /* Re-index */ },
                colors = ButtonDefaults.buttonColors(
                    containerColor = IrisColors.ActiveCyan,
                    contentColor = IrisColors.PrimaryBackground,
                ),
                shape = IrisCorners.Button,
                modifier = Modifier
                    .weight(1f)
                    .testTag("reindex_button"),
            ) {
                Icon(Icons.Outlined.Refresh, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Re-Index", style = MaterialTheme.typography.labelLarge)
            }

            OutlinedButton(
                onClick = { /* Clear */ },
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = IrisColors.ExcitationPink,
                ),
                shape = IrisCorners.Button,
                modifier = Modifier
                    .weight(1f)
                    .testTag("clear_button"),
            ) {
                Icon(Icons.Outlined.DeleteSweep, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Clear DB", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun AboutSection() {
    SettingsCard(title = "About") {
        SettingsRow(label = "Version") {
            Text(
                text = "1.0.0-beta",
                style = MaterialTheme.typography.labelMedium,
                color = IrisColors.TextSecondary,
            )
        }
        SettingsRow(label = "Engine") {
            Text(
                text = "ObjectBox + ONNX",
                style = MaterialTheme.typography.labelMedium,
                color = IrisColors.TextSecondary,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Iris — On-device semantic image search powered by CLIP embeddings and vector similarity.",
            style = MaterialTheme.typography.bodySmall,
            color = IrisColors.TextDisabled,
        )
    }
}

// ── Reusable Settings Components ──────────────────────────────────

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = IrisColors.TextPrimary,
    )
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(IrisCorners.Card)
            .background(IrisColors.GlassSurface)
            .border(1.dp, IrisColors.GlassBorder, IrisCorners.Card)
            .padding(20.dp)
            .testTag("settings_card_$title"),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = IrisColors.TextPrimary,
        )
        Spacer(modifier = Modifier.height(16.dp))
        content()
    }
}

@Composable
private fun SettingsRow(
    label: String,
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = IrisColors.TextSecondary,
        )
        trailing()
    }
}

// ── Previews ──────────────────────────────────────────────────────

@Preview(showBackground = true, backgroundColor = 0xFF070A13, showSystemUi = true)
@Composable
private fun SettingsPagePreview() {
    IrisTheme {
        SettingsPage(onBack = {})
    }
}
