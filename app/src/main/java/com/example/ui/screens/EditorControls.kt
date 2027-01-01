package com.example.ui.screens

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ColorWheelValue
import com.example.data.model.CropConfig
import com.example.data.model.CurvePoint
import com.example.data.model.EditConfig
import com.example.engine.ImageProcessor
import com.example.ui.components.PrecisionAdjustmentSlider
import com.example.ui.theme.DuskTheme
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import com.example.data.model.HslChannel
import com.example.ui.theme.NumericValueStyle
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

enum class CurveChannel(val label: String, val color: Color) {
    RGB("RGB", Color(0xFFF5F5F2)),
    RED("R", Color(0xFFE07067)),
    GREEN("G", Color(0xFF7EC28A)),
    BLUE("B", Color(0xFF72A7E0))
}

@Composable
fun InteractiveCurveEditor(
    points: List<CurvePoint>,
    channelColor: Color,
    onPointsChanged: (List<CurvePoint>) -> Unit,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DuskTheme.colors
    var activeIndex by remember { mutableIntStateOf(-1) }
    val sortedPoints = remember(points) { points.sortedBy { it.x } }
    val lut = remember(sortedPoints) { ImageProcessor.buildCurveLut(sortedPoints) }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(152.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF141414))
                .border(0.6.dp, colors.border, RoundedCornerShape(8.dp))
                .pointerInput(sortedPoints) {
                    detectTapGestures(
                        onDoubleTap = { onReset() },
                        onTap = { pos ->
                            val nx = (pos.x / size.width.toFloat()).coerceIn(0f, 1f)
                            val ny = (1f - pos.y / size.height.toFloat()).coerceIn(0f, 1f)
                            val existing = sortedPoints.indexOfFirst { hypot(it.x - nx, it.y - ny) < 0.08f }
                            if (existing != -1) {
                                // Remove interior point on tap if already close and > 2 points
                                if (existing in 1 until sortedPoints.lastIndex && sortedPoints.size > 2) {
                                    onDragStart()
                                    onPointsChanged(sortedPoints.toMutableList().apply { removeAt(existing) })
                                    onDragEnd()
                                }
                            } else if (sortedPoints.size < 7) {
                                onDragStart()
                                val next = (sortedPoints + CurvePoint(nx, ny)).sortedBy { it.x }
                                onPointsChanged(next)
                                onDragEnd()
                            }
                        }
                    )
                }
                .pointerInput(sortedPoints) {
                    detectDragGestures(
                        onDragStart = { pos ->
                            val nx = (pos.x / size.width.toFloat()).coerceIn(0f, 1f)
                            val ny = (1f - pos.y / size.height.toFloat()).coerceIn(0f, 1f)
                            var best = -1
                            var bestDist = 0.14f
                            sortedPoints.forEachIndexed { idx, pt ->
                                val d = hypot(pt.x - nx, pt.y - ny)
                                if (d < bestDist) {
                                    bestDist = d
                                    best = idx
                                }
                            }
                            activeIndex = best
                            if (best != -1) onDragStart()
                        },
                        onDragEnd = {
                            if (activeIndex != -1) onDragEnd()
                            activeIndex = -1
                        },
                        onDragCancel = {
                            if (activeIndex != -1) onDragEnd()
                            activeIndex = -1
                        },
                        onDrag = { change, _ ->
                            val idx = activeIndex
                            if (idx !in sortedPoints.indices) return@detectDragGestures
                            change.consume()
                            val nx = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                            val ny = (1f - change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                            val updated = sortedPoints.toMutableList()
                            val clampedX = when (idx) {
                                0 -> 0f
                                sortedPoints.lastIndex -> 1f
                                else -> nx.coerceIn(sortedPoints[idx - 1].x + 0.04f, sortedPoints[idx + 1].x - 0.04f)
                            }
                            updated[idx] = CurvePoint(clampedX, ny)
                            onPointsChanged(updated)
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Quarter grid
                for (i in 1..3) {
                    val fx = w * (i / 4f)
                    val fy = h * (i / 4f)
                    drawLine(Color(0xFF232323), Offset(fx, 0f), Offset(fx, h), strokeWidth = 1f)
                    drawLine(Color(0xFF232323), Offset(0f, fy), Offset(w, fy), strokeWidth = 1f)
                }

                // Identity diagonal
                drawLine(Color(0xFF3A3A3A), Offset(0f, h), Offset(w, 0f), strokeWidth = 1.dp.toPx())

                // Spline curve path from actual LUT
                val path = Path()
                for (i in 0..255 step 2) {
                    val x = w * (i / 255f)
                    val y = h * (1f - lut[i] / 255f)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.lineTo(w, h * (1f - lut[255] / 255f))
                drawPath(path, color = channelColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))

                // Control points
                sortedPoints.forEachIndexed { idx, pt ->
                    val cx = w * pt.x
                    val cy = h * (1f - pt.y)
                    val selected = idx == activeIndex
                    drawCircle(
                        color = Color(0xFF101010),
                        radius = if (selected) 8.dp.toPx() else 6.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = if (selected) colors.accent else channelColor,
                        radius = if (selected) 5.5.dp.toPx() else 4.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.8.dp.toPx())
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Drag points · Tap empty to add · Double-tap to reset",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                color = colors.textMuted
            )
            Text(
                text = "RESET",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                color = colors.accent,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onReset)
                    .padding(horizontal = 4.dp)
            )
        }
    }
}

@Composable
fun InteractiveColorWheel(
    title: String,
    value: ColorWheelValue,
    onChange: (ColorWheelValue) -> Unit,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DuskTheme.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .pointerInput(value) {
                        detectTapGestures(onDoubleTap = {
                            onDragStart()
                            onChange(ColorWheelValue())
                            onDragEnd()
                        })
                    }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { onDragStart() },
                            onDragEnd = { onDragEnd() },
                            onDragCancel = { onDragEnd() },
                            onDrag = { change, _ ->
                                change.consume()
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val maxR = min(cx, cy) * 0.92f
                                val dx = change.position.x - cx
                                val dy = change.position.y - cy
                                val dist = hypot(dx, dy).coerceAtMost(maxR)
                                val angle = ((atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI) + 360.0) % 360.0
                                onChange(value.copy(hue = angle.toFloat(), saturation = (dist / maxR).coerceIn(0f, 1f)))
                            }
                        )
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = min(size.width, size.height) / 2f * 0.92f

                    // Sweep hue gradient wheel
                    val hueStops = (0..360 step 30).map { deg ->
                        Color(AndroidColor.HSVToColor(floatArrayOf(deg.toFloat(), 0.72f, 0.95f)))
                    }
                    drawCircle(brush = Brush.sweepGradient(hueStops, center), radius = radius, center = center)
                    // Desaturated white/neutral center fade
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF282828), Color(0x88282828), Color.Transparent),
                            center = center,
                            radius = radius
                        ),
                        radius = radius,
                        center = center
                    )
                    // Hairline ring
                    drawCircle(color = colors.border, radius = radius, center = center, style = Stroke(1.dp.toPx()))
                    // Center crosshair
                    drawCircle(color = Color(0x55FFFFFF), radius = 2.dp.toPx(), center = center)

                    // Active puck
                    val rad = value.hue * PI / 180.0
                    val px = center.x + cos(rad).toFloat() * radius * value.saturation
                    val py = center.y + sin(rad).toFloat() * radius * value.saturation
                    drawCircle(color = Color(0xFF101010), radius = 8.dp.toPx(), center = Offset(px, py))
                    drawCircle(color = Color(0xFFF5F5F2), radius = 6.dp.toPx(), center = Offset(px, py), style = Stroke(1.8.dp.toPx()))
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title.uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp),
                        color = colors.textPrimary
                    )
                    if (value.saturation > 0.01f || value.luminance != 0f) {
                        Text(
                            text = "RESET",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                            color = colors.accent,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    onDragStart()
                                    onChange(ColorWheelValue())
                                    onDragEnd()
                                }
                                .padding(horizontal = 4.dp)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Hue ${value.hue.toInt()}°  ·  Sat ${(value.saturation * 100).toInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
                Spacer(Modifier.height(10.dp))
                PrecisionAdjustmentSlider(
                    label = "Luminance",
                    value = value.luminance,
                    range = -1f..1f,
                    onDragStart = onDragStart,
                    onDragEnd = onDragEnd,
                    onValueChange = { onChange(value.copy(luminance = it)) },
                    onReset = { onChange(value.copy(luminance = 0f)) },
                    modifier = Modifier.padding(horizontal = 0.dp)
                )
            }
        }
    }
}

@Composable
fun CropOverlayGuides(
    crop: CropConfig,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val l = crop.left * w
        val t = crop.top * h
        val r = crop.right * w
        val b = crop.bottom * h
        val cw = r - l
        val ch = b - t

        // Darkened outer matte
        drawRect(Color(0x99000000), Offset.Zero, Size(w, t))
        drawRect(Color(0x99000000), Offset(0f, b), Size(w, h - b))
        drawRect(Color(0x99000000), Offset(0f, t), Size(l, ch))
        drawRect(Color(0x99000000), Offset(r, t), Size(w - r, ch))

        // Rule of thirds lines
        val guideColor = Color(0x66F5F5F2)
        drawLine(guideColor, Offset(l + cw / 3f, t), Offset(l + cw / 3f, b), 0.75.dp.toPx())
        drawLine(guideColor, Offset(l + cw * 2f / 3f, t), Offset(l + cw * 2f / 3f, b), 0.75.dp.toPx())
        drawLine(guideColor, Offset(l, t + ch / 3f), Offset(r, t + ch / 3f), 0.75.dp.toPx())
        drawLine(guideColor, Offset(l, t + ch * 2f / 3f), Offset(r, t + ch * 2f / 3f), 0.75.dp.toPx())

        // Outer crop frame
        drawRect(Color(0xDDF5F5F2), Offset(l, t), Size(cw, ch), style = Stroke(1.2.dp.toPx()))

        // Crisp corner L-brackets
        val arm = 18.dp.toPx()
        val bw = 2.8.dp.toPx()
        val accent = Color(0xFFD6C7AE)
        // Top-left
        drawLine(accent, Offset(l, t), Offset(l + arm, t), bw)
        drawLine(accent, Offset(l, t), Offset(l, t + arm), bw)
        // Top-right
        drawLine(accent, Offset(r, t), Offset(r - arm, t), bw)
        drawLine(accent, Offset(r, t), Offset(r, t + arm), bw)
        // Bottom-left
        drawLine(accent, Offset(l, b), Offset(l + arm, b), bw)
        drawLine(accent, Offset(l, b), Offset(l, b - arm), bw)
        // Bottom-right
        drawLine(accent, Offset(r, b), Offset(r - arm, b), bw)
        drawLine(accent, Offset(r, b), Offset(r, b - arm), bw)
    }
}

private data class HslBandMeta(
    val index: Int,
    val label: String,
    val centerHue: Float,
    val swatchColor: Color
)

private val hslBands = listOf(
    HslBandMeta(0, "Red", 0f, Color(0xFFE05E54)),
    HslBandMeta(1, "Orange", 30f, Color(0xFFE5944E)),
    HslBandMeta(2, "Yellow", 60f, Color(0xFFDDC85A)),
    HslBandMeta(3, "Green", 120f, Color(0xFF69BC74)),
    HslBandMeta(4, "Blue", 220f, Color(0xFF5D9AE0)),
    HslBandMeta(5, "Purple", 285f, Color(0xFF9F77D6))
)

private fun normalizeSignedDegrees(angle: Float): Float {
    var a = angle % 360f
    if (a > 180f) a -= 360f
    if (a < -180f) a += 360f
    return a
}

@Composable
fun HslColorWheelPanel(
    config: EditConfig,
    selectedBand: Int,
    onSelectBand: (Int) -> Unit,
    onUpdateBand: (bandIndex: Int, HslChannel) -> Unit,
    onResetAllHsl: () -> Unit,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = DuskTheme.colors
    var activeSliderAxis by remember { mutableIntStateOf(2) } // 0=Hue, 1=Sat, 2=Lum (default Lum pairs with H+S wheel)
    val band = hslBands.getOrElse(selectedBand) { hslBands[0] }

    fun channelFor(idx: Int): HslChannel = when (idx) {
        0 -> config.hslRed
        1 -> config.hslOrange
        2 -> config.hslYellow
        3 -> config.hslGreen
        4 -> config.hslBlue
        else -> config.hslPurple
    }

    val activeChannel = channelFor(band.index)
    val anyModified = hslBands.any { m ->
        val c = channelFor(m.index)
        c.hue != 0f || c.saturation != 0f || c.luminance != 0f
    }
    val bandModified = activeChannel.hue != 0f || activeChannel.saturation != 0f || activeChannel.luminance != 0f

    Column(modifier = modifier.fillMaxWidth()) {
        // 6-band color swatch selector row with active indicator dots
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                hslBands.forEach { meta ->
                    val ch = channelFor(meta.index)
                    val isSelected = meta.index == band.index
                    val isChanged = ch.hue != 0f || ch.saturation != 0f || ch.luminance != 0f
                    Column(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectBand(meta.index) }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                            .testTag("hsl_band_${meta.label.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(meta.swatchColor)
                                .border(
                                    width = if (isSelected) 2.dp else 0.75.dp,
                                    color = if (isSelected) Color(0xFFF5F5F2) else Color(0x33FFFFFF),
                                    shape = CircleShape
                                )
                        )
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isSelected -> colors.accent
                                        isChanged -> meta.swatchColor.copy(alpha = 0.85f)
                                        else -> Color.Transparent
                                    }
                                )
                        )
                    }
                }
            }
            if (anyModified) {
                Text(
                    text = "RESET ALL",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.5.sp, letterSpacing = 0.8.sp),
                    color = colors.accent,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            onDragStart()
                            onResetAllHsl()
                            onDragEnd()
                        }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        // Main targeted HSL wheel beside tappable H / S / L axis metric cards
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Targeted Hue & Saturation Tuning Wheel
            Box(
                modifier = Modifier
                    .size(126.dp)
                    .pointerInput(band.index) {
                        detectTapGestures(
                            onDoubleTap = {
                                onDragStart()
                                onUpdateBand(band.index, HslChannel())
                                onDragEnd()
                            }
                        )
                    }
                    .pointerInput(band.index, activeChannel.luminance) {
                        detectDragGestures(
                            onDragStart = { onDragStart() },
                            onDragEnd = { onDragEnd() },
                            onDragCancel = { onDragEnd() },
                            onDrag = { change, _ ->
                                change.consume()
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val maxR = min(cx, cy) * 0.90f
                                val dx = change.position.x - cx
                                val dy = change.position.y - cy
                                val dist = hypot(dx, dy).coerceAtMost(maxR)
                                val touchAngle = ((atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI) + 360.0).toFloat() % 360f
                                val dAngle = normalizeSignedDegrees(touchAngle - band.centerHue).coerceIn(-90f, 90f)
                                val newHue = (dAngle / 90f).coerceIn(-1f, 1f)
                                val newSat = ((dist / maxR - 0.5f) * 2f).coerceIn(-1f, 1f)
                                onUpdateBand(band.index, activeChannel.copy(hue = newHue, saturation = newSat))
                            }
                        )
                    }
                    .testTag("hsl_tuning_wheel")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = min(size.width, size.height) / 2f * 0.90f
                    val neutralRadius = radius * 0.5f

                    val hueStops = (0..360 step 30).map { deg ->
                        Color(AndroidColor.HSVToColor(floatArrayOf(deg.toFloat(), 0.78f, 0.88f)))
                    }
                    drawCircle(
                        brush = Brush.sweepGradient(hueStops, center),
                        radius = radius,
                        center = center
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xE8202022), Color(0x9A202022), Color(0x18202022)),
                            center = center,
                            radius = radius
                        ),
                        radius = radius,
                        center = center
                    )

                    // Highlight active targeted sector (+/- 38°)
                    val arcSize = Size(radius * 2f, radius * 2f)
                    val arcTopLeft = Offset(center.x - radius, center.y - radius)
                    drawArc(
                        color = Color(0x30FFFFFF),
                        startAngle = band.centerHue - 38f,
                        sweepAngle = 76f,
                        useCenter = true,
                        topLeft = arcTopLeft,
                        size = arcSize
                    )
                    drawArc(
                        color = band.swatchColor.copy(alpha = 0.85f),
                        startAngle = band.centerHue - 38f,
                        sweepAngle = 76f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Neutral 0% Saturation dashed reference ring at 50% radius
                    drawCircle(
                        color = Color(0x70FFFFFF),
                        radius = neutralRadius,
                        center = center,
                        style = Stroke(
                            width = 0.9.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
                        )
                    )

                    val baseRad = band.centerHue * PI / 180.0
                    val anchorX = center.x + cos(baseRad).toFloat() * neutralRadius
                    val anchorY = center.y + sin(baseRad).toFloat() * neutralRadius
                    drawLine(
                        color = Color(0x55FFFFFF),
                        start = center,
                        end = Offset(
                            center.x + cos(baseRad).toFloat() * radius,
                            center.y + sin(baseRad).toFloat() * radius
                        ),
                        strokeWidth = 0.8.dp.toPx()
                    )

                    drawCircle(
                        color = Color(0x38FFFFFF),
                        radius = radius,
                        center = center,
                        style = Stroke(width = 0.8.dp.toPx())
                    )

                    // Active target puck position
                    val targetDeg = (band.centerHue + activeChannel.hue * 90f + 360f) % 360f
                    val targetRad = targetDeg * PI / 180.0
                    val puckDist = (radius * (0.5f + activeChannel.saturation * 0.5f)).coerceIn(4.dp.toPx(), radius)
                    val px = center.x + cos(targetRad).toFloat() * puckDist
                    val py = center.y + sin(targetRad).toFloat() * puckDist

                    if (bandModified) {
                        drawLine(
                            color = Color(0xAAF5F5F2),
                            start = Offset(anchorX, anchorY),
                            end = Offset(px, py),
                            strokeWidth = 1.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    drawCircle(color = Color(0xFF141416), radius = 3.5.dp.toPx(), center = Offset(anchorX, anchorY))
                    drawCircle(color = Color(0x99F5F5F2), radius = 2.6.dp.toPx(), center = Offset(anchorX, anchorY), style = Stroke(1.dp.toPx()))

                    val previewHue = (band.centerHue + activeChannel.hue * 32f + 360f) % 360f
                    val previewSat = (0.55f + activeChannel.saturation * 0.4f).coerceIn(0f, 1f)
                    val previewVal = (0.76f + activeChannel.luminance * 0.24f).coerceIn(0.25f, 1f)
                    val puckColor = Color(AndroidColor.HSVToColor(floatArrayOf(previewHue, previewSat, previewVal)))

                    drawCircle(color = Color(0xFF0E0E10), radius = 9.5.dp.toPx(), center = Offset(px, py))
                    drawCircle(color = puckColor, radius = 7.dp.toPx(), center = Offset(px, py))
                    drawCircle(color = Color(0xFFF5F5F2), radius = 7.5.dp.toPx(), center = Offset(px, py), style = Stroke(1.6.dp.toPx()))
                }
            }

            // Right column: band label + 3 spacious tappable H/S/L readout rows
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(band.swatchColor)
                        )
                        Text(
                            text = band.label.uppercase(),
                            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary
                        )
                    }
                    if (bandModified) {
                        Text(
                            text = "RESET",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.5.sp),
                            color = colors.accent,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    onDragStart()
                                    onUpdateBand(band.index, HslChannel())
                                    onDragEnd()
                                }
                                .padding(horizontal = 4.dp)
                        )
                    }
                }

                val axisRows = listOf(
                    Triple(0, "Hue", "${"%+d".format((activeChannel.hue * 32f).roundToInt())}°"),
                    Triple(1, "Saturation", "${"%+d".format((activeChannel.saturation * 100f).roundToInt())}%"),
                    Triple(2, "Luminance", "${"%+d".format((activeChannel.luminance * 100f).roundToInt())}%")
                )
                axisRows.forEach { (idx, label, formatted) ->
                    val sel = activeSliderAxis == idx
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (sel) Color(0xFF262629) else Color(0xFF1A1A1C))
                            .border(
                                0.6.dp,
                                if (sel) colors.accent.copy(alpha = 0.7f) else Color(0x1EFFFFFF),
                                RoundedCornerShape(7.dp)
                            )
                            .clickable { activeSliderAxis = idx }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 10.5.sp,
                                fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (sel) colors.textPrimary else colors.textSecondary
                        )
                        Text(
                            text = formatted,
                            style = NumericValueStyle.copy(fontSize = 11.sp),
                            color = if (sel) colors.accent else colors.textMuted
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Full-width precision slider for the selected axis (defaults to Luminance so wheel handles Hue+Sat directly)
        when (activeSliderAxis) {
            0 -> PrecisionAdjustmentSlider(
                label = "${band.label} Hue",
                value = activeChannel.hue,
                range = -1f..1f,
                onDragStart = onDragStart,
                onDragEnd = onDragEnd,
                onValueChange = { v -> onUpdateBand(band.index, activeChannel.copy(hue = v)) },
                onReset = { onUpdateBand(band.index, activeChannel.copy(hue = 0f)) },
                formatValue = { "${"%+d".format((it * 32f).roundToInt())}°" },
                hapticsEnabled = hapticsEnabled
            )
            1 -> PrecisionAdjustmentSlider(
                label = "${band.label} Saturation",
                value = activeChannel.saturation,
                range = -1f..1f,
                onDragStart = onDragStart,
                onDragEnd = onDragEnd,
                onValueChange = { v -> onUpdateBand(band.index, activeChannel.copy(saturation = v)) },
                onReset = { onUpdateBand(band.index, activeChannel.copy(saturation = 0f)) },
                hapticsEnabled = hapticsEnabled
            )
            else -> PrecisionAdjustmentSlider(
                label = "${band.label} Luminance",
                value = activeChannel.luminance,
                range = -1f..1f,
                onDragStart = onDragStart,
                onDragEnd = onDragEnd,
                onValueChange = { v -> onUpdateBand(band.index, activeChannel.copy(luminance = v)) },
                onReset = { onUpdateBand(band.index, activeChannel.copy(luminance = 0f)) },
                hapticsEnabled = hapticsEnabled
            )
        }
    }
}
