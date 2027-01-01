package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.Details
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.Grain
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.Tonality
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CropAspectRatio
import com.example.data.model.CropConfig
import com.example.data.model.DuskPreset
import com.example.data.model.EditConfig
import com.example.data.model.ExportFormat
import com.example.data.model.ExportResolution
import com.example.data.model.HslChannel
import com.example.data.model.MaskStroke
import com.example.data.model.MaskTarget
import com.example.data.model.PresetCategory
import com.example.data.prefs.UserPrefs
import com.example.engine.ExportResult
import com.example.engine.HistogramData
import com.example.engine.LutMetadata
import com.example.ui.DuskroomViewModel
import com.example.ui.EditorSessionState
import com.example.ui.components.DuskGlassSurface
import com.example.ui.components.DuskHistogramView
import com.example.ui.components.DuskPillChip
import com.example.ui.components.PrecisionAdjustmentSlider
import com.example.ui.theme.DuskTheme
import com.example.ui.theme.DuskroomTheme
import com.example.ui.theme.NumericValueStyle
import kotlin.math.max

private enum class EditorCategory(val label: String, val icon: ImageVector) {
    PRESETS("Presets", Icons.Outlined.AutoAwesome),
    LUTS("LUTs", Icons.Outlined.ViewInAr),
    LIGHT("Light", Icons.Outlined.WbSunny),
    COLOR("Colour", Icons.Outlined.Palette),
    HSL("HSL", Icons.Outlined.ColorLens),
    GRADE("Grade", Icons.Outlined.Tonality),
    CURVES("Curves", Icons.Outlined.ShowChart),
    DETAIL("Detail", Icons.Outlined.Details),
    EFFECTS("Effects", Icons.Outlined.Grain),
    CROP("Crop", Icons.Outlined.Crop),
    MASK("Mask", Icons.Outlined.Brush)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoEditorScreen(
    state: EditorSessionState,
    baseBitmap: Bitmap?,
    previewBitmap: Bitmap?,
    histogram: HistogramData,
    originalHistogram: HistogramData,
    presets: List<DuskPreset>,
    presetPreviews: Map<String, Bitmap>,
    importedLuts: List<LutMetadata>,
    lutPreviews: Map<String, Bitmap>,
    prefs: UserPrefs,
    isExporting: Boolean,
    exportResult: ExportResult?,
    hasCopiedEdits: Boolean,
    onRequestPresetPreviews: (List<DuskPreset>) -> Unit,
    onRequestLutPreviews: () -> Unit,
    onImportCubeLut: (Uri) -> Unit,
    onRenameLut: (id: String, newName: String) -> Unit,
    onDeleteLut: (id: String) -> Unit,
    onBack: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onResetAll: () -> Unit,
    onAutoTone: () -> Unit,
    onCopyEdits: () -> Unit,
    onPasteEdits: () -> Unit,
    onBeginGesture: () -> Unit,
    onCommitGesture: () -> Unit,
    onUpdateConfig: ((EditConfig) -> EditConfig, recordUndo: Boolean, interactive: Boolean) -> Unit,
    onApplyPreset: (DuskPreset, Float) -> Unit,
    onSaveProject: (String?) -> Unit,
    onSaveCustomPreset: (String, String, PresetCategory, EditConfig) -> Unit,
    onExport: (ExportFormat, Int, ExportResolution) -> Unit,
    onClearExportResult: () -> Unit,
    onShareExport: (ExportResult, ExportFormat) -> Unit
) {
    // Always enforce dark workspace for accurate perceptual color editing
    DuskroomTheme(forceDark = true) {
        val colors = DuskTheme.colors

        BackHandler(onBack = onBack)

        val pickCubeLutLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) onImportCubeLut(uri)
        }

        var activeCategory by remember { mutableStateOf(EditorCategory.LIGHT) }
        var showSplitCompare by remember { mutableStateOf(false) }
        var holdOriginal by remember { mutableStateOf(false) }
        var splitFraction by remember { mutableFloatStateOf(0.5f) }
        var showHistogram by remember { mutableStateOf(true) }
        var showMoreMenu by remember { mutableStateOf(false) }
        var showExportSheet by remember { mutableStateOf(false) }
        var showSavePresetDialog by remember { mutableStateOf(false) }
        var showRenameProjectDialog by remember { mutableStateOf(false) }

        // Zoom & pan state
        var zoomScale by remember { mutableFloatStateOf(1f) }
        var panOffset by remember { mutableStateOf(Offset.Zero) }

        // Tool sub-selections
        var lightTool by remember { mutableIntStateOf(0) }
        var colorTool by remember { mutableIntStateOf(0) }
        var colorWheelTab by remember { mutableIntStateOf(0) }
        var hslBand by remember { mutableIntStateOf(0) }
        var curveChannel by remember { mutableStateOf(CurveChannel.RGB) }
        var detailTool by remember { mutableIntStateOf(0) }
        var effectTool by remember { mutableIntStateOf(0) }
        var maskIsEraser by remember { mutableStateOf(false) }
        var maskBrushRadius by remember { mutableFloatStateOf(0.08f) }
        var maskAdjustTool by remember { mutableIntStateOf(0) }
        var activeStrokePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }

        LaunchedEffect(presets) { onRequestPresetPreviews(presets) }

        val ready = state as? EditorSessionState.Ready

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            // Floating Liquid Glass Top Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DuskGlassSurface(shape = CircleShape) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_btn")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                    }
                }

                DuskGlassSurface(shape = RoundedCornerShape(100.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    ) {
                        IconButton(
                            onClick = { showSplitCompare = !showSplitCompare },
                            modifier = Modifier.testTag("editor_compare_btn")
                        ) {
                            Icon(
                                Icons.Outlined.Compare,
                                contentDescription = "Split screen before and after",
                                tint = if (showSplitCompare) colors.accent else colors.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = { showHistogram = !showHistogram }) {
                            Icon(
                                Icons.Outlined.BarChart,
                                contentDescription = "Toggle histogram",
                                tint = if (showHistogram) colors.accent else colors.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onUndo,
                            enabled = ready?.canUndo == true,
                            modifier = Modifier.testTag("editor_undo_btn")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.Undo,
                                contentDescription = "Undo",
                                tint = if (ready?.canUndo == true) colors.textPrimary else colors.textMuted.copy(alpha = 0.4f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onRedo,
                            enabled = ready?.canRedo == true,
                            modifier = Modifier.testTag("editor_redo_btn")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.Redo,
                                contentDescription = "Redo",
                                tint = if (ready?.canRedo == true) colors.textPrimary else colors.textMuted.copy(alpha = 0.4f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Box {
                            IconButton(onClick = { showMoreMenu = true }, modifier = Modifier.testTag("editor_more_btn")) {
                                Icon(Icons.Outlined.MoreVert, contentDescription = "More options", tint = colors.textSecondary, modifier = Modifier.size(20.dp))
                            }
                            DropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false },
                                containerColor = colors.surfaceElevated
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Auto Tone", color = colors.textPrimary) },
                                    leadingIcon = { Icon(Icons.Outlined.AutoFixHigh, null, tint = colors.accent) },
                                    onClick = {
                                        showMoreMenu = false
                                        onAutoTone()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Import .cube LUT", color = colors.textPrimary) },
                                    leadingIcon = { Icon(Icons.Outlined.ViewInAr, null, tint = colors.textSecondary) },
                                    onClick = {
                                        showMoreMenu = false
                                        activeCategory = EditorCategory.LUTS
                                        pickCubeLutLauncher.launch(arrayOf("*/*"))
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Copy Edits", color = colors.textPrimary) },
                                    leadingIcon = { Icon(Icons.Outlined.ContentCopy, null, tint = colors.textSecondary) },
                                    onClick = {
                                        showMoreMenu = false
                                        onCopyEdits()
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "Paste Edits",
                                            color = if (hasCopiedEdits) colors.textPrimary else colors.textMuted
                                        )
                                    },
                                    enabled = hasCopiedEdits,
                                    leadingIcon = {
                                        Icon(
                                            Icons.Outlined.ContentPaste,
                                            null,
                                            tint = if (hasCopiedEdits) colors.textSecondary else colors.textMuted
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        onPasteEdits()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Save Project", color = colors.textPrimary) },
                                    leadingIcon = { Icon(Icons.Outlined.Save, null, tint = colors.accent) },
                                    onClick = {
                                        showMoreMenu = false
                                        onSaveProject(null)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Rename Project", color = colors.textPrimary) },
                                    onClick = {
                                        showMoreMenu = false
                                        showRenameProjectDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Save as Custom Preset", color = colors.textPrimary) },
                                    leadingIcon = { Icon(Icons.Outlined.AutoAwesome, null, tint = colors.textSecondary) },
                                    onClick = {
                                        showMoreMenu = false
                                        showSavePresetDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Reset All Adjustments", color = colors.danger) },
                                    leadingIcon = { Icon(Icons.Outlined.RestartAlt, null, tint = colors.danger) },
                                    onClick = {
                                        showMoreMenu = false
                                        onResetAll()
                                    }
                                )
                            }
                        }
                    }
                }

                DuskGlassSurface(shape = CircleShape) {
                    IconButton(
                        onClick = {
                            onClearExportResult()
                            showExportSheet = true
                        },
                        enabled = ready != null,
                        modifier = Modifier.testTag("editor_export_btn")
                    ) {
                        Icon(
                            Icons.Outlined.IosShare,
                            contentDescription = "Export photo",
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Center Photo Preview Area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color(0xFF0A0A0A))
                    .clipToBounds(),
                contentAlignment = Alignment.Center
            ) {
                when (state) {
                    is EditorSessionState.Loading, EditorSessionState.Idle -> {
                        CircularProgressIndicator(color = colors.accent, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
                    }
                    is EditorSessionState.Error -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                            Text(state.message, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(onClick = onBack) { Text("Return to Library", color = colors.accent) }
                        }
                    }
                    is EditorSessionState.Ready -> {
                        val isMaskBrushMode = activeCategory == EditorCategory.MASK &&
                            state.config.mask.enabled &&
                            state.config.mask.target == MaskTarget.BRUSH.name

                        val displayedBmp = if (holdOriginal) baseBitmap else (previewBitmap ?: baseBitmap)

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .pointerInput(isMaskBrushMode, showSplitCompare) {
                                    if (!isMaskBrushMode && !showSplitCompare) {
                                        detectTapGestures(
                                            onDoubleTap = {
                                                if (zoomScale > 1.2f) {
                                                    zoomScale = 1f
                                                    panOffset = Offset.Zero
                                                } else {
                                                    zoomScale = 2.4f
                                                }
                                            },
                                            onPress = {
                                                val releasedBeforeTimeout = try {
                                                    awaitRelease()
                                                    true
                                                } catch (_: Exception) {
                                                    false
                                                }
                                                holdOriginal = false
                                                val _unused = releasedBeforeTimeout
                                            },
                                            onLongPress = { holdOriginal = true }
                                        )
                                    }
                                }
                                .pointerInput(isMaskBrushMode, showSplitCompare) {
                                    if (!isMaskBrushMode && !showSplitCompare) {
                                        detectTransformGestures { _, pan, zoom, _ ->
                                            val newScale = (zoomScale * zoom).coerceIn(1f, 4f)
                                            zoomScale = newScale
                                            if (newScale > 1f) {
                                                panOffset = Offset(
                                                    (panOffset.x + pan.x).coerceIn(-400f * newScale, 400f * newScale),
                                                    (panOffset.y + pan.y).coerceIn(-400f * newScale, 400f * newScale)
                                                )
                                            } else {
                                                panOffset = Offset.Zero
                                            }
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (displayedBmp != null) {
                                val aspect = displayedBmp.width.toFloat() / max(1, displayedBmp.height).toFloat()
                                Box(
                                    modifier = Modifier
                                        .aspectRatio(aspect, matchHeightConstraintsFirst = aspect < 1f)
                                        .graphicsLayer(
                                            scaleX = if (isMaskBrushMode) 1f else zoomScale,
                                            scaleY = if (isMaskBrushMode) 1f else zoomScale,
                                            translationX = if (isMaskBrushMode) 0f else panOffset.x,
                                            translationY = if (isMaskBrushMode) 0f else panOffset.y
                                        )
                                        .then(
                                            if (showSplitCompare) {
                                                Modifier.pointerInput(Unit) {
                                                    detectHorizontalDragGestures { change, _ ->
                                                        change.consume()
                                                        splitFraction = (change.position.x / size.width.toFloat()).coerceIn(0.05f, 0.95f)
                                                    }
                                                }
                                            } else if (isMaskBrushMode) {
                                                Modifier.pointerInput(maskIsEraser, maskBrushRadius) {
                                                    detectDragGestures(
                                                        onDragStart = { pos ->
                                                            onBeginGesture()
                                                            val nx = (pos.x / size.width.toFloat()).coerceIn(0f, 1f)
                                                            val ny = (pos.y / size.height.toFloat()).coerceIn(0f, 1f)
                                                            activeStrokePoints = listOf(Offset(nx, ny))
                                                        },
                                                        onDrag = { change, _ ->
                                                            change.consume()
                                                            val nx = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                                            val ny = (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                                                            activeStrokePoints = activeStrokePoints + Offset(nx, ny)
                                                        },
                                                        onDragEnd = {
                                                            if (activeStrokePoints.isNotEmpty()) {
                                                                val stroke = MaskStroke(
                                                                    pointsX = activeStrokePoints.map { it.x },
                                                                    pointsY = activeStrokePoints.map { it.y },
                                                                    radius = maskBrushRadius,
                                                                    isEraser = maskIsEraser
                                                                )
                                                                onUpdateConfig({ cfg ->
                                                                    cfg.copy(mask = cfg.mask.copy(enabled = true, strokes = cfg.mask.strokes + stroke))
                                                                }, false, false)
                                                                onCommitGesture()
                                                            }
                                                            activeStrokePoints = emptyList()
                                                        },
                                                        onDragCancel = { activeStrokePoints = emptyList() }
                                                    )
                                                }
                                            } else Modifier
                                        )
                                ) {
                                    // Main edited photo
                                    Image(
                                        bitmap = displayedBmp.asImageBitmap(),
                                        contentDescription = state.projectName,
                                        contentScale = ContentScale.FillBounds,
                                        modifier = Modifier.fillMaxSize()
                                    )

                                    // Split screen BEFORE overlay
                                    if (showSplitCompare && baseBitmap != null && previewBitmap != null) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val dividerX = size.width * splitFraction
                                            clipRect(left = 0f, top = 0f, right = dividerX, bottom = size.height) {
                                                drawImage(
                                                    image = baseBitmap.asImageBitmap(),
                                                    dstSize = androidx.compose.ui.unit.IntSize(size.width.toInt(), size.height.toInt())
                                                )
                                            }
                                            drawLine(
                                                color = Color(0xFFD6C7AE),
                                                start = Offset(dividerX, 0f),
                                                end = Offset(dividerX, size.height),
                                                strokeWidth = 1.5.dp.toPx()
                                            )
                                            drawCircle(
                                                color = Color(0xDD101010),
                                                radius = 12.dp.toPx(),
                                                center = Offset(dividerX, size.height / 2f)
                                            )
                                            drawCircle(
                                                color = Color(0xFFD6C7AE),
                                                radius = 10.dp.toPx(),
                                                center = Offset(dividerX, size.height / 2f),
                                                style = Stroke(1.5.dp.toPx())
                                            )
                                        }
                                        Text(
                                            text = "ORIGINAL",
                                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp, letterSpacing = 1.2.sp),
                                            color = Color.White,
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(8.dp)
                                                .background(Color(0x99101010), RoundedCornerShape(4.dp))
                                                .padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                        Text(
                                            text = "EDITED",
                                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp, letterSpacing = 1.2.sp),
                                            color = colors.accent,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(8.dp)
                                                .background(Color(0x99101010), RoundedCornerShape(4.dp))
                                                .padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }

                                    // Crop Rule-of-thirds overlay
                                    if (activeCategory == EditorCategory.CROP) {
                                        CropOverlayGuides(crop = state.config.crop)
                                    }

                                    // Live active brush stroke preview
                                    if (activeStrokePoints.size >= 2) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val p = Path().apply {
                                                moveTo(activeStrokePoints[0].x * size.width, activeStrokePoints[0].y * size.height)
                                                for (i in 1 until activeStrokePoints.size) {
                                                    lineTo(activeStrokePoints[i].x * size.width, activeStrokePoints[i].y * size.height)
                                                }
                                            }
                                            val minDim = minOf(size.width, size.height)
                                            drawPath(
                                                path = p,
                                                color = if (maskIsEraser) Color(0x88FFFFFF) else Color(0x66D6C7AE),
                                                style = Stroke(width = maskBrushRadius * minDim * 2f, cap = StrokeCap.Round)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Real-time live RGB Histogram overlay (tap to expand RGB / Luma / Parade + telemetry)
                        if (showHistogram) {
                            DuskHistogramView(
                                histogram = if (holdOriginal) originalHistogram else histogram,
                                isOriginal = holdOriginal,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(start = 14.dp, top = 12.dp)
                            )
                        }

                        // Hold-to-compare badge
                        if (holdOriginal) {
                            DuskGlassSurface(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 12.dp),
                                shape = RoundedCornerShape(100.dp)
                            ) {
                                Text(
                                    text = "ORIGINAL",
                                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.6.sp),
                                    color = colors.accent,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }

                        // Tiny processing dot
                        if (state.isRendering) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(14.dp)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(colors.accent)
                            )
                        }
                    }
                }
            }

            // Bottom Editing Controls Drawer
            if (ready != null) {
                val cfg = ready.config
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface)
                        .border(0.5.dp, colors.border.copy(alpha = 0.5f))
                        .padding(top = 10.dp, bottom = 6.dp)
                ) {
                    // Contextual tool panel
                    when (activeCategory) {
                        EditorCategory.PRESETS -> {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                item {
                                    Column(
                                        modifier = Modifier
                                            .width(64.dp)
                                            .clickable {
                                                onResetAll()
                                            },
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(colors.surfaceSecondary)
                                                .border(
                                                    width = if (cfg.presetId == null) 1.5.dp else 0.5.dp,
                                                    color = if (cfg.presetId == null) colors.accent else colors.border,
                                                    shape = RoundedCornerShape(6.dp)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("NONE", style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp), color = colors.textSecondary)
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text("Original", style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp), color = colors.textSecondary)
                                    }
                                }
                                items(presets, key = { it.id }) { preset ->
                                    val isSel = cfg.presetId == preset.id
                                    val pBmp = presetPreviews[preset.id]
                                    Column(
                                        modifier = Modifier
                                            .width(68.dp)
                                            .clickable { onApplyPreset(preset, 1.0f) },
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
                                            if (pBmp != null) {
                                                Image(
                                                    bitmap = pBmp.asImageBitmap(),
                                                    contentDescription = preset.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = preset.name.lowercase().replaceFirstChar { it.uppercase() },
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 9.5.sp),
                                            color = if (isSel) colors.accent else colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            if (cfg.presetId != null) {
                                val activePreset = presets.find { it.id == cfg.presetId }
                                if (activePreset != null) {
                                    Spacer(Modifier.height(6.dp))
                                    PrecisionAdjustmentSlider(
                                        label = "${activePreset.name} Intensity",
                                        value = cfg.presetIntensity,
                                        range = 0f..1.5f,
                                        bipolar = false,
                                        hapticsEnabled = prefs.hapticsEnabled,
                                        onDragStart = onBeginGesture,
                                        onDragEnd = onCommitGesture,
                                        onValueChange = { v ->
                                            onUpdateConfig({ it.blendedWithPreset(activePreset.config, v, activePreset.id) }, false, true)
                                        },
                                        onReset = {
                                            onUpdateConfig({ it.blendedWithPreset(activePreset.config, 1f, activePreset.id) }, true, false)
                                        },
                                        formatValue = { "${(it * 100).toInt()}%" }
                                    )
                                }
                            }
                        }

                        EditorCategory.LUTS -> {
                            CubeLutPanel(
                                luts = importedLuts,
                                lutPreviews = lutPreviews,
                                selectedLutId = cfg.lutId,
                                intensity = cfg.lutIntensity,
                                hapticsEnabled = prefs.hapticsEnabled,
                                onRequestPreviews = onRequestLutPreviews,
                                onImportClick = { pickCubeLutLauncher.launch(arrayOf("*/*")) },
                                onSelectLut = { id ->
                                    onUpdateConfig({ it.copy(lutId = id, lutIntensity = if (id != null && it.lutId != id) 1f else it.lutIntensity) }, true, false)
                                },
                                onIntensityChange = { v ->
                                    onUpdateConfig({ it.copy(lutIntensity = v) }, false, true)
                                },
                                onIntensityReset = {
                                    onUpdateConfig({ it.copy(lutIntensity = 1f) }, true, false)
                                },
                                onDragStart = onBeginGesture,
                                onDragEnd = onCommitGesture,
                                onRenameLut = onRenameLut,
                                onDeleteLut = onDeleteLut
                            )
                        }

                        EditorCategory.LIGHT -> {
                            val labels = listOf("Exposure", "Brightness", "Contrast", "Highlights", "Shadows", "Whites", "Blacks")
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item {
                                    DuskPillChip(
                                        label = "Auto",
                                        selected = false,
                                        onClick = onAutoTone
                                    )
                                }
                                items(labels.size) { idx ->
                                    DuskPillChip(
                                        label = labels[idx],
                                        selected = lightTool == idx,
                                        onClick = { lightTool = idx }
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            when (lightTool) {
                                0 -> PrecisionAdjustmentSlider("Exposure", cfg.exposure, -2f..2f, { v -> onUpdateConfig({ it.copy(exposure = v) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(exposure = 0f) }, true, false) }, { "%+.2f EV".format(it) }, prefs.hapticsEnabled)
                                1 -> PrecisionAdjustmentSlider("Brightness", cfg.brightness, -1f..1f, { v -> onUpdateConfig({ it.copy(brightness = v) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(brightness = 0f) }, true, false) }, hapticsEnabled = prefs.hapticsEnabled)
                                2 -> PrecisionAdjustmentSlider("Contrast", cfg.contrast, -1f..1f, { v -> onUpdateConfig({ it.copy(contrast = v) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(contrast = 0f) }, true, false) }, hapticsEnabled = prefs.hapticsEnabled)
                                3 -> PrecisionAdjustmentSlider("Highlights", cfg.highlights, -1f..1f, { v -> onUpdateConfig({ it.copy(highlights = v) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(highlights = 0f) }, true, false) }, hapticsEnabled = prefs.hapticsEnabled)
                                4 -> PrecisionAdjustmentSlider("Shadows", cfg.shadows, -1f..1f, { v -> onUpdateConfig({ it.copy(shadows = v) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(shadows = 0f) }, true, false) }, hapticsEnabled = prefs.hapticsEnabled)
                                5 -> PrecisionAdjustmentSlider("Whites", cfg.whites, -1f..1f, { v -> onUpdateConfig({ it.copy(whites = v) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(whites = 0f) }, true, false) }, hapticsEnabled = prefs.hapticsEnabled)
                                6 -> PrecisionAdjustmentSlider("Blacks", cfg.blacks, -1f..1f, { v -> onUpdateConfig({ it.copy(blacks = v) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(blacks = 0f) }, true, false) }, hapticsEnabled = prefs.hapticsEnabled)
                            }
                        }

                        EditorCategory.COLOR -> {
                            val labels = listOf("Temperature", "Tint", "Saturation", "Vibrance", "Red Gain", "Green Gain", "Blue Gain", "B&W Filter")
                            ToolChipRow(labels, colorTool) { colorTool = it }
                            Spacer(Modifier.height(8.dp))
                            when (colorTool) {
                                0 -> PrecisionAdjustmentSlider("Temperature", cfg.temperature, -1f..1f, { v -> onUpdateConfig({ it.copy(temperature = v) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(temperature = 0f) }, true, false) }, { "${(5500 + it * 2500).toInt()}K" }, prefs.hapticsEnabled)
                                1 -> PrecisionAdjustmentSlider("Tint", cfg.tint, -1f..1f, { v -> onUpdateConfig({ it.copy(tint = v) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(tint = 0f) }, true, false) }, hapticsEnabled = prefs.hapticsEnabled)
                                2 -> PrecisionAdjustmentSlider("Saturation", cfg.saturation, -1f..1f, { v -> onUpdateConfig({ it.copy(saturation = v) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(saturation = 0f) }, true, false) }, hapticsEnabled = prefs.hapticsEnabled)
                                3 -> PrecisionAdjustmentSlider("Vibrance", cfg.vibrance, -1f..1f, { v -> onUpdateConfig({ it.copy(vibrance = v) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(vibrance = 0f) }, true, false) }, hapticsEnabled = prefs.hapticsEnabled)
                                4 -> PrecisionAdjustmentSlider("Red Channel", cfg.redGain, -0.5f..0.5f, { v -> onUpdateConfig({ it.copy(redGain = v) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(redGain = 0f) }, true, false) }, hapticsEnabled = prefs.hapticsEnabled)
                                5 -> PrecisionAdjustmentSlider("Green Channel", cfg.greenGain, -0.5f..0.5f, { v -> onUpdateConfig({ it.copy(greenGain = v) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(greenGain = 0f) }, true, false) }, hapticsEnabled = prefs.hapticsEnabled)
                                6 -> PrecisionAdjustmentSlider("Blue Channel", cfg.blueGain, -0.5f..0.5f, { v -> onUpdateConfig({ it.copy(blueGain = v) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(blueGain = 0f) }, true, false) }, hapticsEnabled = prefs.hapticsEnabled)
                                7 -> {
                                    val filters = listOf(
                                        "NONE" to "Color",
                                        "NEUTRAL" to "Neutral",
                                        "RED" to "Red",
                                        "ORANGE" to "Orange",
                                        "YELLOW" to "Yellow",
                                        "GREEN" to "Green",
                                        "BLUE" to "Blue"
                                    )
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(filters) { (key, label) ->
                                            DuskPillChip(
                                                label = label,
                                                selected = cfg.bwFilter == key,
                                                onClick = { onUpdateConfig({ it.copy(bwFilter = key) }, true, false) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        EditorCategory.HSL -> {
                            HslColorWheelPanel(
                                config = cfg,
                                selectedBand = hslBand,
                                onSelectBand = { hslBand = it },
                                onUpdateBand = { bandIdx, updated ->
                                    onUpdateConfig({ c ->
                                        when (bandIdx) {
                                            0 -> c.copy(hslRed = updated)
                                            1 -> c.copy(hslOrange = updated)
                                            2 -> c.copy(hslYellow = updated)
                                            3 -> c.copy(hslGreen = updated)
                                            4 -> c.copy(hslBlue = updated)
                                            else -> c.copy(hslPurple = updated)
                                        }
                                    }, false, true)
                                },
                                onResetAllHsl = {
                                    onUpdateConfig({ c ->
                                        c.copy(
                                            hslRed = HslChannel(),
                                            hslOrange = HslChannel(),
                                            hslYellow = HslChannel(),
                                            hslGreen = HslChannel(),
                                            hslBlue = HslChannel(),
                                            hslPurple = HslChannel()
                                        )
                                    }, true, false)
                                },
                                onDragStart = onBeginGesture,
                                onDragEnd = onCommitGesture,
                                hapticsEnabled = prefs.hapticsEnabled
                            )
                        }

                        EditorCategory.GRADE -> {
                            ToolChipRow(listOf("Shadows Wheel", "Midtones Wheel", "Highlights Wheel", "HSL Wheel"), colorWheelTab) { colorWheelTab = it }
                            Spacer(Modifier.height(10.dp))
                            when (colorWheelTab) {
                                0 -> {
                                    InteractiveColorWheel("Shadows", cfg.shadowsWheel, { w -> onUpdateConfig({ it.copy(shadowsWheel = w) }, false, true) }, onBeginGesture, onCommitGesture)
                                    Spacer(Modifier.height(4.dp))
                                    PrecisionAdjustmentSlider("Split Balance", cfg.splitBalance, -1f..1f, { v -> onUpdateConfig({ it.copy(splitBalance = v) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(splitBalance = 0f) }, true, false) }, hapticsEnabled = prefs.hapticsEnabled)
                                }
                                1 -> {
                                    InteractiveColorWheel("Midtones", cfg.midtonesWheel, { w -> onUpdateConfig({ it.copy(midtonesWheel = w) }, false, true) }, onBeginGesture, onCommitGesture)
                                    Spacer(Modifier.height(4.dp))
                                    PrecisionAdjustmentSlider("Split Balance", cfg.splitBalance, -1f..1f, { v -> onUpdateConfig({ it.copy(splitBalance = v) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(splitBalance = 0f) }, true, false) }, hapticsEnabled = prefs.hapticsEnabled)
                                }
                                2 -> {
                                    InteractiveColorWheel("Highlights", cfg.highlightsWheel, { w -> onUpdateConfig({ it.copy(highlightsWheel = w) }, false, true) }, onBeginGesture, onCommitGesture)
                                    Spacer(Modifier.height(4.dp))
                                    PrecisionAdjustmentSlider("Split Balance", cfg.splitBalance, -1f..1f, { v -> onUpdateConfig({ it.copy(splitBalance = v) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(splitBalance = 0f) }, true, false) }, hapticsEnabled = prefs.hapticsEnabled)
                                }
                                else -> {
                                    HslColorWheelPanel(
                                        config = cfg,
                                        selectedBand = hslBand,
                                        onSelectBand = { hslBand = it },
                                        onUpdateBand = { bandIdx, updated ->
                                            onUpdateConfig({ c ->
                                                when (bandIdx) {
                                                    0 -> c.copy(hslRed = updated)
                                                    1 -> c.copy(hslOrange = updated)
                                                    2 -> c.copy(hslYellow = updated)
                                                    3 -> c.copy(hslGreen = updated)
                                                    4 -> c.copy(hslBlue = updated)
                                                    else -> c.copy(hslPurple = updated)
                                                }
                                            }, false, true)
                                        },
                                        onResetAllHsl = {
                                            onUpdateConfig({ c ->
                                                c.copy(
                                                    hslRed = HslChannel(),
                                                    hslOrange = HslChannel(),
                                                    hslYellow = HslChannel(),
                                                    hslGreen = HslChannel(),
                                                    hslBlue = HslChannel(),
                                                    hslPurple = HslChannel()
                                                )
                                            }, true, false)
                                        },
                                        onDragStart = onBeginGesture,
                                        onDragEnd = onCommitGesture,
                                        hapticsEnabled = prefs.hapticsEnabled
                                    )
                                }
                            }
                        }

                        EditorCategory.CURVES -> {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(CurveChannel.entries) { ch ->
                                    DuskPillChip(
                                        label = ch.label,
                                        selected = curveChannel == ch,
                                        onClick = { curveChannel = ch }
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            val pts = when (curveChannel) {
                                CurveChannel.RGB -> cfg.rgbCurve
                                CurveChannel.RED -> cfg.redCurve
                                CurveChannel.GREEN -> cfg.greenCurve
                                CurveChannel.BLUE -> cfg.blueCurve
                            }
                            InteractiveCurveEditor(
                                points = pts,
                                channelColor = curveChannel.color,
                                onPointsChanged = { updated ->
                                    onUpdateConfig({ c ->
                                        when (curveChannel) {
                                            CurveChannel.RGB -> c.copy(rgbCurve = updated)
                                            CurveChannel.RED -> c.copy(redCurve = updated)
                                            CurveChannel.GREEN -> c.copy(greenCurve = updated)
                                            CurveChannel.BLUE -> c.copy(blueCurve = updated)
                                        }
                                    }, false, true)
                                },
                                onDragStart = onBeginGesture,
                                onDragEnd = onCommitGesture,
                                onReset = {
                                    val def = EditConfig.defaultCurve()
                                    onUpdateConfig({ c ->
                                        when (curveChannel) {
                                            CurveChannel.RGB -> c.copy(rgbCurve = def)
                                            CurveChannel.RED -> c.copy(redCurve = def)
                                            CurveChannel.GREEN -> c.copy(greenCurve = def)
                                            CurveChannel.BLUE -> c.copy(blueCurve = def)
                                        }
                                    }, true, false)
                                }
                            )
                        }

                        EditorCategory.DETAIL -> {
                            ToolChipRow(listOf("Clarity", "Texture", "Sharpness", "Dehaze"), detailTool) { detailTool = it }
                            Spacer(Modifier.height(8.dp))
                            when (detailTool) {
                                0 -> PrecisionAdjustmentSlider("Clarity", cfg.clarity, -1f..1f, { v -> onUpdateConfig({ it.copy(clarity = v) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(clarity = 0f) }, true, false) }, hapticsEnabled = prefs.hapticsEnabled)
                                1 -> PrecisionAdjustmentSlider("Texture", cfg.texture, -1f..1f, { v -> onUpdateConfig({ it.copy(texture = v) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(texture = 0f) }, true, false) }, hapticsEnabled = prefs.hapticsEnabled)
                                2 -> PrecisionAdjustmentSlider("Sharpness", cfg.sharpness, 0f..1f, { v -> onUpdateConfig({ it.copy(sharpness = v) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(sharpness = 0f) }, true, false) }, { "${(it * 100).toInt()}%" }, prefs.hapticsEnabled, bipolar = false)
                                3 -> PrecisionAdjustmentSlider("Dehaze", cfg.dehaze, -1f..1f, { v -> onUpdateConfig({ it.copy(dehaze = v) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(dehaze = 0f) }, true, false) }, hapticsEnabled = prefs.hapticsEnabled)
                            }
                        }

                        EditorCategory.EFFECTS -> {
                            ToolChipRow(listOf("Grain", "Vignette", "Bloom", "Halation", "Fade", "Softness", "Chromatic", "Blur", "Frame"), effectTool) { effectTool = it }
                            Spacer(Modifier.height(8.dp))
                            when (effectTool) {
                                0 -> PrecisionAdjustmentSlider("Film Grain", cfg.grain, 0f..1f, { v -> onUpdateConfig({ it.copy(grain = v) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(grain = 0f) }, true, false) }, { "${(it * 100).toInt()}%" }, prefs.hapticsEnabled, bipolar = false)
                                1 -> PrecisionAdjustmentSlider("Vignette", cfg.vignette, -1f..1f, { v -> onUpdateConfig({ it.copy(vignette = v) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(vignette = 0f) }, true, false) }, hapticsEnabled = prefs.hapticsEnabled)
                                2 -> PrecisionAdjustmentSlider("Bloom", cfg.bloom, 0f..1f, { v -> onUpdateConfig({ it.copy(bloom = v) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(bloom = 0f) }, true, false) }, { "${(it * 100).toInt()}%" }, prefs.hapticsEnabled, bipolar = false)
                                3 -> PrecisionAdjustmentSlider("Halation", cfg.halation, 0f..1f, { v -> onUpdateConfig({ it.copy(halation = v) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(halation = 0f) }, true, false) }, { "${(it * 100).toInt()}%" }, prefs.hapticsEnabled, bipolar = false)
                                4 -> PrecisionAdjustmentSlider("Fade", cfg.fade, 0f..1f, { v -> onUpdateConfig({ it.copy(fade = v) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(fade = 0f) }, true, false) }, { "${(it * 100).toInt()}%" }, prefs.hapticsEnabled, bipolar = false)
                                5 -> PrecisionAdjustmentSlider("Softness", cfg.softness, 0f..1f, { v -> onUpdateConfig({ it.copy(softness = v) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(softness = 0f) }, true, false) }, { "${(it * 100).toInt()}%" }, prefs.hapticsEnabled, bipolar = false)
                                6 -> PrecisionAdjustmentSlider("Chromatic", cfg.chromaticAberration, 0f..1f, { v -> onUpdateConfig({ it.copy(chromaticAberration = v) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(chromaticAberration = 0f) }, true, false) }, { "${(it * 100).toInt()}%" }, prefs.hapticsEnabled, bipolar = false)
                                7 -> PrecisionAdjustmentSlider("Lens Blur", cfg.blur, 0f..1f, { v -> onUpdateConfig({ it.copy(blur = v) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(blur = 0f) }, true, false) }, { "${(it * 100).toInt()}%" }, prefs.hapticsEnabled, bipolar = false)
                                8 -> {
                                    val frames = listOf(
                                        "NONE" to "None",
                                        "THIN_WHITE" to "Thin",
                                        "GALLERY_WHITE" to "Gallery",
                                        "DARKROOM_BLACK" to "Darkroom",
                                        "POLAROID" to "Polaroid"
                                    )
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(frames) { (key, label) ->
                                            DuskPillChip(
                                                label = label,
                                                selected = cfg.frameStyle == key,
                                                onClick = { onUpdateConfig({ it.copy(frameStyle = key) }, true, false) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        EditorCategory.CROP -> {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(CropAspectRatio.entries) { ratio ->
                                    DuskPillChip(
                                        label = ratio.label,
                                        selected = cfg.crop.aspectRatioKey == ratio.name,
                                        onClick = {
                                            val newCrop = computeAspectCrop(cfg.crop, ratio, baseBitmap)
                                            onUpdateConfig({ it.copy(crop = newCrop) }, true, false)
                                        }
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onUpdateConfig({
                                            it.copy(crop = it.crop.copy(rotation90Steps = (it.crop.rotation90Steps + 1) % 4))
                                        }, true, false)
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    border = androidx.compose.foundation.BorderStroke(0.7.dp, colors.border),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.RotateRight, null, tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("90°", color = colors.textPrimary, fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = {
                                        onUpdateConfig({ it.copy(crop = it.crop.copy(flipHorizontal = !it.crop.flipHorizontal)) }, true, false)
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    border = androidx.compose.foundation.BorderStroke(0.7.dp, if (cfg.crop.flipHorizontal) colors.accent else colors.border),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Outlined.Flip, null, tint = if (cfg.crop.flipHorizontal) colors.accent else colors.textPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Flip H", color = if (cfg.crop.flipHorizontal) colors.accent else colors.textPrimary, fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = {
                                        onUpdateConfig({ it.copy(crop = it.crop.copy(flipVertical = !it.crop.flipVertical)) }, true, false)
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    border = androidx.compose.foundation.BorderStroke(0.7.dp, if (cfg.crop.flipVertical) colors.accent else colors.border),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Flip V", color = if (cfg.crop.flipVertical) colors.accent else colors.textPrimary, fontSize = 12.sp)
                                }
                                TextButton(onClick = { onUpdateConfig({ it.copy(crop = CropConfig()) }, true, false) }) {
                                    Text("Reset", color = colors.accent, fontSize = 12.sp)
                                }
                            }
                            PrecisionAdjustmentSlider(
                                label = "Straighten",
                                value = cfg.crop.straightenDegrees,
                                range = -30f..30f,
                                onDragStart = onBeginGesture,
                                onDragEnd = onCommitGesture,
                                onValueChange = { deg -> onUpdateConfig({ it.copy(crop = it.crop.copy(straightenDegrees = deg)) }, false, true) },
                                onReset = { onUpdateConfig({ it.copy(crop = it.crop.copy(straightenDegrees = 0f)) }, true, false) },
                                formatValue = { "%+.1f°".format(it) },
                                hapticsEnabled = prefs.hapticsEnabled
                            )
                        }

                        EditorCategory.MASK -> {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val targets = listOf(
                                    MaskTarget.BRUSH to "Brush",
                                    MaskTarget.SUBJECT_CENTER to "Subject",
                                    MaskTarget.SKY_GRADIENT to "Sky",
                                    MaskTarget.VIGNETTE_OUTER to "Outer"
                                )
                                items(targets) { (target, label) ->
                                    DuskPillChip(
                                        label = label,
                                        selected = cfg.mask.enabled && cfg.mask.target == target.name,
                                        onClick = {
                                            onUpdateConfig({
                                                it.copy(mask = it.mask.copy(enabled = true, target = target.name))
                                            }, true, false)
                                        }
                                    )
                                }
                                if (cfg.mask.target == MaskTarget.BRUSH.name) {
                                    item {
                                        DuskPillChip(
                                            label = if (maskIsEraser) "Eraser" else "Erase",
                                            selected = maskIsEraser,
                                            onClick = { maskIsEraser = !maskIsEraser }
                                        )
                                    }
                                }
                                item {
                                    DuskPillChip(
                                        label = "Invert",
                                        selected = cfg.mask.inverted,
                                        onClick = {
                                            onUpdateConfig({ it.copy(mask = it.mask.copy(enabled = true, inverted = !it.mask.inverted)) }, true, false)
                                        }
                                    )
                                }
                                item {
                                    DuskPillChip(
                                        label = "Clear",
                                        selected = false,
                                        onClick = {
                                            onUpdateConfig({ it.copy(mask = com.example.data.model.MaskConfig()) }, true, false)
                                        }
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            ToolChipRow(listOf("Exposure", "Contrast", "Saturation", "Warmth", "Feather", "Opacity"), maskAdjustTool) { maskAdjustTool = it }
                            when (maskAdjustTool) {
                                0 -> PrecisionAdjustmentSlider("Mask Exposure", cfg.mask.exposureDelta, -2f..2f, { v -> onUpdateConfig({ it.copy(mask = it.mask.copy(enabled = true, exposureDelta = v)) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(mask = it.mask.copy(exposureDelta = 0f)) }, true, false) }, { "%+.2f EV".format(it) }, prefs.hapticsEnabled)
                                1 -> PrecisionAdjustmentSlider("Mask Contrast", cfg.mask.contrastDelta, -1f..1f, { v -> onUpdateConfig({ it.copy(mask = it.mask.copy(enabled = true, contrastDelta = v)) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(mask = it.mask.copy(contrastDelta = 0f)) }, true, false) }, hapticsEnabled = prefs.hapticsEnabled)
                                2 -> PrecisionAdjustmentSlider("Mask Saturation", cfg.mask.saturationDelta, -1f..1f, { v -> onUpdateConfig({ it.copy(mask = it.mask.copy(enabled = true, saturationDelta = v)) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(mask = it.mask.copy(saturationDelta = 0f)) }, true, false) }, hapticsEnabled = prefs.hapticsEnabled)
                                3 -> PrecisionAdjustmentSlider("Mask Warmth", cfg.mask.warmthDelta, -1f..1f, { v -> onUpdateConfig({ it.copy(mask = it.mask.copy(enabled = true, warmthDelta = v)) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(mask = it.mask.copy(warmthDelta = 0f)) }, true, false) }, hapticsEnabled = prefs.hapticsEnabled)
                                4 -> PrecisionAdjustmentSlider("Feather", cfg.mask.feather, 0f..1f, { v -> onUpdateConfig({ it.copy(mask = it.mask.copy(enabled = true, feather = v)) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(mask = it.mask.copy(feather = 0.5f)) }, true, false) }, { "${(it * 100).toInt()}%" }, prefs.hapticsEnabled, bipolar = false)
                                5 -> PrecisionAdjustmentSlider("Opacity", cfg.mask.opacity, 0f..1f, { v -> onUpdateConfig({ it.copy(mask = it.mask.copy(enabled = true, opacity = v)) }, false, true) }, onBeginGesture, onCommitGesture, { onUpdateConfig({ it.copy(mask = it.mask.copy(opacity = 1f)) }, true, false) }, { "${(it * 100).toInt()}%" }, prefs.hapticsEnabled, bipolar = false)
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    // Bottom Category Strip
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.5.dp, colors.border.copy(alpha = 0.4f))
                            .padding(top = 6.dp, bottom = 2.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(EditorCategory.entries) { cat ->
                            val selected = activeCategory == cat
                            Column(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { activeCategory = cat }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                    .testTag("editor_cat_${cat.name.lowercase()}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = cat.icon,
                                    contentDescription = cat.label,
                                    tint = if (selected) colors.accent else colors.textMuted,
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = cat.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 10.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        letterSpacing = 0.4.sp
                                    ),
                                    color = if (selected) colors.accent else colors.textMuted
                                )
                            }
                        }
                    }
                }
            }
        }

        // Export Bottom Sheet
        if (showExportSheet && ready != null) {
            var format by remember { mutableStateOf(prefs.exportFormat) }
            var quality by remember { mutableFloatStateOf(prefs.exportQuality.toFloat()) }
            var resolution by remember { mutableStateOf(prefs.exportResolution) }

            ModalBottomSheet(
                onDismissRequest = { if (!isExporting) showExportSheet = false },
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
                    Text("Export Photo", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(ready.projectName, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                    Spacer(Modifier.height(18.dp))

                    AnimatedVisibility(visible = exportResult != null) {
                        exportResult?.let { res ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (res.success) colors.success.copy(alpha = 0.12f) else colors.danger.copy(alpha = 0.12f))
                                    .border(0.6.dp, if (res.success) colors.success else colors.danger, RoundedCornerShape(10.dp))
                                    .padding(14.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (res.success) Icon(Icons.Outlined.CheckCircle, null, tint = colors.success, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = if (res.success) "Export verified (${DuskroomViewModel.formatBytes(res.fileSizeBytes)})" else (res.errorMessage ?: "Export failed"),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (res.success) colors.success else colors.danger
                                    )
                                }
                                if (res.success) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(res.displayLocation, style = NumericValueStyle.copy(fontSize = 10.5.sp), color = colors.textSecondary)
                                    Spacer(Modifier.height(12.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(
                                            onClick = { onShareExport(res, format) },
                                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.weight(1f).height(44.dp)
                                        ) {
                                            Icon(Icons.Outlined.Share, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Share")
                                        }
                                        OutlinedButton(
                                            onClick = { showExportSheet = false },
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.weight(1f).height(44.dp)
                                        ) {
                                            Text("Done", color = colors.textPrimary)
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                        }
                    }

                    if (exportResult == null || !exportResult.success) {
                        Text("FORMAT", style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp), color = colors.textMuted)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ExportFormat.entries.forEach { f ->
                                DuskPillChip(label = f.label, selected = format == f, onClick = { format = f })
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Text("RESOLUTION", style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp), color = colors.textMuted)
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ExportResolution.entries) { r ->
                                DuskPillChip(label = r.label, selected = resolution == r, onClick = { resolution = r })
                            }
                        }
                        if (format != ExportFormat.PNG) {
                            Spacer(Modifier.height(14.dp))
                            PrecisionAdjustmentSlider(
                                label = "Quality",
                                value = quality,
                                range = 50f..100f,
                                bipolar = false,
                                onValueChange = { quality = it },
                                onReset = { quality = 92f },
                                formatValue = { "${it.toInt()}%" },
                                modifier = Modifier.padding(horizontal = 0.dp)
                            )
                        }
                        Spacer(Modifier.height(20.dp))
                        Button(
                            onClick = { onExport(format, quality.toInt(), resolution) },
                            enabled = !isExporting,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("confirm_export_btn")
                        ) {
                            if (isExporting) {
                                CircularProgressIndicator(color = colors.onAccent, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Text("Rendering & Saving…")
                            } else {
                                Text("Save to Gallery", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
                            }
                        }
                    }
                }
            }
        }

        if (showSavePresetDialog && ready != null) {
            var pName by remember { mutableStateOf("") }
            var pDesc by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showSavePresetDialog = false },
                containerColor = colors.surfaceElevated,
                title = { Text("Save as Custom Preset", color = colors.textPrimary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = pName, onValueChange = { pName = it }, label = { Text("Preset Name") }, singleLine = true)
                        OutlinedTextField(value = pDesc, onValueChange = { pDesc = it }, label = { Text("Notes (optional)") }, singleLine = true)
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (pName.isNotBlank()) {
                                onSaveCustomPreset(pName, pDesc, PresetCategory.CUSTOM, ready.config)
                                showSavePresetDialog = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                    ) { Text("Save") }
                },
                dismissButton = {
                    TextButton(onClick = { showSavePresetDialog = false }) { Text("Cancel", color = colors.textSecondary) }
                }
            )
        }

        if (showRenameProjectDialog && ready != null) {
            var newName by remember(ready.projectName) { mutableStateOf(ready.projectName) }
            AlertDialog(
                onDismissRequest = { showRenameProjectDialog = false },
                containerColor = colors.surfaceElevated,
                title = { Text("Rename Project", color = colors.textPrimary) },
                text = {
                    OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Project Name") }, singleLine = true)
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (newName.isNotBlank()) {
                                onSaveProject(newName.trim())
                                showRenameProjectDialog = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                    ) { Text("Save") }
                },
                dismissButton = {
                    TextButton(onClick = { showRenameProjectDialog = false }) { Text("Cancel", color = colors.textSecondary) }
                }
            )
        }
    }
}

@Composable
private fun ToolChipRow(labels: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(labels.size) { idx ->
            DuskPillChip(
                label = labels[idx],
                selected = selectedIndex == idx,
                onClick = { onSelect(idx) }
            )
        }
    }
}

private fun computeAspectCrop(current: CropConfig, ratio: CropAspectRatio, bitmap: Bitmap?): CropConfig {
    if (ratio == CropAspectRatio.FREE || ratio == CropAspectRatio.ORIGINAL || ratio.ratio == null) {
        return current.copy(left = 0f, top = 0f, right = 1f, bottom = 1f, aspectRatioKey = ratio.name)
    }
    val bmpW = (bitmap?.width ?: 4).toFloat()
    val bmpH = (bitmap?.height ?: 3).toFloat()
    val srcAspect = bmpW / max(1f, bmpH)
    val target = ratio.ratio
    return if (target > srcAspect) {
        val hFrac = (srcAspect / target).coerceIn(0.1f, 1f)
        val margin = (1f - hFrac) / 2f
        current.copy(left = 0f, top = margin, right = 1f, bottom = 1f - margin, aspectRatioKey = ratio.name)
    } else {
        val wFrac = (target / srcAspect).coerceIn(0.1f, 1f)
        val margin = (1f - wFrac) / 2f
        current.copy(left = margin, top = 0f, right = 1f - margin, bottom = 1f, aspectRatioKey = ratio.name)
    }
}
