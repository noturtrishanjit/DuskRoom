package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.HistogramData
import com.example.ui.theme.DuskTheme
import com.example.ui.theme.NumericValueStyle
import com.example.ui.theme.WordmarkStyle
import kotlin.math.abs

@Composable
fun DuskWordmark(
    modifier: Modifier = Modifier,
    color: Color = DuskTheme.colors.textPrimary,
    showMark: Boolean = true
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (showMark) {
            DuskMonogramMark(
                color = DuskTheme.colors.accent,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = "DUSKROOM",
            style = WordmarkStyle,
            color = color
        )
    }
}

@Composable
fun DuskMonogramMark(
    modifier: Modifier = Modifier,
    color: Color = DuskTheme.colors.accent
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.14f
        val dPath = Path().apply {
            moveTo(w * 0.2f, h * 0.12f)
            lineTo(w * 0.48f, h * 0.12f)
            cubicTo(w * 0.85f, h * 0.12f, w * 0.85f, h * 0.88f, w * 0.48f, h * 0.88f)
            lineTo(w * 0.2f, h * 0.88f)
            close()
        }
        drawPath(dPath, color = color, style = Stroke(width = stroke, cap = StrokeCap.Butt))
        // Dusk horizon slit
        drawLine(
            color = color,
            start = Offset(w * 0.08f, h * 0.50f),
            end = Offset(w * 0.92f, h * 0.50f),
            strokeWidth = stroke * 0.7f
        )
    }
}

@Composable
fun DuskPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    val colors = DuskTheme.colors
    val isDark = colors.isDark
    val bg = if (selected) colors.accent else if (isDark) Color(0xFF232325) else Color(0xFFEAE9E4)
    val fg = if (selected) colors.onAccent else colors.textSecondary
    val borderColor = if (selected) colors.accent else if (isDark) Color(0x1FFFFFFF) else Color(0x14000000)

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(100.dp))
            .background(bg)
            .border(0.6.dp, borderColor, RoundedCornerShape(100.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PrecisionAdjustmentSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onDragStart: () -> Unit = {},
    onDragEnd: () -> Unit = {},
    onReset: () -> Unit = {},
    formatValue: (Float) -> String = { v ->
        val pct = (v * 100f).toInt()
        if (pct > 0) "+$pct" else "$pct"
    },
    hapticsEnabled: Boolean = true,
    bipolar: Boolean = range.start < 0f && range.endInclusive > 0f,
    modifier: Modifier = Modifier
) {
    val colors = DuskTheme.colors
    val view = LocalView.current
    val span = (range.endInclusive - range.start).coerceAtLeast(0.001f)
    val normalized = ((value - range.start) / span).coerceIn(0f, 1f)
    val zeroNorm = if (bipolar) ((-range.start) / span).coerceIn(0f, 1f) else 0f
    val isModified = abs(value - (if (bipolar) 0f else range.start)) > span * 0.005f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.1.sp),
                color = if (isModified) colors.textPrimary else colors.textSecondary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isModified) {
                    Text(
                        text = "RESET",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                        color = colors.accent,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(4.dp))
                            .clickable(onClick = onReset)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = formatValue(value),
                    style = NumericValueStyle,
                    color = if (isModified) colors.accent else colors.textMuted
                )
            }
        }

        // Precision minimalist ruler-style scrub track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .pointerInput(range) {
                    detectTapGestures(
                        onDoubleTap = { onReset() },
                        onTap = { offset ->
                            val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            onDragStart()
                            onValueChange(range.start + frac * span)
                            onDragEnd()
                        }
                    )
                }
                .pointerInput(range) {
                    var lastDetent = false
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            onDragStart()
                            val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            onValueChange(range.start + frac * span)
                        },
                        onDragEnd = { onDragEnd() },
                        onDragCancel = { onDragEnd() },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                            var raw = range.start + frac * span
                            val snapZero = bipolar && abs(frac - zeroNorm) < 0.022f
                            if (snapZero) {
                                raw = 0f
                                if (hapticsEnabled && !lastDetent) {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                }
                            }
                            lastDetent = snapZero
                            onValueChange(raw.coerceIn(range.start, range.endInclusive))
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
            ) {
                val cy = size.height / 2f
                val w = size.width

                // Subtle tick marks
                val ticks = 24
                for (i in 0..ticks) {
                    val tx = w * (i.toFloat() / ticks)
                    val isCenter = bipolar && i == ticks / 2
                    val tickH = if (isCenter) 14.dp.toPx() else if (i % 6 == 0) 8.dp.toPx() else 4.dp.toPx()
                    drawLine(
                        color = if (isCenter) colors.textMuted else colors.border.copy(alpha = 0.8f),
                        start = Offset(tx, cy - tickH / 2f),
                        end = Offset(tx, cy + tickH / 2f),
                        strokeWidth = if (isCenter) 1.5.dp.toPx() else 1.dp.toPx()
                    )
                }

                // Base track hairline
                drawLine(
                    color = colors.border,
                    start = Offset(0f, cy),
                    end = Offset(w, cy),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Active fill segment
                val startX = if (bipolar) w * zeroNorm else 0f
                val endX = w * normalized
                drawLine(
                    color = if (isModified) colors.accent else colors.textSecondary,
                    start = Offset(startX, cy),
                    end = Offset(endX, cy),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Minimalist crisp circular thumb with hairline border
                drawCircle(
                    color = colors.background,
                    radius = 8.5.dp.toPx(),
                    center = Offset(endX, cy)
                )
                drawCircle(
                    color = if (isModified) colors.accent else colors.textPrimary,
                    radius = 6.dp.toPx(),
                    center = Offset(endX, cy)
                )
            }
        }
    }
}

enum class HistogramDisplayMode(val label: String) {
    RGB("RGB"),
    LUMA("LUMA"),
    PARADE("PARADE")
}

@Composable
fun DuskHistogramView(
    histogram: HistogramData,
    modifier: Modifier = Modifier,
    isOriginal: Boolean = false
) {
    val colors = DuskTheme.colors
    var expanded by remember { mutableStateOf(false) }
    var mode by remember { mutableStateOf(HistogramDisplayMode.RGB) }

    val shadowClipPct = histogram.clippedShadows * 100f
    val highlightClipPct = histogram.clippedHighlights * 100f
    val shadowWarn = shadowClipPct >= 0.8f
    val highlightWarn = highlightClipPct >= 0.8f

    Column(
        modifier = modifier
            .animateContentSize()
            .widthIn(min = if (expanded) 216.dp else 124.dp, max = if (expanded) 232.dp else 132.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xCC141416))
            .border(0.6.dp, Color(0x28FFFFFF), RoundedCornerShape(10.dp))
            .clickable { expanded = !expanded }
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("live_rgb_histogram")
    ) {
        // Header row (mode / live badge / clipping indicator dots)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(if (isOriginal) Color(0xFF9E9D97) else Color(0xFF83C98F))
                )
                Text(
                    text = if (isOriginal) "ORIG" else mode.label,
                    style = NumericValueStyle.copy(fontSize = 8.5.sp, letterSpacing = 0.8.sp, fontWeight = FontWeight.SemiBold),
                    color = if (isOriginal) colors.accent else Color(0xCCF5F5F2)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Left shadow clip dot
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(if (shadowWarn) Color(0xFF5FA5F5) else Color(0x28FFFFFF))
                )
                // Right highlight clip dot
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(if (highlightWarn) Color(0xFFE96F65) else Color(0x28FFFFFF))
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        // Live Scope Canvas
        val scopeHeight = if (expanded) 78.dp else 40.dp
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(scopeHeight)
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            val w = size.width
            val h = size.height
            val bins = histogram.luminance.size
            if (bins < 2) return@Canvas

            // Subtle vertical exposure stop grid lines (Shadows / Midtones / Highlights)
            for (i in 1..3) {
                val gx = w * (i / 4f)
                drawLine(
                    color = Color(0x22FFFFFF),
                    start = Offset(gx, 0f),
                    end = Offset(gx, h),
                    strokeWidth = 0.75.dp.toPx()
                )
            }
            // Baseline
            drawLine(
                color = Color(0x33FFFFFF),
                start = Offset(0f, h - 0.5f),
                end = Offset(w, h - 0.5f),
                strokeWidth = 0.75.dp.toPx()
            )

            fun drawSeries(
                values: FloatArray,
                fillColor: Color,
                strokeColor: Color,
                xStart: Float = 0f,
                xWidth: Float = w,
                blendMode: BlendMode = BlendMode.SrcOver
            ) {
                val fillPath = Path()
                val strokePath = Path()
                fillPath.moveTo(xStart, h)
                for (i in 0 until bins) {
                    val x = xStart + xWidth * (i.toFloat() / (bins - 1))
                    val y = h - (values[i].coerceIn(0f, 1f) * (h - 2f))
                    fillPath.lineTo(x, y)
                    if (i == 0) strokePath.moveTo(x, y) else strokePath.lineTo(x, y)
                }
                fillPath.lineTo(xStart + xWidth, h)
                fillPath.close()
                drawPath(fillPath, color = fillColor, blendMode = blendMode)
                drawPath(
                    strokePath,
                    color = strokeColor,
                    style = Stroke(width = 1.dp.toPx()),
                    blendMode = blendMode
                )
            }

            when (mode) {
                HistogramDisplayMode.RGB -> {
                    // Screen-blended additive RGB channels match pro photo/video scopes
                    drawSeries(
                        histogram.red,
                        fillColor = Color(0x5AE05E54),
                        strokeColor = Color(0xD9F0736A),
                        blendMode = BlendMode.Screen
                    )
                    drawSeries(
                        histogram.green,
                        fillColor = Color(0x5A58C26E),
                        strokeColor = Color(0xD97AD98C),
                        blendMode = BlendMode.Screen
                    )
                    drawSeries(
                        histogram.blue,
                        fillColor = Color(0x5A4F94E8),
                        strokeColor = Color(0xD96FB0FA),
                        blendMode = BlendMode.Screen
                    )
                    // Fine luminance envelope trace
                    val lPath = Path()
                    for (i in 0 until bins) {
                        val x = w * (i.toFloat() / (bins - 1))
                        val y = h - (histogram.luminance[i].coerceIn(0f, 1f) * (h - 2f))
                        if (i == 0) lPath.moveTo(x, y) else lPath.lineTo(x, y)
                    }
                    drawPath(lPath, color = Color(0x99F5F5F2), style = Stroke(width = 0.85.dp.toPx()))
                }

                HistogramDisplayMode.LUMA -> {
                    drawSeries(
                        histogram.luminance,
                        fillColor = Color(0x42F5F5F2),
                        strokeColor = Color(0xE6F5F5F2)
                    )
                }

                HistogramDisplayMode.PARADE -> {
                    val gap = 4.dp.toPx()
                    val colW = (w - gap * 2f) / 3f
                    drawSeries(histogram.red, Color(0x4AE05E54), Color(0xE6F0736A), 0f, colW)
                    drawSeries(histogram.green, Color(0x4A58C26E), Color(0xE67AD98C), colW + gap, colW)
                    drawSeries(histogram.blue, Color(0x4A4F94E8), Color(0xE66FB0FA), (colW + gap) * 2f, colW)
                }
            }

            // Tiny clipping triangles in top corners when shadows or highlights clip
            if (shadowWarn) {
                val tri = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(6.dp.toPx(), 0f)
                    lineTo(0f, 6.dp.toPx())
                    close()
                }
                drawPath(tri, Color(0xFF5FA5F5))
            }
            if (highlightWarn) {
                val tri = Path().apply {
                    moveTo(w, 0f)
                    lineTo(w - 6.dp.toPx(), 0f)
                    lineTo(w, 6.dp.toPx())
                    close()
                }
                drawPath(tri, Color(0xFFE96F65))
            }
        }

        // Expanded pro telemetry: channel averages, clipping %, and mode toggle strip
        if (expanded) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "R ${(histogram.meanR * 255).toInt()}",
                    style = NumericValueStyle.copy(fontSize = 9.sp),
                    color = Color(0xFFF0736A)
                )
                Text(
                    text = "G ${(histogram.meanG * 255).toInt()}",
                    style = NumericValueStyle.copy(fontSize = 9.sp),
                    color = Color(0xFF7AD98C)
                )
                Text(
                    text = "B ${(histogram.meanB * 255).toInt()}",
                    style = NumericValueStyle.copy(fontSize = 9.sp),
                    color = Color(0xFF6FB0FA)
                )
                Text(
                    text = "L ${(histogram.meanLum * 100).toInt()}%",
                    style = NumericValueStyle.copy(fontSize = 9.sp),
                    color = Color(0xCCF5F5F2)
                )
            }
            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "SHD ${"%.1f".format(shadowClipPct)}%",
                    style = NumericValueStyle.copy(fontSize = 8.5.sp),
                    color = if (shadowWarn) Color(0xFF5FA5F5) else Color(0x88FFFFFF)
                )
                Text(
                    text = "HLT ${"%.1f".format(highlightClipPct)}%",
                    style = NumericValueStyle.copy(fontSize = 8.5.sp),
                    color = if (highlightWarn) Color(0xFFE96F65) else Color(0x88FFFFFF)
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                HistogramDisplayMode.entries.forEach { m ->
                    val sel = mode == m
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (sel) Color(0x2ED6C7AE) else Color(0x16FFFFFF))
                            .border(
                                0.5.dp,
                                if (sel) colors.accent.copy(alpha = 0.7f) else Color(0x1EFFFFFF),
                                RoundedCornerShape(6.dp)
                            )
                            .clickable { mode = m }
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = m.label,
                            style = NumericValueStyle.copy(
                                fontSize = 8.5.sp,
                                letterSpacing = 0.6.sp,
                                fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (sel) colors.accent else Color(0xB3FFFFFF)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DuskGlassSurface(
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(14.dp),
    content: @Composable () -> Unit
) {
    val colors = DuskTheme.colors
    val isDark = colors.isDark
    Surface(
        modifier = modifier,
        shape = shape,
        color = if (isDark) Color(0xD61C1C1E) else Color(0xE6FBFBF9),
        border = BorderStroke(
            width = 0.6.dp,
            color = if (isDark) Color(0x26FFFFFF) else Color(0x18000000)
        ),
        content = content
    )
}

@Composable
fun SectionDividerLabel(
    title: String,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    val colors = DuskTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = colors.textMuted
            )
            trailing?.invoke()
        }
        Spacer(Modifier.height(10.dp))
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 20.dp),
            thickness = 0.5.dp,
            color = colors.border.copy(alpha = 0.7f)
        )
    }
}

@Composable
fun SubtleBadge(
    label: String,
    color: Color = DuskTheme.colors.accent,
    bgColor: Color = color.copy(alpha = 0.14f),
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
            .border(0.5.dp, color.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp, letterSpacing = 0.9.sp),
            color = color
        )
    }
}

@Composable
fun SmallStatusDot(color: Color = DuskTheme.colors.accent) {
    Box(
        modifier = Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(color)
    )
}
