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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.LutMetadata
import com.example.ui.components.PrecisionAdjustmentSlider
import com.example.ui.theme.DuskTheme
import com.example.ui.theme.NumericValueStyle

@Composable
fun CubeLutPanel(
    luts: List<LutMetadata>,
    lutPreviews: Map<String, Bitmap>,
    selectedLutId: String?,
    intensity: Float,
    hapticsEnabled: Boolean,
    onRequestPreviews: () -> Unit,
    onImportClick: () -> Unit,
    onSelectLut: (String?) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onIntensityReset: () -> Unit,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
    onRenameLut: (id: String, newName: String) -> Unit,
    onDeleteLut: (id: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DuskTheme.colors
    var renamingLut by remember { mutableStateOf<LutMetadata?>(null) }
    var deletingLut by remember { mutableStateOf<LutMetadata?>(null) }

    LaunchedEffect(luts) {
        if (luts.isNotEmpty()) onRequestPreviews()
    }

    val activeLut = remember(luts, selectedLutId) { luts.find { it.id == selectedLutId } }

    Column(modifier = modifier.fillMaxWidth()) {
        if (luts.isEmpty()) {
            // Restrained darkroom empty state with direct zero-permission .cube picker button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Outlined.ViewInAr,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "3D Cinema LUTs (.cube)",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary
                    )
                }
                Text(
                    text = "Import standard Adobe/Iridas .cube 3D tables (17³, 33³, 65³) for film-print and cinema color emulation.",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = colors.textSecondary
                )
                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = onImportClick,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("lut_import_empty_btn")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import .cube LUT", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }
        } else {
            // Header row: count + rename/delete active LUT + Import button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = activeLut?.let { "${it.name.uppercase()}  ·  ${it.size}³" } ?: "${luts.size} IMPORTED .CUBE LUTS",
                    style = NumericValueStyle.copy(fontSize = 10.sp, letterSpacing = 1.0.sp),
                    color = if (activeLut != null) colors.accent else colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (activeLut != null) {
                        IconButton(onClick = { renamingLut = activeLut }) {
                            Icon(Icons.Outlined.Edit, "Rename LUT", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { deletingLut = activeLut }) {
                            Icon(Icons.Outlined.Delete, "Delete LUT", tint = colors.danger.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
                        }
                    }
                    OutlinedButton(
                        onClick = onImportClick,
                        shape = RoundedCornerShape(100.dp),
                        border = androidx.compose.foundation.BorderStroke(0.7.dp, colors.border),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier
                            .testTag("lut_import_btn")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, tint = colors.accent, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Import", color = colors.textPrimary, fontSize = 11.5.sp)
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Horizontal LUT preview cards
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .width(64.dp)
                            .clickable { onSelectLut(null) },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.surfaceSecondary)
                                .border(
                                    width = if (selectedLutId == null) 1.6.dp else 0.5.dp,
                                    color = if (selectedLutId == null) colors.accent else colors.border,
                                    shape = RoundedCornerShape(6.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("NONE", style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp), color = colors.textSecondary)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Off", style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp), color = colors.textSecondary)
                    }
                }
                items(luts, key = { it.id }) { lut ->
                    val isSel = selectedLutId == lut.id
                    val thumb = lutPreviews[lut.id]
                    Column(
                        modifier = Modifier
                            .width(68.dp)
                            .clickable { onSelectLut(lut.id) }
                            .testTag("lut_card_${lut.id}"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.surfaceSecondary)
                                .border(
                                    width = if (isSel) 1.8.dp else 0.5.dp,
                                    color = if (isSel) colors.accent else colors.border,
                                    shape = RoundedCornerShape(6.dp)
                                )
                        ) {
                            if (thumb != null) {
                                Image(
                                    bitmap = thumb.asImageBitmap(),
                                    contentDescription = lut.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    Icons.Outlined.ViewInAr,
                                    contentDescription = null,
                                    tint = colors.textMuted,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .align(Alignment.Center)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(3.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Color(0xB3101010))
                                    .padding(horizontal = 3.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "${lut.size}³",
                                    style = NumericValueStyle.copy(fontSize = 7.5.sp),
                                    color = Color(0xFFD6C7AE)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = lut.name,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 9.5.sp),
                            color = if (isSel) colors.accent else colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (activeLut != null) {
                Spacer(Modifier.height(6.dp))
                PrecisionAdjustmentSlider(
                    label = "LUT Intensity",
                    value = intensity,
                    range = 0f..1f,
                    bipolar = false,
                    hapticsEnabled = hapticsEnabled,
                    onDragStart = onDragStart,
                    onDragEnd = onDragEnd,
                    onValueChange = onIntensityChange,
                    onReset = onIntensityReset,
                    formatValue = { "${(it * 100).toInt()}%" }
                )
            }
        }
    }

    renamingLut?.let { lut ->
        var newName by remember(lut.id) { mutableStateOf(lut.name) }
        AlertDialog(
            onDismissRequest = { renamingLut = null },
            containerColor = colors.surfaceElevated,
            title = { Text("Rename LUT", color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("LUT Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newName.isNotBlank()) {
                            onRenameLut(lut.id, newName)
                            renamingLut = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renamingLut = null }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }

    deletingLut?.let { lut ->
        AlertDialog(
            onDismissRequest = { deletingLut = null },
            containerColor = colors.surfaceElevated,
            title = { Text("Remove LUT?", color = colors.textPrimary) },
            text = { Text("Delete \"${lut.name}\" from your Duskroom LUT library?", color = colors.textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteLut(lut.id)
                        deletingLut = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.danger, contentColor = Color.White)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingLut = null }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }
}
