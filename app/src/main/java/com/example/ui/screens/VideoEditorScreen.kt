package com.example.ui.screens

import android.net.Uri
import android.os.Build
import android.graphics.ColorMatrix as AndroidColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.transformer.Transformer
import androidx.media3.ui.PlayerView
import com.example.data.db.LibraryItemEntity
import com.example.data.model.DuskPreset
import com.example.data.model.EditConfig
import com.example.engine.ExportResult
import com.example.engine.MediaStorageManager
import com.example.engine.VideoExportEngine
import com.example.ui.DuskroomViewModel
import com.example.ui.components.DuskPillChip
import com.example.ui.components.PrecisionAdjustmentSlider
import com.example.ui.theme.DuskTheme
import com.example.ui.theme.DuskroomTheme
import com.example.ui.theme.NumericValueStyle
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.pow

@androidx.annotation.OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoEditorScreen(
    mediaItem: LibraryItemEntity,
    initialConfig: EditConfig,
    projectId: String?,
    presets: List<DuskPreset>,
    storageManager: MediaStorageManager,
    onSaveProject: (EditConfig) -> Unit,
    onShareUri: (Uri) -> Unit,
    onBack: () -> Unit
) {
    DuskroomTheme(forceDark = true) {
        val colors = DuskTheme.colors
        val context = LocalContext.current

        BackHandler(onBack = onBack)

        var config by remember { mutableStateOf(initialConfig) }
        val undoStack = remember { ArrayDeque<EditConfig>() }
        val redoStack = remember { ArrayDeque<EditConfig>() }
        var canUndo by remember { mutableStateOf(false) }
        var canRedo by remember { mutableStateOf(false) }

        var isPlaying by remember { mutableStateOf(true) }
        var durationMs by remember { mutableLongStateOf(mediaItem.durationMs.coerceAtLeast(1000L)) }
        var positionMs by remember { mutableLongStateOf(0L) }
        var activeTool by remember { mutableIntStateOf(0) } // 0=Trim, 1=Exposure, 2=Contrast, 3=Highlights, 4=Shadows, 5=Saturation, 6=Temp, 7=Tint, 8=Presets

        var showExportSheet by remember { mutableStateOf(false) }
        var isExporting by remember { mutableStateOf(false) }
        var exportProgress by remember { mutableFloatStateOf(0f) }
        var exportResult by remember { mutableStateOf<ExportResult?>(null) }
        var activeTransformer by remember { mutableStateOf<Transformer?>(null) }

        val exoPlayer = remember(mediaItem.localPath) {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(Uri.fromFile(File(mediaItem.localPath))))
                repeatMode = Player.REPEAT_MODE_ONE
                prepare()
                playWhenReady = true
            }
        }

        DisposableEffect(exoPlayer) {
            val listener = object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                }
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (exoPlayer.duration > 0L) {
                        durationMs = exoPlayer.duration
                        if (config.trimEndMs == 0L) {
                            config = config.copy(trimEndMs = exoPlayer.duration)
                        }
                    }
                }
            }
            exoPlayer.addListener(listener)
            onDispose {
                activeTransformer?.cancel()
                exoPlayer.removeListener(listener)
                exoPlayer.release()
            }
        }

        // Sync playback inside trim bounds
        LaunchedEffect(exoPlayer, config.trimStartMs, config.trimEndMs, durationMs) {
            while (true) {
                positionMs = exoPlayer.currentPosition
                val start = config.trimStartMs.coerceIn(0L, durationMs)
                val end = if (config.trimEndMs > start + 200L) config.trimEndMs else durationMs
                if (exoPlayer.isPlaying && (positionMs < start || positionMs >= end)) {
                    exoPlayer.seekTo(start)
                }
                delay(80L)
            }
        }

        fun mutate(record: Boolean = true, transform: (EditConfig) -> EditConfig) {
            val next = transform(config)
            if (next == config) return
            if (record) {
                undoStack.addLast(config)
                redoStack.clear()
                canUndo = undoStack.isNotEmpty()
                canRedo = false
            }
            config = next
        }

        var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }

        // Apply live hardware RenderEffect color grade preview on Android 12+
        LaunchedEffect(config, playerViewRef) {
            val pv = playerViewRef ?: return@LaunchedEffect
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val exp = 2f.pow(config.exposure)
                val con = (1f + config.contrast * 0.7f).coerceIn(0.35f, 2f)
                val shift = (config.shadows - config.highlights) * 18f + (1f - con) * 127.5f
                val rMul = exp * con * (1f + config.temperature * 0.2f + config.tint * 0.06f)
                val gMul = exp * con * (1f - config.tint * 0.1f)
                val bMul = exp * con * (1f - config.temperature * 0.2f + config.tint * 0.06f)
                val sat = (1f + config.saturation).coerceIn(0f, 2.2f)
                val lr = 0.299f * (1f - sat)
                val lg = 0.587f * (1f - sat)
                val lb = 0.114f * (1f - sat)
                val cm = AndroidColorMatrix(
                    floatArrayOf(
                        (lr + sat) * rMul, lg * rMul, lb * rMul, 0f, shift,
                        lr * gMul, (lg + sat) * gMul, lb * gMul, 0f, shift,
                        lr * bMul, lg * bMul, (lb + sat) * bMul, 0f, shift,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                pv.setRenderEffect(RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(cm)))
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("video_back_btn")) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", tint = colors.textPrimary)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            if (undoStack.isNotEmpty()) {
                                redoStack.addLast(config)
                                config = undoStack.removeLast()
                                canUndo = undoStack.isNotEmpty()
                                canRedo = redoStack.isNotEmpty()
                            }
                        },
                        enabled = canUndo
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.Undo, "Undo",
                            tint = if (canUndo) colors.textPrimary else colors.textMuted.copy(alpha = 0.4f)
                        )
                    }
                    IconButton(
                        onClick = {
                            if (redoStack.isNotEmpty()) {
                                undoStack.addLast(config)
                                config = redoStack.removeLast()
                                canUndo = undoStack.isNotEmpty()
                                canRedo = redoStack.isNotEmpty()
                            }
                        },
                        enabled = canRedo
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.Redo, "Redo",
                            tint = if (canRedo) colors.textPrimary else colors.textMuted.copy(alpha = 0.4f)
                        )
                    }
                    IconButton(onClick = { onSaveProject(config) }) {
                        Icon(Icons.Outlined.Save, "Save project", tint = colors.textSecondary)
                    }
                    IconButton(
                        onClick = {
                            exportResult = null
                            exportProgress = 0f
                            showExportSheet = true
                        },
                        modifier = Modifier.testTag("video_export_btn")
                    ) {
                        Icon(Icons.Outlined.IosShare, "Export video", tint = colors.accent)
                    }
                }
            }

            // Video Preview Surface
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color(0xFF080808))
                    .clickable {
                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                    },
                contentAlignment = Alignment.Center
            ) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            player = exoPlayer
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            playerViewRef = this
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                if (!isPlaying) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(Color(0xB3101010))
                            .border(0.8.dp, colors.accent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.PlayArrow, "Play", tint = colors.accent, modifier = Modifier.size(32.dp))
                    }
                }

                // Current timestamp badge
                Text(
                    text = "${formatDuration(positionMs)} / ${formatDuration(durationMs)}",
                    style = NumericValueStyle.copy(fontSize = 11.sp),
                    color = Color(0xFFF5F5F2),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(14.dp)
                        .background(Color(0xA6101010), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            // Bottom Controls Panel
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .border(0.5.dp, colors.border.copy(alpha = 0.5f))
                    .padding(vertical = 12.dp)
            ) {
                // Playback + Interactive Trim Timeline
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(onClick = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() }) {
                        Icon(
                            if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = colors.accent
                        )
                    }
                    VideoTrimTimeline(
                        durationMs = durationMs,
                        positionMs = positionMs,
                        trimStartMs = config.trimStartMs,
                        trimEndMs = if (config.trimEndMs > 0L) config.trimEndMs else durationMs,
                        onSeek = { ms -> exoPlayer.seekTo(ms) },
                        onTrimChanged = { s, e ->
                            config = config.copy(trimStartMs = s, trimEndMs = e)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(10.dp))

                val toolLabels = listOf("Trim", "Exposure", "Contrast", "Highlights", "Shadows", "Saturation", "Temp", "Tint", "Presets")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(toolLabels.size) { idx ->
                        DuskPillChip(
                            label = toolLabels[idx],
                            selected = activeTool == idx,
                            onClick = { activeTool = idx }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                when (activeTool) {
                    0 -> {
                        val effectiveEnd = if (config.trimEndMs > 0L) config.trimEndMs else durationMs
                        PrecisionAdjustmentSlider(
                            label = "Trim Start",
                            value = config.trimStartMs.toFloat(),
                            range = 0f..(effectiveEnd - 300L).coerceAtLeast(300L).toFloat(),
                            bipolar = false,
                            onValueChange = { s ->
                                config = config.copy(trimStartMs = s.toLong())
                                exoPlayer.seekTo(s.toLong())
                            },
                            onReset = { config = config.copy(trimStartMs = 0L) },
                            formatValue = { formatDuration(it.toLong()) }
                        )
                        PrecisionAdjustmentSlider(
                            label = "Trim End",
                            value = effectiveEnd.toFloat(),
                            range = (config.trimStartMs + 300L).coerceAtMost(durationMs).toFloat()..durationMs.toFloat(),
                            bipolar = false,
                            onValueChange = { e -> config = config.copy(trimEndMs = e.toLong()) },
                            onReset = { config = config.copy(trimEndMs = durationMs) },
                            formatValue = { formatDuration(it.toLong()) }
                        )
                    }
                    1 -> PrecisionAdjustmentSlider("Exposure", config.exposure, -2f..2f, { mutate(false) { c -> c.copy(exposure = it) } }, onReset = { mutate { c -> c.copy(exposure = 0f) } }, formatValue = { "%+.2f EV".format(it) })
                    2 -> PrecisionAdjustmentSlider("Contrast", config.contrast, -1f..1f, { mutate(false) { c -> c.copy(contrast = it) } }, onReset = { mutate { c -> c.copy(contrast = 0f) } })
                    3 -> PrecisionAdjustmentSlider("Highlights", config.highlights, -1f..1f, { mutate(false) { c -> c.copy(highlights = it) } }, onReset = { mutate { c -> c.copy(highlights = 0f) } })
                    4 -> PrecisionAdjustmentSlider("Shadows", config.shadows, -1f..1f, { mutate(false) { c -> c.copy(shadows = it) } }, onReset = { mutate { c -> c.copy(shadows = 0f) } })
                    5 -> PrecisionAdjustmentSlider("Saturation", config.saturation, -1f..1f, { mutate(false) { c -> c.copy(saturation = it) } }, onReset = { mutate { c -> c.copy(saturation = 0f) } })
                    6 -> PrecisionAdjustmentSlider("Temperature", config.temperature, -1f..1f, { mutate(false) { c -> c.copy(temperature = it) } }, onReset = { mutate { c -> c.copy(temperature = 0f) } }, formatValue = { "${(5500 + it * 2500).toInt()}K" })
                    7 -> PrecisionAdjustmentSlider("Tint", config.tint, -1f..1f, { mutate(false) { c -> c.copy(tint = it) } }, onReset = { mutate { c -> c.copy(tint = 0f) } })
                    8 -> LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(presets, key = { it.id }) { preset ->
                            DuskPillChip(
                                label = preset.name,
                                selected = config.presetId == preset.id,
                                onClick = {
                                    mutate { c ->
                                        c.blendedWithPreset(preset.config, 1.0f, preset.id)
                                            .copy(trimStartMs = c.trimStartMs, trimEndMs = c.trimEndMs)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        if (showExportSheet) {
            ModalBottomSheet(
                onDismissRequest = { if (!isExporting) showExportSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = colors.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp)
                        .padding(bottom = 32.dp)
                ) {
                    Text("Export Video (MP4)", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                    Spacer(Modifier.height(6.dp))
                    val effectiveEnd = if (config.trimEndMs > config.trimStartMs) config.trimEndMs else durationMs
                    Text(
                        text = "Range: ${formatDuration(config.trimStartMs)} – ${formatDuration(effectiveEnd)} (${formatDuration(effectiveEnd - config.trimStartMs)})",
                        style = NumericValueStyle,
                        color = colors.textSecondary
                    )
                    Spacer(Modifier.height(18.dp))

                    if (isExporting) {
                        LinearProgressIndicator(
                            progress = { exportProgress },
                            color = colors.accent,
                            trackColor = colors.border,
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp))
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Encoding MP4… ${(exportProgress * 100).toInt()}%",
                            style = NumericValueStyle,
                            color = colors.accent
                        )
                    }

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
                                        text = if (res.success) "Video saved (${DuskroomViewModel.formatBytes(res.fileSizeBytes)})" else (res.errorMessage ?: "Export failed"),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (res.success) colors.success else colors.danger
                                    )
                                }
                                if (res.success) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(res.displayLocation, style = NumericValueStyle.copy(fontSize = 10.sp), color = colors.textSecondary)
                                    Spacer(Modifier.height(12.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(
                                            onClick = { res.uri?.let(onShareUri) },
                                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Outlined.Share, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Share")
                                        }
                                        OutlinedButton(onClick = { showExportSheet = false }, modifier = Modifier.weight(1f)) {
                                            Text("Done", color = colors.textPrimary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (!isExporting && (exportResult == null || !exportResult!!.success)) {
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = {
                                isExporting = true
                                exportProgress = 0f
                                exportResult = null
                                onSaveProject(config)
                                val tempOut = storageManager.createExportTempVideoFile()
                                activeTransformer = VideoExportEngine.exportTrimmedAndGradedVideo(
                                    context = context,
                                    inputFile = File(mediaItem.localPath),
                                    outputFile = tempOut,
                                    config = config,
                                    durationMs = durationMs,
                                    onProgress = { p -> exportProgress = p },
                                    onSuccess = { outFile ->
                                        val saved = storageManager.saveVideoExportToGallery(outFile, mediaItem.title)
                                        exportResult = saved
                                        isExporting = false
                                    },
                                    onError = { err ->
                                        exportResult = ExportResult(false, "", errorMessage = err)
                                        isExporting = false
                                    }
                                )
                            },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Text("Render & Save MP4", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoTrimTimeline(
    durationMs: Long,
    positionMs: Long,
    trimStartMs: Long,
    trimEndMs: Long,
    onSeek: (Long) -> Unit,
    onTrimChanged: (Long, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DuskTheme.colors
    val dur = durationMs.coerceAtLeast(1L).toFloat()
    val startFrac = (trimStartMs / dur).coerceIn(0f, 0.96f)
    val endFrac = (trimEndMs / dur).coerceIn(startFrac + 0.04f, 1f)
    val playFrac = (positionMs / dur).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF1A1A1A))
            .pointerInput(durationMs, startFrac, endFrac) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val f = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    when {
                        kotlin.math.abs(f - startFrac) < 0.08f -> {
                            onTrimChanged((f * dur).toLong().coerceIn(0L, trimEndMs - 300L), trimEndMs)
                        }
                        kotlin.math.abs(f - endFrac) < 0.08f -> {
                            onTrimChanged(trimStartMs, (f * dur).toLong().coerceIn(trimStartMs + 300L, durationMs))
                        }
                        else -> onSeek((f * dur).toLong())
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Subtle frame ticks
            for (i in 1..15) {
                val tx = w * (i / 16f)
                drawLine(Color(0xFF2B2B2B), Offset(tx, 6f), Offset(tx, h - 6f), 1.dp.toPx())
            }
            // Active trimmed window
            val lx = w * startFrac
            val rx = w * endFrac
            drawRoundRect(
                color = colors.accent.copy(alpha = 0.2f),
                topLeft = Offset(lx, 2f),
                size = Size(rx - lx, h - 4f),
                cornerRadius = CornerRadius(4.dp.toPx())
            )
            // Trim handles
            drawRect(colors.accent, Offset(lx, 0f), Size(4.dp.toPx(), h))
            drawRect(colors.accent, Offset(rx - 4.dp.toPx(), 0f), Size(4.dp.toPx(), h))
            // Playhead
            val px = w * playFrac
            drawLine(Color(0xFFF5F5F2), Offset(px, 0f), Offset(px, h), 2.dp.toPx())
        }
    }
}
