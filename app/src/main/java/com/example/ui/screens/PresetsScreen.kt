package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DuskPreset
import com.example.data.model.EditConfig
import com.example.data.model.PresetCategory
import com.example.engine.ImageProcessor
import com.example.ui.components.DuskPillChip
import com.example.ui.components.PrecisionAdjustmentSlider
import com.example.ui.components.SubtleBadge
import com.example.ui.theme.DuskTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PresetsScreen(
    presets: List<DuskPreset>,
    presetPreviews: Map<String, Bitmap>,
    hasLibraryMedia: Boolean,
    onRequestPreviews: (List<DuskPreset>) -> Unit,
    getRawSampleBitmap: (Int) -> Bitmap?,
    onToggleFavorite: (DuskPreset) -> Unit,
    onDuplicatePreset: (DuskPreset) -> Unit,
    onDeletePreset: (DuskPreset) -> Unit,
    onCreateCustomPreset: (name: String, description: String, category: PresetCategory, config: EditConfig) -> Unit,
    onUpdateCustomPreset: (existingId: String, name: String, description: String, category: PresetCategory, config: EditConfig) -> Unit,
    onApplyPresetToPhoto: (DuskPreset, Float) -> Unit,
    onPickPhotoWithPreset: (DuskPreset) -> Unit,
    contentPadding: PaddingValues = PaddingValues()
) {
    val colors = DuskTheme.colors
    var selectedCategory by remember { mutableStateOf(PresetCategory.ALL) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var inspectingPreset by remember { mutableStateOf<DuskPreset?>(null) }
    var editingPreset by remember { mutableStateOf<DuskPreset?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    LaunchedEffect(presets) {
        onRequestPreviews(presets)
    }

    val filtered = remember(presets, selectedCategory, favoritesOnly, searchQuery) {
        presets.filter { preset ->
            val catMatch = selectedCategory == PresetCategory.ALL ||
                (selectedCategory == PresetCategory.CUSTOM && preset.isCustom) ||
                preset.category == selectedCategory
            val favMatch = !favoritesOnly || preset.isFavorite
            val searchMatch = searchQuery.isBlank() ||
                preset.name.contains(searchQuery, ignoreCase = true) ||
                preset.description.contains(searchQuery, ignoreCase = true) ||
                preset.category.label.contains(searchQuery, ignoreCase = true)
            catMatch && favMatch && searchMatch
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(top = contentPadding.calculateTopPadding())
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Presets",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary
                )
                Text(
                    text = "${presets.size} FILM EMULSIONS & LOOKS",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp, letterSpacing = 1.4.sp),
                    color = colors.textMuted
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { favoritesOnly = !favoritesOnly }, modifier = Modifier.testTag("presets_fav_filter")) {
                    Icon(
                        if (favoritesOnly) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Filter favourites",
                        tint = if (favoritesOnly) colors.accent else colors.textSecondary
                    )
                }
                IconButton(onClick = { showSearch = !showSearch }, modifier = Modifier.testTag("presets_search_btn")) {
                    Icon(
                        Icons.Outlined.Search,
                        contentDescription = "Search presets",
                        tint = if (showSearch) colors.accent else colors.textSecondary
                    )
                }
                IconButton(onClick = { showCreateDialog = true }, modifier = Modifier.testTag("presets_create_btn")) {
                    Icon(Icons.Outlined.Add, contentDescription = "Create custom preset", tint = colors.accent)
                }
            }
        }

        AnimatedVisibility(visible = showSearch) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search film stocks, tones…", color = colors.textMuted) },
                singleLine = true,
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear", tint = colors.textSecondary)
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.surfaceSecondary,
                    unfocusedContainerColor = colors.surfaceSecondary,
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.border,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
            )
        }

        // Category pills
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(PresetCategory.entries) { cat ->
                DuskPillChip(
                    label = cat.label,
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat }
                )
            }
        }

        // 2-column preset gallery
        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text("No presets match this filter.", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 4.dp,
                    bottom = contentPadding.calculateBottomPadding() + 24.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(filtered, key = { it.id }) { preset ->
                    PresetGalleryCard(
                        preset = preset,
                        previewBitmap = presetPreviews[preset.id],
                        onClick = { inspectingPreset = preset },
                        onToggleFavorite = { onToggleFavorite(preset) }
                    )
                }
            }
        }
    }

    // Live Preset Preview Sheet
    inspectingPreset?.let { preset ->
        var intensity by remember(preset.id) { mutableFloatStateOf(1.0f) }
        var showOriginal by remember(preset.id) { mutableStateOf(false) }
        var rawBmp by remember(preset.id) { mutableStateOf<Bitmap?>(null) }
        var liveBmp by remember(preset.id) { mutableStateOf(presetPreviews[preset.id]) }

        LaunchedEffect(preset.id, intensity) {
            val base = rawBmp ?: withContext(Dispatchers.Default) { getRawSampleBitmap(preset.sampleType) }.also { rawBmp = it } ?: return@LaunchedEffect
            val rendered = withContext(Dispatchers.Default) {
                ImageProcessor.process(
                    source = base,
                    config = EditConfig().blendedWithPreset(preset.config, intensity, preset.id),
                    applyCrop = false,
                    isPreview = true
                )
            }
            liveBmp = rendered
        }

        ModalBottomSheet(
            onDismissRequest = { inspectingPreset = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.surface,
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(vertical = 12.dp)
                        .width(36.dp)
                        .height(3.5.dp)
                        .clip(CircleShape)
                        .background(colors.border)
                )
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 28.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.background)
                        .border(0.75.dp, colors.border.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                ) {
                    val displayed = if (showOriginal) rawBmp else liveBmp
                    displayed?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = preset.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (preset.isPro) SubtleBadge("PRO", color = Color(0xFFD6C7AE), bgColor = Color(0xB3141414))
                        if (preset.isCustom) SubtleBadge("CUSTOM", color = Color(0xFFF5F5F2), bgColor = Color(0xB3141414))
                    }
                    // Liquid glass Original / Graded toggle pill
                    com.example.ui.components.DuskGlassSurface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(100.dp))
                            .clickable { showOriginal = !showOriginal },
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Text(
                            text = if (showOriginal) "ORIGINAL" else "GRADED · ${(intensity * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.5.sp, letterSpacing = 1.1.sp),
                            color = if (showOriginal) Color(0xFFF5F5F2) else colors.accent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = preset.name,
                            style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 1.4.sp),
                            color = colors.textPrimary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = preset.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    IconButton(onClick = { onToggleFavorite(preset) }) {
                        Icon(
                            if (preset.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favourite preset",
                            tint = if (preset.isFavorite) colors.accent else colors.textSecondary
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                PrecisionAdjustmentSlider(
                    label = "Intensity",
                    value = intensity,
                    range = 0f..1.5f,
                    bipolar = false,
                    onValueChange = { intensity = it },
                    onReset = { intensity = 1f },
                    formatValue = { "${(it * 100).toInt()}%" }
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onDuplicatePreset(preset)
                            inspectingPreset = null
                        },
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(0.8.dp, colors.border),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Outlined.ContentCopy, null, tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                    }
                    if (preset.isCustom) {
                        OutlinedButton(
                            onClick = {
                                editingPreset = preset
                                inspectingPreset = null
                            },
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(0.8.dp, colors.border),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Edit, "Edit preset", tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                        }
                        OutlinedButton(
                            onClick = {
                                onDeletePreset(preset)
                                inspectingPreset = null
                            },
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(0.8.dp, colors.danger.copy(alpha = 0.5f)),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Delete, "Delete preset", tint = colors.danger, modifier = Modifier.size(16.dp))
                        }
                    }
                    Button(
                        onClick = {
                            val chosen = preset
                            val chosenInt = intensity
                            inspectingPreset = null
                            if (hasLibraryMedia) onApplyPresetToPhoto(chosen, chosenInt)
                            else onPickPhotoWithPreset(chosen)
                        },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("preset_apply_btn")
                    ) {
                        Text(
                            text = if (hasLibraryMedia) "Apply to Photo" else "Choose Photo",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var exposure by remember { mutableFloatStateOf(0.1f) }
        var contrast by remember { mutableFloatStateOf(0.12f) }
        var warmth by remember { mutableFloatStateOf(0.15f) }
        var grain by remember { mutableFloatStateOf(0.18f) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = colors.surfaceElevated,
            title = { Text("New Custom Preset", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Preset Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Short Description") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    PrecisionAdjustmentSlider(
                        label = "Exposure",
                        value = exposure,
                        range = -1.5f..1.5f,
                        onValueChange = { exposure = it },
                        onReset = { exposure = 0f },
                        formatValue = { "%+.2f EV".format(it) },
                        modifier = Modifier.padding(horizontal = 0.dp)
                    )
                    PrecisionAdjustmentSlider(
                        label = "Contrast",
                        value = contrast,
                        range = -1f..1f,
                        onValueChange = { contrast = it },
                        onReset = { contrast = 0f },
                        modifier = Modifier.padding(horizontal = 0.dp)
                    )
                    PrecisionAdjustmentSlider(
                        label = "Warmth",
                        value = warmth,
                        range = -1f..1f,
                        onValueChange = { warmth = it },
                        onReset = { warmth = 0f },
                        modifier = Modifier.padding(horizontal = 0.dp)
                    )
                    PrecisionAdjustmentSlider(
                        label = "Grain",
                        value = grain,
                        range = 0f..1f,
                        bipolar = false,
                        onValueChange = { grain = it },
                        onReset = { grain = 0f },
                        formatValue = { "${(it * 100).toInt()}%" },
                        modifier = Modifier.padding(horizontal = 0.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onCreateCustomPreset(
                                name,
                                desc,
                                PresetCategory.CUSTOM,
                                EditConfig(exposure = exposure, contrast = contrast, temperature = warmth, grain = grain)
                            )
                            showCreateDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) {
                    Text("Save Preset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    editingPreset?.let { preset ->
        var name by remember(preset.id) { mutableStateOf(preset.name) }
        var desc by remember(preset.id) { mutableStateOf(preset.description) }
        var exposure by remember(preset.id) { mutableFloatStateOf(preset.config.exposure) }
        var contrast by remember(preset.id) { mutableFloatStateOf(preset.config.contrast) }
        var warmth by remember(preset.id) { mutableFloatStateOf(preset.config.temperature) }
        var grain by remember(preset.id) { mutableFloatStateOf(preset.config.grain) }

        AlertDialog(
            onDismissRequest = { editingPreset = null },
            containerColor = colors.surfaceElevated,
            title = { Text("Edit Custom Preset", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Preset Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Short Description") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    PrecisionAdjustmentSlider(
                        label = "Exposure",
                        value = exposure,
                        range = -1.5f..1.5f,
                        onValueChange = { exposure = it },
                        onReset = { exposure = 0f },
                        formatValue = { "%+.2f EV".format(it) },
                        modifier = Modifier.padding(horizontal = 0.dp)
                    )
                    PrecisionAdjustmentSlider(
                        label = "Contrast",
                        value = contrast,
                        range = -1f..1f,
                        onValueChange = { contrast = it },
                        onReset = { contrast = 0f },
                        modifier = Modifier.padding(horizontal = 0.dp)
                    )
                    PrecisionAdjustmentSlider(
                        label = "Warmth",
                        value = warmth,
                        range = -1f..1f,
                        onValueChange = { warmth = it },
                        onReset = { warmth = 0f },
                        modifier = Modifier.padding(horizontal = 0.dp)
                    )
                    PrecisionAdjustmentSlider(
                        label = "Grain",
                        value = grain,
                        range = 0f..1f,
                        bipolar = false,
                        onValueChange = { grain = it },
                        onReset = { grain = 0f },
                        formatValue = { "${(it * 100).toInt()}%" },
                        modifier = Modifier.padding(horizontal = 0.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onUpdateCustomPreset(
                                preset.id,
                                name,
                                desc,
                                preset.category,
                                preset.config.copy(exposure = exposure, contrast = contrast, temperature = warmth, grain = grain)
                            )
                            editingPreset = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) {
                    Text("Update")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingPreset = null }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun PresetGalleryCard(
    preset: DuskPreset,
    previewBitmap: Bitmap?,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val colors = DuskTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("preset_card_${preset.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 5f)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.surfaceSecondary)
                .border(0.6.dp, colors.border.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
        ) {
            if (previewBitmap != null) {
                Image(
                    bitmap = previewBitmap.asImageBitmap(),
                    contentDescription = preset.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(52.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC0D0D0D))))
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (preset.isPro) SubtleBadge("PRO", color = Color(0xFFD6C7AE), bgColor = Color(0xBF141414))
                if (preset.isCustom) SubtleBadge("CUSTOM", color = Color(0xFFF5F5F2), bgColor = Color(0xBF141414))
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                Icon(
                    if (preset.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Favourite ${preset.name}",
                    tint = if (preset.isFavorite) colors.accent else Color(0xCCF5F5F2),
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = preset.name,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 11.5.sp,
                    letterSpacing = 1.2.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Color(0xFFF5F5F2),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 10.dp, vertical = 9.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = preset.category.label.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp, letterSpacing = 1.1.sp),
            color = colors.textMuted,
            maxLines = 1
        )
    }
}
