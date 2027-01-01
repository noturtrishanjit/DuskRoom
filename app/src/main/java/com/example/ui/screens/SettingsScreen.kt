package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ExportFormat
import com.example.data.model.ExportResolution
import com.example.data.prefs.UserPrefs
import com.example.ui.DuskroomViewModel
import com.example.ui.StorageStats
import com.example.ui.components.DuskPillChip
import com.example.ui.components.DuskWordmark
import com.example.ui.components.PrecisionAdjustmentSlider
import com.example.ui.components.SectionDividerLabel
import com.example.ui.components.SubtleBadge
import com.example.ui.theme.DuskTheme
import com.example.ui.theme.NumericValueStyle
import com.example.ui.theme.ThemeMode

@Composable
fun SettingsScreen(
    prefs: UserPrefs,
    storageStats: StorageStats,
    onRefreshStorage: () -> Unit,
    onClearCache: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetExportFormat: (ExportFormat) -> Unit,
    onSetExportQuality: (Int) -> Unit,
    onSetExportResolution: (ExportResolution) -> Unit,
    onSetVideoQuality: (String) -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    contentPadding: PaddingValues = PaddingValues()
) {
    val colors = DuskTheme.colors
    var showProInfo by remember { mutableStateOf(false) }
    var showPrivacyInfo by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { onRefreshStorage() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 10.dp,
            bottom = contentPadding.calculateBottomPadding() + 36.dp
        )
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Text("Settings", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                Text(
                    text = "PREFERENCES, EXPORT & PRIVACY",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp, letterSpacing = 1.4.sp),
                    color = colors.textMuted
                )
            }
            Spacer(Modifier.height(20.dp))
        }

        // DUSKROOM PRO readiness banner (honest, no simulated billing)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surfaceSecondary)
                    .border(0.7.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .clickable { showProInfo = true }
                    .padding(18.dp)
                    .testTag("settings_pro_banner")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DuskWordmark(showMark = true)
                    SubtleBadge("PRO")
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Complete preset collection, advanced curves, selective masking, and high-bitrate export controls.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            Spacer(Modifier.height(26.dp))
        }

        // Appearance
        item {
            SectionDividerLabel(title = "Appearance")
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DuskPillChip("Dark", prefs.themeMode == ThemeMode.DARK, { onSetThemeMode(ThemeMode.DARK) }, modifier = Modifier.testTag("theme_dark"))
                DuskPillChip("Light", prefs.themeMode == ThemeMode.LIGHT, { onSetThemeMode(ThemeMode.LIGHT) }, modifier = Modifier.testTag("theme_light"))
                DuskPillChip("System", prefs.themeMode == ThemeMode.SYSTEM, { onSetThemeMode(ThemeMode.SYSTEM) }, modifier = Modifier.testTag("theme_system"))
            }
            Spacer(Modifier.height(26.dp))
        }

        // Export Defaults
        item {
            SectionDividerLabel(title = "Export Preferences")
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Default Image Format",
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExportFormat.entries.forEach { f ->
                    DuskPillChip(f.label, prefs.exportFormat == f, { onSetExportFormat(f) })
                }
            }
            Spacer(Modifier.height(14.dp))
            PrecisionAdjustmentSlider(
                label = "Image Quality",
                value = prefs.exportQuality.toFloat(),
                range = 50f..100f,
                bipolar = false,
                onValueChange = { onSetExportQuality(it.toInt()) },
                onReset = { onSetExportQuality(92) },
                formatValue = { "${it.toInt()}%" }
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Default Resolution",
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(ExportResolution.entries) { res ->
                    DuskPillChip(res.label, prefs.exportResolution == res, { onSetExportResolution(res) })
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Video Export Quality",
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Standard (720p)", "High (1080p)").forEach { q ->
                    DuskPillChip(q, prefs.videoExportQuality == q, { onSetVideoQuality(q) })
                }
            }
            Spacer(Modifier.height(26.dp))
        }

        // Interaction & Privacy
        item {
            SectionDividerLabel(title = "Studio & Privacy")
            Spacer(Modifier.height(4.dp))
            SettingsToggleRow(
                title = "Haptic Feedback",
                subtitle = "Subtle tick when sliders cross zero",
                checked = prefs.hapticsEnabled,
                onCheckedChange = onSetHaptics
            )
            HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), thickness = 0.5.dp, color = colors.border.copy(alpha = 0.5f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showPrivacyInfo = true }
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Privacy Commitment", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Text("No automatic uploads · Zero-permission Photo Picker", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                }
                Text("View", style = MaterialTheme.typography.labelMedium, color = colors.accent)
            }
            Spacer(Modifier.height(26.dp))
        }

        // Storage Management
        item {
            SectionDividerLabel(title = "Storage")
            Spacer(Modifier.height(12.dp))
            StorageLine("Imported Originals", DuskroomViewModel.formatBytes(storageStats.originalsBytes))
            StorageLine("Thumbnails & Previews", DuskroomViewModel.formatBytes(storageStats.thumbnailsBytes))
            StorageLine("Export Cache", DuskroomViewModel.formatBytes(storageStats.cacheBytes))
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total: ${DuskroomViewModel.formatBytes(storageStats.totalBytes)}",
                    style = NumericValueStyle,
                    color = colors.textSecondary
                )
                TextButton(
                    onClick = onClearCache,
                    modifier = Modifier.testTag("settings_clear_cache")
                ) {
                    Text("Clear Export Cache", color = colors.accent)
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        // About
        item {
            SectionDividerLabel(title = "About")
            Spacer(Modifier.height(14.dp))
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Text("DUSKROOM  ·  v1.0.0", style = NumericValueStyle, color = colors.textPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Shape the light. Keep the feeling.\nBuilt for non-destructive mobile photography & film grading.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
            }
        }
    }

    if (showProInfo) {
        AlertDialog(
            onDismissRequest = { showProInfo = false },
            containerColor = colors.surfaceElevated,
            title = { Text("DUSKROOM PRO", color = colors.accent) },
            text = {
                Text(
                    "Google Play Billing is not configured in this build. All core photo editing, curves, split toning, presets, RAW DNG decoding, video trimming, and export tools are unlocked locally for testing without simulated purchases.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showProInfo = false }) {
                    Text("Close", color = colors.accent)
                }
            }
        )
    }

    if (showPrivacyInfo) {
        AlertDialog(
            onDismissRequest = { showPrivacyInfo = false },
            containerColor = colors.surfaceElevated,
            title = { Text("Offline-First Privacy", color = colors.textPrimary) },
            text = {
                Text(
                    "Duskroom never uploads your photographs or videos automatically. Media is imported using the zero-permission Android Photo Picker and copied into private app storage so originals are never overwritten.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyInfo = false }) {
                    Text("Understood", color = colors.accent)
                }
            }
        )
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = DuskTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onAccent,
                checkedTrackColor = colors.accent,
                uncheckedThumbColor = colors.textMuted,
                uncheckedTrackColor = colors.surfaceElevated,
                uncheckedBorderColor = colors.border
            )
        )
    }
}

@Composable
private fun StorageLine(label: String, value: String) {
    val colors = DuskTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        Text(value, style = NumericValueStyle, color = colors.textPrimary)
    }
}
