package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.example.data.model.ColorWheelValue
import com.example.data.model.CropConfig
import com.example.data.model.CurvePoint
import com.example.data.model.EditConfig
import com.example.data.model.HslChannel
import com.example.data.model.MaskConfig
import com.example.data.model.MaskTarget
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class HistogramData(
    val luminance: FloatArray = FloatArray(64),
    val red: FloatArray = FloatArray(64),
    val green: FloatArray = FloatArray(64),
    val blue: FloatArray = FloatArray(64),
    val clippedShadows: Float = 0f,
    val clippedHighlights: Float = 0f,
    val meanR: Float = 0f,
    val meanG: Float = 0f,
    val meanB: Float = 0f,
    val meanLum: Float = 0f
)

object ImageProcessor {

    /**
     * Applies full non-destructive EditConfig to a source bitmap.
     * Caller should pass a preview-scaled bitmap for interactive scrubbing,
     * or full-resolution bitmap for final export.
     */
    fun process(
        source: Bitmap,
        config: EditConfig,
        applyCrop: Boolean = true,
        isPreview: Boolean = false,
        lut3d: CubeLut3D? = null
    ): Bitmap {
        val working = if (applyCrop && !config.crop.isDefault) {
            applyGeometry(source, config.crop)
        } else {
            source.copy(Bitmap.Config.ARGB_8888, true)
        }

        val w = working.width
        val h = working.height
        if (w <= 0 || h <= 0) return working

        val total = w * h
        val pixels = IntArray(total)
        working.getPixels(pixels, 0, w, 0, 0, w, h)

        val basePixelsForMask = if (config.mask.enabled) pixels.copyOf() else null

        // 1. Build 1D tonal LUTs for fast high-precision tonal grading
        val masterLut = buildMasterToneLut(config)
        val rCurveLut = buildCurveLut(config.redCurve)
        val gCurveLut = buildCurveLut(config.greenCurve)
        val bCurveLut = buildCurveLut(config.blueCurve)

        // Gain multipliers from WB & RGB channel adjustments
        val rGain = (1f + config.temperature * 0.24f + config.tint * 0.08f + config.redGain * 0.8f).coerceIn(0.4f, 1.8f)
        val gGain = (1f - config.tint * 0.14f + config.greenGain * 0.8f).coerceIn(0.4f, 1.8f)
        val bGain = (1f - config.temperature * 0.24f + config.tint * 0.08f + config.blueGain * 0.8f).coerceIn(0.4f, 1.8f)

        val satFactor = (1f + config.saturation).coerceIn(0f, 2.2f)
        val vibAmount = config.vibrance
        val highlightsAdj = config.highlights
        val shadowsAdj = config.shadows
        val hasHsl = config.hslRed != HslChannel() || config.hslOrange != HslChannel() ||
            config.hslYellow != HslChannel() || config.hslGreen != HslChannel() ||
            config.hslBlue != HslChannel() || config.hslPurple != HslChannel()

        val shColor = wheelToRgbOffset(config.shadowsWheel)
        val midColor = wheelToRgbOffset(config.midtonesWheel)
        val hiColor = wheelToRgbOffset(config.highlightsWheel)
        val hasWheels = config.shadowsWheel.saturation > 0.01f || config.shadowsWheel.luminance != 0f ||
            config.midtonesWheel.saturation > 0.01f || config.midtonesWheel.luminance != 0f ||
            config.highlightsWheel.saturation > 0.01f || config.highlightsWheel.luminance != 0f

        val vignetteAmt = config.vignette
        val grainAmt = config.grain
        val caAmt = config.chromaticAberration

        // Optional chromatic aberration source snapshot
        val caSource = if (caAmt > 0.01f) pixels.copyOf() else null
        val caShift = if (caAmt > 0.01f) ((caAmt * (if (isPreview) 3f else 6f)).roundToInt()).coerceAtLeast(1) else 0

        val invW = 1f / max(1, w - 1)
        val invH = 1f / max(1, h - 1)

        val hsv = FloatArray(3)
        val lutOut = FloatArray(3)
        val lutMix = if (lut3d != null && config.lutIntensity > 0.005f) config.lutIntensity.coerceIn(0f, 1f) else 0f

        var idx = 0
        for (y in 0 until h) {
            val ny = y * invH * 2f - 1f
            val ny2 = ny * ny
            val rowOffset = y * w
            for (x in 0 until w) {
                val p = pixels[idx]
                val a = p and 0xFF000000.toInt()
                var r: Float
                var g: Float
                var b: Float

                if (caSource != null && caShift > 0) {
                    val nx = x * invW * 2f - 1f
                    val dist = sqrt(nx * nx + ny2)
                    val offset = (dist * caShift).roundToInt()
                    val rx = (x + offset).coerceIn(0, w - 1)
                    val bx = (x - offset).coerceIn(0, w - 1)
                    val pr = caSource[rowOffset + rx]
                    val pb = caSource[rowOffset + bx]
                    r = ((pr shr 16) and 0xFF) / 255f
                    g = ((p shr 8) and 0xFF) / 255f
                    b = (pb and 0xFF) / 255f
                } else {
                    r = ((p shr 16) and 0xFF) / 255f
                    g = ((p shr 8) and 0xFF) / 255f
                    b = (p and 0xFF) / 255f
                }

                // White balance & RGB gain
                r = (r * rGain).coerceIn(0f, 1f)
                g = (g * gGain).coerceIn(0f, 1f)
                b = (b * bGain).coerceIn(0f, 1f)

                // Highlights & shadows recovery
                if (highlightsAdj != 0f || shadowsAdj != 0f) {
                    val lum = 0.299f * r + 0.587f * g + 0.114f * b
                    if (shadowsAdj != 0f) {
                        val sMask = (1f - lum).let { it * it }
                        val lift = shadowsAdj * 0.36f * sMask
                        r = (r + lift).coerceIn(0f, 1f)
                        g = (g + lift).coerceIn(0f, 1f)
                        b = (b + lift).coerceIn(0f, 1f)
                    }
                    if (highlightsAdj != 0f) {
                        val hMask = lum * lum
                        val shift = highlightsAdj * 0.36f * hMask
                        r = (r + shift).coerceIn(0f, 1f)
                        g = (g + shift).coerceIn(0f, 1f)
                        b = (b + shift).coerceIn(0f, 1f)
                    }
                }

                // Master tone LUT (exposure, brightness, contrast, whites, blacks, dehaze, fade, master RGB curve)
                var ri = (r * 255f).roundToInt().coerceIn(0, 255)
                var gi = (g * 255f).roundToInt().coerceIn(0, 255)
                var bi = (b * 255f).roundToInt().coerceIn(0, 255)

                ri = rCurveLut[masterLut[ri]]
                gi = gCurveLut[masterLut[gi]]
                bi = bCurveLut[masterLut[bi]]

                r = ri / 255f
                g = gi / 255f
                b = bi / 255f

                // Darkroom Black & White color-filter channel mixer (runs before split toning so prints can be toned)
                if (config.bwFilter != "NONE") {
                    val (wr, wg, wb) = when (config.bwFilter) {
                        "RED" -> Triple(0.62f, 0.30f, 0.08f)
                        "ORANGE" -> Triple(0.50f, 0.40f, 0.10f)
                        "YELLOW" -> Triple(0.38f, 0.48f, 0.14f)
                        "GREEN" -> Triple(0.18f, 0.68f, 0.14f)
                        "BLUE" -> Triple(0.14f, 0.30f, 0.56f)
                        else -> Triple(0.299f, 0.587f, 0.114f)
                    }
                    val mono = (r * wr + g * wg + b * wb).coerceIn(0f, 1f)
                    r = mono; g = mono; b = mono
                } else {
                    // HSL Mixer
                    if (hasHsl) {
                        Color.RGBToHSV(
                            (r * 255f).roundToInt().coerceIn(0, 255),
                            (g * 255f).roundToInt().coerceIn(0, 255),
                            (b * 255f).roundToInt().coerceIn(0, 255),
                            hsv
                        )
                        if (hsv[1] > 0.04f) {
                            val band = hslBlend(hsv[0], config)
                            if (band != null) {
                                hsv[0] = (hsv[0] + band[0] * 32f + 360f) % 360f
                                hsv[1] = (hsv[1] * (1f + band[1])).coerceIn(0f, 1f)
                                hsv[2] = (hsv[2] * (1f + band[2] * 0.45f)).coerceIn(0f, 1f)
                                val out = Color.HSVToColor(hsv)
                                r = ((out shr 16) and 0xFF) / 255f
                                g = ((out shr 8) and 0xFF) / 255f
                                b = (out and 0xFF) / 255f
                            }
                        }
                    }

                    if (satFactor != 1f || vibAmount != 0f) {
                        // Saturation & Vibrance
                        val gray = 0.299f * r + 0.587f * g + 0.114f * b
                        val mx = max(r, max(g, b))
                        val mn = min(r, min(g, b))
                        val curSat = mx - mn
                        val vibScale = if (vibAmount != 0f) {
                            1f + vibAmount * (1f - curSat) * 0.9f
                        } else 1f
                        val totalSat = (satFactor * vibScale).coerceIn(0f, 2.4f)
                        r = (gray + (r - gray) * totalSat).coerceIn(0f, 1f)
                        g = (gray + (g - gray) * totalSat).coerceIn(0f, 1f)
                        b = (gray + (b - gray) * totalSat).coerceIn(0f, 1f)
                    }
                }

                // Split toning color wheels with balance control
                if (hasWheels) {
                    val lum = (0.299f * r + 0.587f * g + 0.114f * b + config.splitBalance * 0.22f).coerceIn(0f, 1f)
                    val sw = ((1f - lum * 1.9f).coerceIn(0f, 1f)).let { it * it }
                    val hw = (((lum - 0.45f) * 1.85f).coerceIn(0f, 1f)).let { it * it }
                    val mw = (1f - abs(lum - 0.5f) * 2.1f).coerceIn(0f, 1f)

                    r = (r + shColor[0] * sw + midColor[0] * mw + hiColor[0] * hw).coerceIn(0f, 1f)
                    g = (g + shColor[1] * sw + midColor[1] * mw + hiColor[1] * hw).coerceIn(0f, 1f)
                    b = (b + shColor[2] * sw + midColor[2] * mw + hiColor[2] * hw).coerceIn(0f, 1f)
                }

                // 3D Look-Up Table (.cube) with trilinear interpolation blended by intensity
                if (lut3d != null && lutMix > 0f) {
                    lut3d.apply(r, g, b, lutOut)
                    r = r + (lutOut[0] - r) * lutMix
                    g = g + (lutOut[1] - g) * lutMix
                    b = b + (lutOut[2] - b) * lutMix
                }

                // Vignette
                if (vignetteAmt != 0f) {
                    val nx = x * invW * 2f - 1f
                    val d2 = nx * nx + ny2
                    val vFactor = ((d2 - 0.35f) * 0.65f).coerceIn(0f, 1.2f)
                    val mult = (1f - vignetteAmt * vFactor * 0.85f).coerceIn(0.08f, 1.45f)
                    r = (r * mult).coerceIn(0f, 1f)
                    g = (g * mult).coerceIn(0f, 1f)
                    b = (b * mult).coerceIn(0f, 1f)
                }

                // Film grain (luminance weighted so midtones feel organic)
                if (grainAmt > 0.01f) {
                    val lum = 0.299f * r + 0.587f * g + 0.114f * b
                    val weight = 1f - abs(lum - 0.45f) * 1.15f
                    val noise = pseudoNoise(x, y) * grainAmt * 0.14f * weight.coerceIn(0.3f, 1f)
                    r = (r + noise).coerceIn(0f, 1f)
                    g = (g + noise).coerceIn(0f, 1f)
                    b = (b + noise).coerceIn(0f, 1f)
                }

                pixels[idx] = a or
                    ((r * 255f).roundToInt().coerceIn(0, 255) shl 16) or
                    ((g * 255f).roundToInt().coerceIn(0, 255) shl 8) or
                    (b * 255f).roundToInt().coerceIn(0, 255)
                idx++
            }
        }

        // 2. Spatial Effects (Clarity, Texture, Sharpness, Softness, Blur, Bloom, Halation)
        val detailAmt = config.clarity * 0.55f + config.texture * 0.35f + config.sharpness * 0.7f
        val hasSpatial = abs(detailAmt) > 0.02f || config.softness > 0.02f ||
            config.blur > 0.02f || config.bloom > 0.02f || config.halation > 0.02f
        if (hasSpatial) {
            applySpatialEffects(pixels, w, h, config, detailAmt, isPreview)
        }

        // 3. Selective Masking Pass
        if (config.mask.enabled && basePixelsForMask != null) {
            applySelectiveMask(pixels, w, h, config.mask)
        }

        working.setPixels(pixels, 0, w, 0, 0, w, h)

        // 4. Gallery / Print Frame Border (optional, baked into preview & export)
        return if (config.frameStyle != "NONE") {
            applyPrintFrame(working, config.frameStyle)
        } else {
            working
        }
    }

    /**
     * Real histogram-based Auto Tone analyzer. Computes luminance percentiles (p2, p50, p98)
     * from the image pixels and produces balanced exposure, contrast, highlights, shadows,
     * whites, blacks, and subtle vibrance adjustments.
     */
    fun computeAutoTone(source: Bitmap, current: EditConfig): EditConfig {
        val bins = IntArray(256)
        val w = source.width
        val h = source.height
        val stepX = max(1, w / 96)
        val stepY = max(1, h / 96)
        var total = 0
        val row = IntArray(w)
        var sumR = 0.0
        var sumG = 0.0
        var sumB = 0.0

        for (y in 0 until h step stepY) {
            source.getPixels(row, 0, w, 0, y, w, 1)
            for (x in 0 until w step stepX) {
                val p = row[x]
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                val l = (0.299f * r + 0.587f * g + 0.114f * b).roundToInt().coerceIn(0, 255)
                bins[l]++
                sumR += r; sumG += g; sumB += b
                total++
            }
        }
        if (total == 0) return current

        fun percentile(p: Float): Float {
            val target = (total * p).toInt()
            var acc = 0
            for (i in 0..255) {
                acc += bins[i]
                if (acc >= target) return i / 255f
            }
            return 1f
        }

        val p2 = percentile(0.02f)
        val p50 = percentile(0.50f)
        val p98 = percentile(0.98f)
        val spread = (p98 - p2).coerceAtLeast(0.15f)

        val expEv = ((0.48f - p50) * 1.35f).coerceIn(-0.85f, 0.95f)
        val contrastAdj = ((0.86f - spread) * 0.45f).coerceIn(-0.15f, 0.34f)
        val blacksAdj = (-p2 * 0.45f).coerceIn(-0.28f, 0.10f)
        val whitesAdj = ((1f - p98) * 0.42f).coerceIn(-0.12f, 0.28f)
        val shadowsAdj = if (p50 < 0.42f) 0.22f else 0.10f
        val highlightsAdj = if (p98 > 0.90f) -0.22f else -0.08f

        // Gentle gray-world white balance correction
        val avgR = sumR / total
        val avgG = sumG / total
        val avgB = sumB / total
        val avgAll = (avgR + avgG + avgB) / 3.0
        val tempFix = (((avgB - avgR) / max(32.0, avgAll)) * 0.35).toFloat().coerceIn(-0.22f, 0.22f)

        return current.copy(
            exposure = expEv,
            contrast = contrastAdj,
            highlights = highlightsAdj,
            shadows = shadowsAdj,
            whites = whitesAdj,
            blacks = blacksAdj,
            temperature = tempFix,
            vibrance = 0.12f,
            clarity = 0.08f
        )
    }

    private fun applyPrintFrame(source: Bitmap, frameStyle: String): Bitmap {
        val w = source.width
        val h = source.height
        val basePad = (min(w, h) * when (frameStyle) {
            "THIN_WHITE" -> 0.03f
            "GALLERY_WHITE" -> 0.09f
            "DARKROOM_BLACK" -> 0.08f
            "POLAROID" -> 0.07f
            else -> 0f
        }).roundToInt().coerceAtLeast(6)

        val bottomExtra = if (frameStyle == "POLAROID") (basePad * 2.4f).roundToInt() else basePad
        val outW = w + basePad * 2
        val outH = h + basePad + bottomExtra
        val frameColor = when (frameStyle) {
            "DARKROOM_BLACK" -> Color.rgb(16, 16, 16)
            "POLAROID" -> Color.rgb(246, 244, 239)
            else -> Color.rgb(248, 247, 243)
        }
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(frameColor)
        canvas.drawBitmap(source, basePad.toFloat(), basePad.toFloat(), Paint(Paint.FILTER_BITMAP_FLAG))
        if (frameStyle == "DARKROOM_BLACK") {
            val hairline = Paint().apply {
                color = Color.argb(65, 214, 199, 174)
                style = Paint.Style.STROKE
                strokeWidth = max(1f, min(w, h) * 0.002f)
            }
            canvas.drawRect(
                basePad.toFloat(),
                basePad.toFloat(),
                (basePad + w).toFloat(),
                (basePad + h).toFloat(),
                hairline
            )
        }
        return out
    }

    fun buildHistogram(bitmap: Bitmap, fastSample: Boolean = false): HistogramData {
        val bins = 64
        val lumRaw = FloatArray(bins)
        val rRaw = FloatArray(bins)
        val gRaw = FloatArray(bins)
        val bRaw = FloatArray(bins)
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return HistogramData()

        val targetSamples = if (fastSample) 52 else 96
        val stepX = max(1, w / targetSamples)
        val stepY = max(1, h / targetSamples)
        val pixels = IntArray(w)

        var totalSamples = 0
        var shadowClipCount = 0
        var highlightClipCount = 0
        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
        var sumL = 0L

        for (y in 0 until h step stepY) {
            bitmap.getPixels(pixels, 0, w, 0, y, w, 1)
            for (x in 0 until w step stepX) {
                val p = pixels[x]
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                val l = (0.299f * r + 0.587f * g + 0.114f * b).roundToInt().coerceIn(0, 255)
                rRaw[(r * bins) / 256]++
                gRaw[(g * bins) / 256]++
                bRaw[(b * bins) / 256]++
                lumRaw[(l * bins) / 256]++
                if (l <= 3) shadowClipCount++
                if (l >= 252) highlightClipCount++
                sumR += r
                sumG += g
                sumB += b
                sumL += l
                totalSamples++
            }
        }
        if (totalSamples == 0) return HistogramData()

        // Gentle 3-tap box smoothing for crisp, jitter-free scope curves
        fun smooth(src: FloatArray): FloatArray {
            val dst = FloatArray(bins)
            for (i in 0 until bins) {
                val prev = src[max(0, i - 1)]
                val curr = src[i]
                val next = src[min(bins - 1, i + 1)]
                dst[i] = prev * 0.22f + curr * 0.56f + next * 0.22f
            }
            return dst
        }

        val lum = smooth(lumRaw)
        val rH = smooth(rRaw)
        val gH = smooth(gRaw)
        val bH = smooth(bRaw)

        // Normalize against combined peak (excluding extreme bin 0/63 spikes if interior has detail)
        var maxVal = 1f
        for (i in 1 until bins - 1) {
            maxVal = max(maxVal, max(lum[i], max(rH[i], max(gH[i], bH[i]))))
        }
        if (maxVal <= 1f) {
            maxVal = max(1f, max(lum.maxOrNull() ?: 1f, max(rH.maxOrNull() ?: 1f, max(gH.maxOrNull() ?: 1f, bH.maxOrNull() ?: 1f))))
        }

        for (i in 0 until bins) {
            lum[i] = (lum[i] / maxVal).coerceIn(0f, 1f)
            rH[i] = (rH[i] / maxVal).coerceIn(0f, 1f)
            gH[i] = (gH[i] / maxVal).coerceIn(0f, 1f)
            bH[i] = (bH[i] / maxVal).coerceIn(0f, 1f)
        }

        val invCount = 1f / (totalSamples * 255f)
        return HistogramData(
            luminance = lum,
            red = rH,
            green = gH,
            blue = bH,
            clippedShadows = (shadowClipCount.toFloat() / totalSamples).coerceIn(0f, 1f),
            clippedHighlights = (highlightClipCount.toFloat() / totalSamples).coerceIn(0f, 1f),
            meanR = (sumR * invCount).coerceIn(0f, 1f),
            meanG = (sumG * invCount).coerceIn(0f, 1f),
            meanB = (sumB * invCount).coerceIn(0f, 1f),
            meanLum = (sumL * invCount).coerceIn(0f, 1f)
        )
    }

    private fun buildMasterToneLut(config: EditConfig): IntArray {
        val exposureMult = 2f.pow(config.exposure)
        val contrastSlope = (1f + config.contrast * 0.85f).coerceIn(0.25f, 2.2f)
        val brightShift = config.brightness * 0.25f
        val whitesShift = config.whites * 0.22f
        val blacksShift = config.blacks * 0.22f
        val dehaze = config.dehaze
        val fadeFloor = config.fade * 0.22f
        val curveLut = buildCurveLut(config.rgbCurve)

        return IntArray(256) { i ->
            var v = i / 255f
            // Exposure
            v *= exposureMult
            // Dehaze (mild mid-low pull + contrast)
            if (dehaze != 0f) {
                v = ((v - 0.12f * dehaze) * (1f + dehaze * 0.25f)).coerceIn(0f, 1f)
            }
            // Brightness
            v += brightShift
            // Whites / Blacks endpoint tuning
            val wMask = (v * v).coerceIn(0f, 1f)
            val bMask = ((1f - v) * (1f - v)).coerceIn(0f, 1f)
            v += whitesShift * wMask + blacksShift * bMask
            // Contrast around middle gray
            v = ((v - 0.5f) * contrastSlope + 0.5f).coerceIn(0f, 1f)
            // Fade lifts matte floor gently
            if (fadeFloor > 0f) {
                v = fadeFloor + v * (1f - fadeFloor * 0.6f)
            }
            val idx = (v * 255f).roundToInt().coerceIn(0, 255)
            curveLut[idx]
        }
    }

    fun buildCurveLut(points: List<CurvePoint>): IntArray {
        if (points.size < 2 || EditConfig.isDefaultCurve(points)) {
            return IntArray(256) { it }
        }
        val sorted = points.sortedBy { it.x }
        val xs = FloatArray(sorted.size) { sorted[it].x }
        val ys = FloatArray(sorted.size) { sorted[it].y }
        val n = sorted.size

        // Monotone cubic Hermite interpolation (Fritsch-Carlson) for smooth, overshoot-free film curves
        val d = FloatArray(n - 1)
        val m = FloatArray(n)
        for (i in 0 until n - 1) {
            val dx = max(0.0001f, xs[i + 1] - xs[i])
            d[i] = (ys[i + 1] - ys[i]) / dx
        }
        m[0] = d[0]
        m[n - 1] = d[n - 2]
        for (i in 1 until n - 1) {
            m[i] = if (d[i - 1] * d[i] <= 0f) 0f else (d[i - 1] + d[i]) * 0.5f
        }
        for (i in 0 until n - 1) {
            if (abs(d[i]) < 1e-5f) {
                m[i] = 0f
                m[i + 1] = 0f
            } else {
                val a = m[i] / d[i]
                val b = m[i + 1] / d[i]
                val s = a * a + b * b
                if (s > 9f) {
                    val t = 3f / sqrt(s)
                    m[i] = t * a * d[i]
                    m[i + 1] = t * b * d[i]
                }
            }
        }

        return IntArray(256) { i ->
            val x = i / 255f
            val y = when {
                x <= xs[0] -> ys[0]
                x >= xs[n - 1] -> ys[n - 1]
                else -> {
                    var seg = 0
                    for (j in 0 until n - 1) {
                        if (x >= xs[j] && x <= xs[j + 1]) {
                            seg = j
                            break
                        }
                    }
                    val dx = max(0.0001f, xs[seg + 1] - xs[seg])
                    val t = (x - xs[seg]) / dx
                    val t2 = t * t
                    val t3 = t2 * t
                    val h00 = 2 * t3 - 3 * t2 + 1
                    val h10 = t3 - 2 * t2 + t
                    val h01 = -2 * t3 + 3 * t2
                    val h11 = t3 - t2
                    h00 * ys[seg] + h10 * dx * m[seg] + h01 * ys[seg + 1] + h11 * dx * m[seg + 1]
                }
            }
            (y * 255f).roundToInt().coerceIn(0, 255)
        }
    }

    private fun wheelToRgbOffset(w: ColorWheelValue): FloatArray {
        val strength = w.saturation * 0.24f
        val rad = w.hue * (PI / 180.0)
        // Map hue angle to RGB tint direction
        val hsv = floatArrayOf(w.hue, 1f, 1f)
        val c = Color.HSVToColor(hsv)
        val r = (((c shr 16) and 0xFF) / 255f - 0.5f) * strength + w.luminance * 0.16f
        val g = (((c shr 8) and 0xFF) / 255f - 0.5f) * strength + w.luminance * 0.16f
        val b = ((c and 0xFF) / 255f - 0.5f) * strength + w.luminance * 0.16f
        // Silence unused warning subtly if optimized
        val _angle = cos(rad) + sin(rad)
        return floatArrayOf(r, g, b)
    }

    private fun hslBlend(hue: Float, config: EditConfig): FloatArray? {
        val centers = floatArrayOf(0f, 30f, 60f, 120f, 220f, 285f)
        val bands = arrayOf(
            config.hslRed, config.hslOrange, config.hslYellow,
            config.hslGreen, config.hslBlue, config.hslPurple
        )
        var hD = 0f
        var sD = 0f
        var lD = 0f
        var hit = false
        for (i in centers.indices) {
            val ch = bands[i]
            if (ch.hue == 0f && ch.saturation == 0f && ch.luminance == 0f) continue
            var dist = abs(hue - centers[i])
            if (dist > 180f) dist = 360f - dist
            val width = if (i == 1) 28f else 42f
            if (dist < width) {
                val w = 1f - dist / width
                hD += ch.hue * w
                sD += ch.saturation * w
                lD += ch.luminance * w
                hit = true
            }
        }
        return if (hit) floatArrayOf(hD, sD, lD) else null
    }

    private fun applySpatialEffects(
        pixels: IntArray,
        w: Int,
        h: Int,
        config: EditConfig,
        detailAmt: Float,
        isPreview: Boolean
    ) {
        val radius = when {
            config.blur > 0.05f -> ((config.blur * (if (isPreview) 6 else 12)).roundToInt()).coerceAtLeast(2)
            config.bloom > 0.05f || config.halation > 0.05f -> if (isPreview) 5 else 8
            config.softness > 0.05f -> if (isPreview) 4 else 6
            else -> if (isPreview) 2 else 3
        }

        val blurred = fastBoxBlur(pixels, w, h, radius)
        val bloomAmt = config.bloom
        val halationAmt = config.halation
        val softnessAmt = config.softness * 0.65f
        val blurAmt = config.blur * 0.92f

        for (i in pixels.indices) {
            val p = pixels[i]
            val bp = blurred[i]
            val a = p and 0xFF000000.toInt()
            var r = (p shr 16) and 0xFF
            var g = (p shr 8) and 0xFF
            var b = p and 0xFF
            val br = (bp shr 16) and 0xFF
            val bg = (bp shr 8) and 0xFF
            val bb = bp and 0xFF

            // Clarity / Texture / Sharpness (unsharp mask)
            if (abs(detailAmt) > 0.02f) {
                r = (r + ((r - br) * detailAmt).roundToInt()).coerceIn(0, 255)
                g = (g + ((g - bg) * detailAmt).roundToInt()).coerceIn(0, 255)
                b = (b + ((b - bb) * detailAmt).roundToInt()).coerceIn(0, 255)
            }

            // Softness / Blur blend
            val mixBlur = max(softnessAmt, blurAmt)
            if (mixBlur > 0.01f) {
                r = (r + ((br - r) * mixBlur).roundToInt()).coerceIn(0, 255)
                g = (g + ((bg - g) * mixBlur).roundToInt()).coerceIn(0, 255)
                b = (b + ((bb - b) * mixBlur).roundToInt()).coerceIn(0, 255)
            }

            // Bloom (luminous highlight glow) & Halation (warm film edge bleed)
            if (bloomAmt > 0.02f || halationAmt > 0.02f) {
                val blum = (0.299f * br + 0.587f * bg + 0.114f * bb) / 255f
                val hiMask = ((blum - 0.58f) * 2.4f).coerceIn(0f, 1f)
                if (hiMask > 0f) {
                    val bAdd = bloomAmt * hiMask * 0.65f
                    r = (r + br * bAdd + halationAmt * hiMask * 68f).roundToInt().coerceIn(0, 255)
                    g = (g + bg * bAdd + halationAmt * hiMask * 22f).roundToInt().coerceIn(0, 255)
                    b = (b + bb * bAdd).roundToInt().coerceIn(0, 255)
                }
            }

            pixels[i] = a or (r shl 16) or (g shl 8) or b
        }
    }

    private fun fastBoxBlur(src: IntArray, w: Int, h: Int, radius: Int): IntArray {
        val temp = IntArray(src.size)
        val out = IntArray(src.size)
        val div = radius * 2 + 1
        // Horizontal pass
        for (y in 0 until h) {
            val row = y * w
            var rSum = 0
            var gSum = 0
            var bSum = 0
            for (k in -radius..radius) {
                val px = src[row + k.coerceIn(0, w - 1)]
                rSum += (px shr 16) and 0xFF
                gSum += (px shr 8) and 0xFF
                bSum += px and 0xFF
            }
            for (x in 0 until w) {
                temp[row + x] = (rSum / div shl 16) or (gSum / div shl 8) or (bSum / div)
                val rem = src[row + (x - radius).coerceIn(0, w - 1)]
                val add = src[row + (x + radius + 1).coerceIn(0, w - 1)]
                rSum += ((add shr 16) and 0xFF) - ((rem shr 16) and 0xFF)
                gSum += ((add shr 8) and 0xFF) - ((rem shr 8) and 0xFF)
                bSum += (add and 0xFF) - (rem and 0xFF)
            }
        }
        // Vertical pass
        for (x in 0 until w) {
            var rSum = 0
            var gSum = 0
            var bSum = 0
            for (k in -radius..radius) {
                val px = temp[k.coerceIn(0, h - 1) * w + x]
                rSum += (px shr 16) and 0xFF
                gSum += (px shr 8) and 0xFF
                bSum += px and 0xFF
            }
            for (y in 0 until h) {
                out[y * w + x] = (rSum / div shl 16) or (gSum / div shl 8) or (bSum / div)
                val rem = temp[(y - radius).coerceIn(0, h - 1) * w + x]
                val add = temp[(y + radius + 1).coerceIn(0, h - 1) * w + x]
                rSum += ((add shr 16) and 0xFF) - ((rem shr 16) and 0xFF)
                gSum += ((add shr 8) and 0xFF) - ((rem shr 8) and 0xFF)
                bSum += (add and 0xFF) - (rem and 0xFF)
            }
        }
        return out
    }

    private fun applySelectiveMask(pixels: IntArray, w: Int, h: Int, mask: MaskConfig) {
        val target = runCatching { MaskTarget.valueOf(mask.target) }.getOrDefault(MaskTarget.BRUSH)
        val maskAlpha = FloatArray(w * h)

        when (target) {
            MaskTarget.SUBJECT_CENTER -> {
                for (y in 0 until h) {
                    val ny = (y.toFloat() / max(1, h - 1) - 0.48f) * 2f
                    for (x in 0 until w) {
                        val nx = (x.toFloat() / max(1, w - 1) - 0.5f) * 2f
                        val d = sqrt(nx * nx * 1.15f + ny * ny * 0.9f)
                        val soft = (0.3f + mask.feather * 0.7f)
                        maskAlpha[y * w + x] = (1f - ((d - 0.35f) / soft).coerceIn(0f, 1f))
                    }
                }
            }
            MaskTarget.SKY_GRADIENT -> {
                for (y in 0 until h) {
                    val ny = y.toFloat() / max(1, h - 1)
                    val end = 0.35f + mask.feather * 0.45f
                    val a = (1f - (ny / end).coerceIn(0f, 1f))
                    for (x in 0 until w) {
                        maskAlpha[y * w + x] = a
                    }
                }
            }
            MaskTarget.VIGNETTE_OUTER -> {
                for (y in 0 until h) {
                    val ny = (y.toFloat() / max(1, h - 1) - 0.5f) * 2f
                    for (x in 0 until w) {
                        val nx = (x.toFloat() / max(1, w - 1) - 0.5f) * 2f
                        val d = sqrt(nx * nx + ny * ny)
                        val start = 0.35f
                        val soft = 0.25f + mask.feather * 0.65f
                        maskAlpha[y * w + x] = ((d - start) / soft).coerceIn(0f, 1f)
                    }
                }
            }
            MaskTarget.BRUSH -> {
                if (mask.strokes.isNotEmpty()) {
                    val maskBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ALPHA_8)
                    val canvas = Canvas(maskBmp)
                    val minDim = min(w, h).toFloat()
                    for (stroke in mask.strokes) {
                        if (stroke.pointsX.isEmpty()) continue
                        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeCap = Paint.Cap.ROUND
                            strokeJoin = Paint.Join.ROUND
                            strokeWidth = max(4f, stroke.radius * minDim * 2f)
                            color = if (stroke.isEraser) Color.TRANSPARENT else Color.WHITE
                            xfermode = if (stroke.isEraser) {
                                android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)
                            } else null
                        }
                        if (stroke.pointsX.size == 1) {
                            canvas.drawPoint(stroke.pointsX[0] * w, stroke.pointsY[0] * h, paint)
                        } else {
                            val path = Path()
                            path.moveTo(stroke.pointsX[0] * w, stroke.pointsY[0] * h)
                            for (k in 1 until stroke.pointsX.size) {
                                path.lineTo(stroke.pointsX[k] * w, stroke.pointsY[k] * h)
                            }
                            canvas.drawPath(path, paint)
                        }
                    }
                    val alphaPixels = IntArray(w * h)
                    maskBmp.getPixels(alphaPixels, 0, w, 0, 0, w, h)
                    for (i in alphaPixels.indices) {
                        maskAlpha[i] = ((alphaPixels[i] ushr 24) and 0xFF) / 255f
                    }
                    maskBmp.recycle()
                }
            }
            MaskTarget.NONE -> return
        }

        val expMult = 2f.pow(mask.exposureDelta)
        val conSlope = (1f + mask.contrastDelta * 0.7f).coerceIn(0.3f, 2f)
        val satScale = (1f + mask.saturationDelta).coerceIn(0f, 2f)
        val warmR = 1f + mask.warmthDelta * 0.22f
        val warmB = 1f - mask.warmthDelta * 0.22f

        for (i in pixels.indices) {
            var m = maskAlpha[i]
            if (mask.inverted) m = 1f - m
            m = (m * mask.opacity).coerceIn(0f, 1f)
            if (m < 0.005f) continue

            val p = pixels[i]
            val a = p and 0xFF000000.toInt()
            val r0 = ((p shr 16) and 0xFF) / 255f
            val g0 = ((p shr 8) and 0xFF) / 255f
            val b0 = (p and 0xFF) / 255f

            var r = (r0 * expMult * warmR).coerceIn(0f, 1f)
            var g = (g0 * expMult).coerceIn(0f, 1f)
            var b = (b0 * expMult * warmB).coerceIn(0f, 1f)

            r = ((r - 0.5f) * conSlope + 0.5f).coerceIn(0f, 1f)
            g = ((g - 0.5f) * conSlope + 0.5f).coerceIn(0f, 1f)
            b = ((b - 0.5f) * conSlope + 0.5f).coerceIn(0f, 1f)

            val gray = 0.299f * r + 0.587f * g + 0.114f * b
            r = (gray + (r - gray) * satScale).coerceIn(0f, 1f)
            g = (gray + (g - gray) * satScale).coerceIn(0f, 1f)
            b = (gray + (b - gray) * satScale).coerceIn(0f, 1f)

            val fr = r0 + (r - r0) * m
            val fg = g0 + (g - g0) * m
            val fb = b0 + (b - b0) * m
            pixels[i] = a or
                ((fr * 255f).roundToInt().coerceIn(0, 255) shl 16) or
                ((fg * 255f).roundToInt().coerceIn(0, 255) shl 8) or
                (fb * 255f).roundToInt().coerceIn(0, 255)
        }
    }

    fun applyGeometry(source: Bitmap, crop: CropConfig): Bitmap {
        var result = source
        val rotSteps = ((crop.rotation90Steps % 4) + 4) % 4
        if (rotSteps != 0 || crop.flipHorizontal || crop.flipVertical || abs(crop.straightenDegrees) >= 0.05f) {
            val matrix = Matrix()
            val sx = if (crop.flipHorizontal) -1f else 1f
            val sy = if (crop.flipVertical) -1f else 1f
            matrix.postScale(sx, sy, result.width / 2f, result.height / 2f)
            if (rotSteps != 0) {
                matrix.postRotate(rotSteps * 90f)
            }
            val rotated = Bitmap.createBitmap(result, 0, 0, result.width, result.height, matrix, true)
            result = if (abs(crop.straightenDegrees) >= 0.05f) {
                val rad = Math.toRadians(abs(crop.straightenDegrees).toDouble())
                val cosA = abs(cos(rad)).toFloat()
                val sinA = abs(sin(rad)).toFloat()
                val w = rotated.width.toFloat()
                val h = rotated.height.toFloat()
                val zoomScale = max(
                    (w * cosA + h * sinA) / w,
                    (w * sinA + h * cosA) / h
                )
                val out = Bitmap.createBitmap(rotated.width, rotated.height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(out)
                val m = Matrix()
                m.postTranslate(-w / 2f, -h / 2f)
                m.postRotate(crop.straightenDegrees)
                m.postScale(zoomScale, zoomScale)
                m.postTranslate(w / 2f, h / 2f)
                canvas.drawBitmap(rotated, m, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
                out
            } else {
                rotated
            }
        }

        val left = (crop.left.coerceIn(0f, 0.95f) * result.width).roundToInt()
        val top = (crop.top.coerceIn(0f, 0.95f) * result.height).roundToInt()
        val right = (crop.right.coerceIn(crop.left + 0.05f, 1f) * result.width).roundToInt()
        val bottom = (crop.bottom.coerceIn(crop.top + 0.05f, 1f) * result.height).roundToInt()
        val cw = (right - left).coerceAtLeast(16).coerceAtMost(result.width - left)
        val ch = (bottom - top).coerceAtLeast(16).coerceAtMost(result.height - top)

        return if (cw < result.width || ch < result.height || left > 0 || top > 0) {
            Bitmap.createBitmap(result, left, top, cw, ch)
        } else {
            if (result.isMutable && result.config == Bitmap.Config.ARGB_8888) result
            else result.copy(Bitmap.Config.ARGB_8888, true)
        }
    }

    private fun pseudoNoise(x: Int, y: Int): Float {
        var n = x * 374761393 + y * 668265263
        n = (n xor (n shr 13)) * 1274126177
        n = n xor (n shr 16)
        return ((n and 0xFFFF) / 32767.5f) - 1f
    }
}
