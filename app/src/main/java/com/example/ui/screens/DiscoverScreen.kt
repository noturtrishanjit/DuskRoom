package com.example.ui.screens

import android.graphics.Bitmap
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.DuskPreset
import com.example.data.model.PresetCatalog
import com.example.ui.components.SectionDividerLabel
import com.example.ui.components.SubtleBadge
import com.example.ui.theme.DuskTheme
import com.example.ui.theme.NumericValueStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen(
    presets: List<DuskPreset>,
    presetPreviews: Map<String, Bitmap>,
    onRequestPreviews: (List<DuskPreset>) -> Unit,
    onOpenPresetsTab: () -> Unit,
    onSelectPreset: (DuskPreset) -> Unit,
    contentPadding: PaddingValues = PaddingValues()
) {
    val colors = DuskTheme.colors
    var activeGuide by remember { mutableStateOf<PresetCatalog.EditingGuide?>(null) }
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_dusk_landscape) else null

    LaunchedEffect(presets) {
        onRequestPreviews(presets)
    }

    val presetById = remember(presets) { presets.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp
        )
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                Text(
                    text = "Discover",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary
                )
                Text(
                    text = "EDITORIAL NOTES & CURATED LOOKS",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp, letterSpacing = 1.4.sp),
                    color = colors.textMuted
                )
            }
            Spacer(Modifier.height(18.dp))
        }

        // Hero editorial feature
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(10.dp))
                    .border(0.6.dp, colors.border, RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenPresetsTab)
            ) {
                AsyncImage(
                    model = R.drawable.img_dusk_landscape,
                    contentDescription = "Golden dusk alpine landscape",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x11000000), Color(0xD90D0D0D))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp)
                ) {
                    val builtInCount = remember(presets) { presets.count { !it.isCustom }.takeIf { it > 0 } ?: 40 }
                    com.example.ui.components.DuskGlassSurface(shape = RoundedCornerShape(100.dp)) {
                        Text(
                            text = "FEATURED STUDY  ·  $builtInCount LOOKS",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp, letterSpacing = 1.1.sp),
                            color = Color(0xFFD6C7AE),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "The Art of Dusk Light",
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp),
                        color = Color(0xFFF5F5F2)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "$builtInCount original film emulations tuned for deep charcoal shadows, halation bloom, and soft sand highlights.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xCCF5F5F2)
                    )
                }
            }
            Spacer(Modifier.height(28.dp))
        }

        // Curated Collections
        item {
            SectionDividerLabel(
                title = "Curated Collections",
                trailing = {
                    Row(
                        modifier = Modifier.clickable(onClick = onOpenPresetsTab),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("All presets", style = MaterialTheme.typography.labelMedium, color = colors.accent)
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, tint = colors.accent, modifier = Modifier.size(14.dp))
                    }
                }
            )
            Spacer(Modifier.height(16.dp))
        }

        items(PresetCatalog.curatedCollections, key = { it.id }) { collection ->
            val collectionPresets = collection.presetIds.mapNotNull { presetById[it] }
            Column(modifier = Modifier.padding(bottom = 26.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = collection.subtitle,
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.5.sp, letterSpacing = 1.4.sp),
                            color = colors.accent
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = collection.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = collection.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Spacer(Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(collectionPresets, key = { "${collection.id}_${it.id}" }) { preset ->
                        val bmp = presetPreviews[preset.id]
                        Column(
                            modifier = Modifier
                                .width(126.dp)
                                .clickable { onSelectPreset(preset) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(4f / 5f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.surfaceSecondary)
                                    .border(0.5.dp, colors.border, RoundedCornerShape(8.dp))
                            ) {
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = preset.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = preset.name,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 10.5.sp,
                                    letterSpacing = 1.0.sp
                                ),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Editing Guides
        item {
            SectionDividerLabel(title = "Darkroom Guides")
            Spacer(Modifier.height(10.dp))
        }

        items(PresetCatalog.editingGuides, key = { it.id }) { guide ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { activeGuide = guide }
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surfaceSecondary)
                        .border(0.5.dp, colors.border, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.MenuBook, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = guide.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = guide.readTime,
                            style = NumericValueStyle.copy(fontSize = 10.sp),
                            color = colors.textMuted
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = guide.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 20.dp),
                thickness = 0.5.dp,
                color = colors.border.copy(alpha = 0.6f)
            )
        }
    }

    activeGuide?.let { guide ->
        ModalBottomSheet(
            onDismissRequest = { activeGuide = null },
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
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 32.dp)
            ) {
                Text(
                    text = "DARKROOM GUIDE  ·  ${guide.readTime.uppercase()}",
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.4.sp),
                    color = colors.accent
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = guide.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = guide.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                Spacer(Modifier.height(18.dp))
                guide.steps.forEachIndexed { idx, step ->
                    Row(
                        modifier = Modifier.padding(vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "0${idx + 1}",
                            style = NumericValueStyle,
                            color = colors.accent
                        )
                        Text(
                            text = step,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary
                        )
                    }
                }
                val recPreset = presetById[guide.recommendedPresetId]
                if (recPreset != null) {
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = {
                            activeGuide = null
                            onSelectPreset(recPreset)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                    ) {
                        Text("Try ${recPreset.name}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
                    }
                }
            }
        }
    }
}
