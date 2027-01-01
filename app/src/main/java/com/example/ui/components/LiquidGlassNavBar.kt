package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DuskTheme
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt

data class LiquidNavItem(
    val id: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

/**
 * Restrained, native-feeling translucent floating navigation capsule inspired by
 * iOS & Darkroom precision hardware aesthetics: neutral frosted fill, crisp 0.5dp
 * hairline rim, damped spring dragging, subtle haptic ticks, and gentle optical lensing.
 */
@Composable
fun LiquidGlassNavBar(
    items: List<LiquidNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    hapticsEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val colors = DuskTheme.colors
    val isDark = colors.isDark
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val count = items.size
    val lensPosition = remember { Animatable(selectedIndex.toFloat()) }
    var isDragging by remember { mutableStateOf(false) }
    var lastHapticIndex by remember { mutableIntStateOf(selectedIndex) }

    LaunchedEffect(selectedIndex, isDragging) {
        if (!isDragging) {
            lastHapticIndex = selectedIndex
            lensPosition.animateTo(
                targetValue = selectedIndex.toFloat(),
                animationSpec = spring(dampingRatio = 0.88f, stiffness = 460f)
            )
        }
    }

    val dragPresence by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 480f),
        label = "drag_presence"
    )

    // Quiet neutral frosted glass surfaces — zero rainbow glow or plastic gloss
    val dockFill = if (isDark) Color(0xDC1C1C1E) else Color(0xE6FBFBF9)
    val dockBorderTop = if (isDark) Color(0x2EFFFFFF) else Color(0x1F000000)
    val dockBorderBottom = if (isDark) Color(0x0FFFFFFF) else Color(0x12000000)

    val capsuleFillTop = if (isDark) Color(0x22FFFFFF) else Color(0x16000000)
    val capsuleFillBottom = if (isDark) Color(0x12FFFFFF) else Color(0x0D000000)
    val capsuleBorderTop = if (isDark) Color(0x2BFFFFFF) else Color(0x20FFFFFF)
    val capsuleBorderBottom = if (isDark) Color(0x08FFFFFF) else Color(0x12000000)

    val inactiveTint = if (isDark) Color(0xFF98989D) else Color(0xFF6E6E73)
    val activeTint = if (isDark) colors.accent else colors.textPrimary

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .height(60.dp)
                .shadow(
                    elevation = if (isDark) 18.dp else 12.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.55f else 0.14f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.65f else 0.18f)
                )
                .clip(CircleShape)
                .background(dockFill)
                .border(
                    width = 0.6.dp,
                    brush = Brush.verticalGradient(listOf(dockBorderTop, dockBorderBottom)),
                    shape = CircleShape
                )
        ) {
            val dockWidthPx = with(density) { maxWidth.toPx() }
            val dockHeightPx = with(density) { maxHeight.toPx() }
            val innerPadPx = with(density) { 4.dp.toPx() }
            val trackWidthPx = (dockWidthPx - innerPadPx * 2f).coerceAtLeast(1f)
            val slotWidthPx = trackWidthPx / count

            val curPos = lensPosition.value.coerceIn(0f, (count - 1).toFloat())
            val capsuleW = slotWidthPx
            val capsuleH = dockHeightPx - innerPadPx * 2f
            val capsuleCenterX = innerPadPx + slotWidthPx * (curPos + 0.5f)
            val capsuleLeft = (capsuleCenterX - capsuleW / 2f).coerceIn(innerPadPx, dockWidthPx - capsuleW - innerPadPx)
            val capsuleTop = innerPadPx
            val capsuleRadius = capsuleH / 2f

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(count, slotWidthPx, hapticsEnabled) {
                        detectTapGestures { offset ->
                            val tapped = ((offset.x - innerPadPx) / slotWidthPx)
                                .toInt()
                                .coerceIn(0, count - 1)
                            if (hapticsEnabled && tapped != selectedIndex) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                            onSelect(tapped)
                        }
                    }
                    .pointerInput(count, slotWidthPx, hapticsEnabled) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                isDragging = true
                                val target = ((offset.x - innerPadPx) / slotWidthPx - 0.5f)
                                    .coerceIn(0f, (count - 1).toFloat())
                                scope.launch {
                                    lensPosition.animateTo(target, spring(dampingRatio = 0.9f, stiffness = 900f))
                                }
                                val snapped = target.roundToInt().coerceIn(0, count - 1)
                                if (snapped != lastHapticIndex) {
                                    lastHapticIndex = snapped
                                    if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onSelect(snapped)
                                }
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val target = ((change.position.x - innerPadPx) / slotWidthPx - 0.5f)
                                    .coerceIn(0f, (count - 1).toFloat())
                                scope.launch { lensPosition.snapTo(target) }
                                val snapped = target.roundToInt().coerceIn(0, count - 1)
                                if (snapped != lastHapticIndex) {
                                    lastHapticIndex = snapped
                                    if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onSelect(snapped)
                                }
                            },
                            onDragEnd = {
                                val snapped = lensPosition.value.roundToInt().coerceIn(0, count - 1)
                                isDragging = false
                                onSelect(snapped)
                                scope.launch {
                                    lensPosition.animateTo(
                                        snapped.toFloat(),
                                        spring(dampingRatio = 0.88f, stiffness = 460f)
                                    )
                                }
                            },
                            onDragCancel = {
                                val snapped = lensPosition.value.roundToInt().coerceIn(0, count - 1)
                                isDragging = false
                                scope.launch {
                                    lensPosition.animateTo(
                                        snapped.toFloat(),
                                        spring(dampingRatio = 0.88f, stiffness = 460f)
                                    )
                                }
                            }
                        )
                    }
            ) {
                // Base muted icons & labels
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEachIndexed { idx, item ->
                        val distance = abs(curPos - idx)
                        val outsideAlpha = (1f - exp(-distance * distance * 6.0f)).coerceIn(0.25f, 1f)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .semantics {
                                    role = Role.Tab
                                    selected = idx == selectedIndex
                                    contentDescription = item.label
                                }
                                .testTag(item.testTag),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.graphicsLayer { alpha = outsideAlpha }
                            ) {
                                Icon(
                                    imageVector = item.unselectedIcon,
                                    contentDescription = null,
                                    tint = inactiveTint,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 9.5.sp,
                                        letterSpacing = 0.15.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = inactiveTint,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Subtle frosted active sliding capsule
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val expandY = dragPresence * 1.5.dp.toPx()
                    val expandX = dragPresence * 2.dp.toPx()
                    val topLeft = Offset(capsuleLeft - expandX, capsuleTop - expandY)
                    val rectSize = Size(capsuleW + expandX * 2f, capsuleH + expandY * 2f)
                    val r = (capsuleH + expandY * 2f) / 2f

                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(capsuleFillTop, capsuleFillBottom),
                            startY = topLeft.y,
                            endY = topLeft.y + rectSize.height
                        ),
                        topLeft = topLeft,
                        size = rectSize,
                        cornerRadius = CornerRadius(r)
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(capsuleBorderTop, capsuleBorderBottom),
                            startY = topLeft.y,
                            endY = topLeft.y + rectSize.height
                        ),
                        topLeft = topLeft,
                        size = rectSize,
                        cornerRadius = CornerRadius(r),
                        style = Stroke(width = 0.6.dp.toPx())
                    )
                }

                // Clipped optical active layer inside the sliding capsule (subtle scale, razor crisp)
                val lensPath = remember { Path() }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            clip = true
                            shape = object : androidx.compose.ui.graphics.Shape {
                                override fun createOutline(
                                    size: Size,
                                    layoutDirection: androidx.compose.ui.unit.LayoutDirection,
                                    density: androidx.compose.ui.unit.Density
                                ): androidx.compose.ui.graphics.Outline {
                                    lensPath.reset()
                                    val expandY = dragPresence * with(density) { 1.5.dp.toPx() }
                                    val expandX = dragPresence * with(density) { 2.dp.toPx() }
                                    val r = (capsuleH + expandY * 2f) / 2f
                                    lensPath.addRoundRect(
                                        RoundRect(
                                            rect = Rect(
                                                left = capsuleLeft - expandX,
                                                top = capsuleTop - expandY,
                                                right = capsuleLeft + capsuleW + expandX,
                                                bottom = capsuleTop + capsuleH + expandY
                                            ),
                                            cornerRadius = CornerRadius(r, r)
                                        )
                                    )
                                    return androidx.compose.ui.graphics.Outline.Generic(lensPath)
                                }
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items.forEachIndexed { idx, item ->
                            val distance = abs(curPos - idx)
                            val bell = exp(-distance * distance * 4.5f)
                            val subtleZoom = 1.0f + bell * (0.04f + dragPresence * 0.04f)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = subtleZoom
                                        scaleY = subtleZoom
                                    }
                                ) {
                                    Icon(
                                        imageVector = item.selectedIcon,
                                        contentDescription = null,
                                        tint = activeTint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = 9.5.sp,
                                            letterSpacing = 0.15.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = activeTint,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Quiet neutral translucent floating rail for tablet / foldable wide layouts.
 */
@Composable
fun LiquidGlassNavRail(
    items: List<LiquidNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DuskTheme.colors
    val isDark = colors.isDark
    val dockFill = if (isDark) Color(0xDC1C1C1E) else Color(0xE6FBFBF9)
    val rimColor = if (isDark) Color(0x26FFFFFF) else Color(0x1C000000)

    Box(
        modifier = modifier
            .fillMaxHeight()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 12.dp, top = 16.dp, bottom = 16.dp, end = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(68.dp)
                .shadow(
                    elevation = if (isDark) 14.dp else 10.dp,
                    shape = RoundedCornerShape(34.dp),
                    ambientColor = Color.Black.copy(alpha = 0.4f)
                )
                .clip(RoundedCornerShape(34.dp))
                .background(dockFill)
                .border(0.6.dp, rimColor, RoundedCornerShape(34.dp))
                .padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DuskMonogramMark(modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(10.dp))
            items.forEachIndexed { idx, item ->
                val isSelected = idx == selectedIndex
                val bgAlpha by animateFloatAsState(if (isSelected) 1f else 0f, tween(180), label = "rail_bg")
                val iconColor by animateColorAsState(
                    if (isSelected) (if (isDark) colors.accent else colors.textPrimary)
                    else (if (isDark) Color(0xFF98989D) else Color(0xFF6E6E73)),
                    tween(180),
                    label = "rail_tint"
                )
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(
                            if (isDark) Color.White.copy(alpha = 0.11f * bgAlpha)
                            else Color.Black.copy(alpha = 0.07f * bgAlpha)
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelect(idx) }
                        )
                        .testTag(item.testTag),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            if (isSelected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = item.label,
                            tint = iconColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp),
                            color = iconColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
