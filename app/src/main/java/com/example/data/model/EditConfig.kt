package com.example.data.model

import com.squareup.moshi.JsonClass
import java.util.UUID

@JsonClass(generateAdapter = true)
data class CurvePoint(
    val x: Float, // 0f..1f
    val y: Float  // 0f..1f
)

@JsonClass(generateAdapter = true)
data class ColorWheelValue(
    val hue: Float = 0f,        // 0f..360f
    val saturation: Float = 0f, // 0f..1f
    val luminance: Float = 0f   // -1f..1f
)

@JsonClass(generateAdapter = true)
data class HslChannel(
    val hue: Float = 0f,        // -1f..1f
    val saturation: Float = 0f, // -1f..1f
    val luminance: Float = 0f   // -1f..1f
)

@JsonClass(generateAdapter = true)
data class MaskStroke(
    val pointsX: List<Float> = emptyList(), // normalized 0..1
    val pointsY: List<Float> = emptyList(), // normalized 0..1
    val radius: Float = 0.08f,              // normalized relative to min(w,h)
    val isEraser: Boolean = false
)

enum class MaskTarget {
    NONE, BRUSH, SUBJECT_CENTER, SKY_GRADIENT, VIGNETTE_OUTER
}

@JsonClass(generateAdapter = true)
data class MaskConfig(
    val enabled: Boolean = false,
    val inverted: Boolean = false,
    val feather: Float = 0.5f,       // 0f..1f
    val opacity: Float = 1.0f,       // 0f..1f
    val exposureDelta: Float = 0f,   // -2f..2f
    val contrastDelta: Float = 0f,   // -1f..1f
    val saturationDelta: Float = 0f, // -1f..1f
    val warmthDelta: Float = 0f,     // -1f..1f
    val target: String = MaskTarget.BRUSH.name,
    val strokes: List<MaskStroke> = emptyList()
)

enum class CropAspectRatio(val label: String, val ratio: Float?) {
    FREE("Free", null),
    ORIGINAL("Original", -1f),
    RATIO_1_1("1:1", 1f),
    RATIO_4_5("4:5", 4f / 5f),
    RATIO_3_4("3:4", 3f / 4f),
    RATIO_16_9("16:9", 16f / 9f),
    RATIO_9_16("9:16", 9f / 16f)
}

@JsonClass(generateAdapter = true)
data class CropConfig(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f,
    val aspectRatioKey: String = CropAspectRatio.FREE.name,
    val rotation90Steps: Int = 0, // 0, 1, 2, 3
    val straightenDegrees: Float = 0f, // -45..45
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false
) {
    val isDefault: Boolean
        get() = left <= 0.001f && top <= 0.001f && right >= 0.999f && bottom >= 0.999f &&
            rotation90Steps % 4 == 0 && kotlin.math.abs(straightenDegrees) < 0.05f &&
            !flipHorizontal && !flipVertical
}

@JsonClass(generateAdapter = true)
data class EditConfig(
    // Light / Basic
    val exposure: Float = 0f,        // -2f..2f EV
    val brightness: Float = 0f,      // -1f..1f
    val contrast: Float = 0f,        // -1f..1f
    val highlights: Float = 0f,      // -1f..1f
    val shadows: Float = 0f,         // -1f..1f
    val whites: Float = 0f,          // -1f..1f
    val blacks: Float = 0f,          // -1f..1f
    // Color
    val saturation: Float = 0f,      // -1f..1f
    val vibrance: Float = 0f,        // -1f..1f
    val temperature: Float = 0f,     // -1f..1f (- cool, + warm)
    val tint: Float = 0f,            // -1f..1f (- green, + magenta)
    // Detail
    val clarity: Float = 0f,         // -1f..1f
    val texture: Float = 0f,         // -1f..1f
    val sharpness: Float = 0f,       // 0f..1f
    val dehaze: Float = 0f,          // -1f..1f
    // Effects
    val grain: Float = 0f,           // 0f..1f
    val vignette: Float = 0f,        // -1f..1f (+ dark, - bright)
    val bloom: Float = 0f,           // 0f..1f
    val halation: Float = 0f,        // 0f..1f
    val fade: Float = 0f,            // 0f..1f
    val softness: Float = 0f,        // 0f..1f
    val chromaticAberration: Float = 0f, // 0f..1f
    val blur: Float = 0f,            // 0f..1f
    // Color Grading Wheels (Split Toning)
    val shadowsWheel: ColorWheelValue = ColorWheelValue(),
    val midtonesWheel: ColorWheelValue = ColorWheelValue(),
    val highlightsWheel: ColorWheelValue = ColorWheelValue(),
    val splitBalance: Float = 0f,    // -1f (shadows bias) .. +1f (highlights bias)
    // Monochrome Darkroom Color Filter ("NONE", "NEUTRAL", "RED", "ORANGE", "YELLOW", "GREEN", "BLUE")
    val bwFilter: String = "NONE",
    // Gallery / Print Frame ("NONE", "THIN_WHITE", "GALLERY_WHITE", "DARKROOM_BLACK", "POLAROID")
    val frameStyle: String = "NONE",
    // RGB Channel Gain
    val redGain: Float = 0f,         // -0.5f..0.5f
    val greenGain: Float = 0f,       // -0.5f..0.5f
    val blueGain: Float = 0f,        // -0.5f..0.5f
    // HSL Mixer (R, O, Y, G, C, B, P, M -> simplified 6 main color ranges)
    val hslRed: HslChannel = HslChannel(),
    val hslOrange: HslChannel = HslChannel(),
    val hslYellow: HslChannel = HslChannel(),
    val hslGreen: HslChannel = HslChannel(),
    val hslBlue: HslChannel = HslChannel(),
    val hslPurple: HslChannel = HslChannel(),
    // Curves
    val rgbCurve: List<CurvePoint> = defaultCurve(),
    val redCurve: List<CurvePoint> = defaultCurve(),
    val greenCurve: List<CurvePoint> = defaultCurve(),
    val blueCurve: List<CurvePoint> = defaultCurve(),
    // Crop & Geometry
    val crop: CropConfig = CropConfig(),
    // Selective Masking
    val mask: MaskConfig = MaskConfig(),
    // Preset reference
    val presetId: String? = null,
    val presetIntensity: Float = 1f,
    // Imported .cube 3D LUT reference
    val lutId: String? = null,
    val lutIntensity: Float = 1f,
    // Video trim range (ms)
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L
) {
    fun hasColorAdjustments(): Boolean {
        return exposure != 0f || brightness != 0f || contrast != 0f ||
            highlights != 0f || shadows != 0f || whites != 0f || blacks != 0f ||
            saturation != 0f || vibrance != 0f || temperature != 0f || tint != 0f ||
            clarity != 0f || texture != 0f || sharpness != 0f || dehaze != 0f ||
            grain != 0f || vignette != 0f || bloom != 0f || halation != 0f ||
            fade != 0f || softness != 0f || chromaticAberration != 0f || blur != 0f ||
            shadowsWheel.saturation > 0.01f || shadowsWheel.luminance != 0f ||
            midtonesWheel.saturation > 0.01f || midtonesWheel.luminance != 0f ||
            highlightsWheel.saturation > 0.01f || highlightsWheel.luminance != 0f ||
            splitBalance != 0f || bwFilter != "NONE" || frameStyle != "NONE" ||
            redGain != 0f || greenGain != 0f || blueGain != 0f ||
            hslRed != HslChannel() || hslOrange != HslChannel() || hslYellow != HslChannel() ||
            hslGreen != HslChannel() || hslBlue != HslChannel() || hslPurple != HslChannel() ||
            !isDefaultCurve(rgbCurve) || !isDefaultCurve(redCurve) ||
            !isDefaultCurve(greenCurve) || !isDefaultCurve(blueCurve) ||
            (lutId != null && lutIntensity > 0.005f) ||
            mask.enabled
    }

    fun blendedWithPreset(presetConfig: EditConfig, intensity: Float, id: String): EditConfig {
        val t = intensity.coerceIn(0f, 1.5f)
        fun lerp(b: Float, p: Float) = b + (p - b) * t
        return copy(
            exposure = lerp(0f, presetConfig.exposure),
            brightness = lerp(0f, presetConfig.brightness),
            contrast = lerp(0f, presetConfig.contrast),
            highlights = lerp(0f, presetConfig.highlights),
            shadows = lerp(0f, presetConfig.shadows),
            whites = lerp(0f, presetConfig.whites),
            blacks = lerp(0f, presetConfig.blacks),
            saturation = lerp(0f, presetConfig.saturation),
            vibrance = lerp(0f, presetConfig.vibrance),
            temperature = lerp(0f, presetConfig.temperature),
            tint = lerp(0f, presetConfig.tint),
            clarity = lerp(0f, presetConfig.clarity),
            texture = lerp(0f, presetConfig.texture),
            sharpness = lerp(0f, presetConfig.sharpness),
            dehaze = lerp(0f, presetConfig.dehaze),
            grain = lerp(0f, presetConfig.grain).coerceIn(0f, 1f),
            vignette = lerp(0f, presetConfig.vignette).coerceIn(-1f, 1f),
            bloom = lerp(0f, presetConfig.bloom).coerceIn(0f, 1f),
            halation = lerp(0f, presetConfig.halation).coerceIn(0f, 1f),
            fade = lerp(0f, presetConfig.fade).coerceIn(0f, 1f),
            softness = lerp(0f, presetConfig.softness).coerceIn(0f, 1f),
            chromaticAberration = lerp(0f, presetConfig.chromaticAberration).coerceIn(0f, 1f),
            blur = lerp(0f, presetConfig.blur).coerceIn(0f, 1f),
            shadowsWheel = ColorWheelValue(
                hue = presetConfig.shadowsWheel.hue,
                saturation = (presetConfig.shadowsWheel.saturation * t).coerceIn(0f, 1f),
                luminance = (presetConfig.shadowsWheel.luminance * t).coerceIn(-1f, 1f)
            ),
            midtonesWheel = ColorWheelValue(
                hue = presetConfig.midtonesWheel.hue,
                saturation = (presetConfig.midtonesWheel.saturation * t).coerceIn(0f, 1f),
                luminance = (presetConfig.midtonesWheel.luminance * t).coerceIn(-1f, 1f)
            ),
            highlightsWheel = ColorWheelValue(
                hue = presetConfig.highlightsWheel.hue,
                saturation = (presetConfig.highlightsWheel.saturation * t).coerceIn(0f, 1f),
                luminance = (presetConfig.highlightsWheel.luminance * t).coerceIn(-1f, 1f)
            ),
            splitBalance = lerp(0f, presetConfig.splitBalance).coerceIn(-1f, 1f),
            bwFilter = if (t > 0.25f) presetConfig.bwFilter else "NONE",
            redGain = lerp(0f, presetConfig.redGain),
            greenGain = lerp(0f, presetConfig.greenGain),
            blueGain = lerp(0f, presetConfig.blueGain),
            rgbCurve = blendCurve(presetConfig.rgbCurve, t),
            redCurve = blendCurve(presetConfig.redCurve, t),
            greenCurve = blendCurve(presetConfig.greenCurve, t),
            blueCurve = blendCurve(presetConfig.blueCurve, t),
            presetId = id,
            presetIntensity = intensity
        )
    }

    companion object {
        fun defaultCurve(): List<CurvePoint> = listOf(
            CurvePoint(0f, 0f),
            CurvePoint(0.25f, 0.25f),
            CurvePoint(0.5f, 0.5f),
            CurvePoint(0.75f, 0.75f),
            CurvePoint(1f, 1f)
        )

        fun isDefaultCurve(points: List<CurvePoint>): Boolean {
            if (points.isEmpty()) return true
            return points.all { kotlin.math.abs(it.x - it.y) < 0.008f }
        }

        private fun blendCurve(target: List<CurvePoint>, intensity: Float): List<CurvePoint> {
            val t = intensity.coerceIn(0f, 1.5f)
            return target.map { pt ->
                CurvePoint(pt.x, (pt.x + (pt.y - pt.x) * t).coerceIn(0f, 1f))
            }
        }
    }
}

enum class PresetCategory(val label: String) {
    ALL("All"),
    FILM("Film"),
    CINEMATIC("Cinematic"),
    PORTRAIT("Portrait"),
    LANDSCAPE("Landscape"),
    STREET("Street"),
    VINTAGE("Vintage"),
    MONOCHROME("Monochrome"),
    WARM("Warm"),
    COOL("Cool"),
    MINIMAL("Minimal"),
    CUSTOM("Custom")
}

data class DuskPreset(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String,
    val category: PresetCategory,
    val config: EditConfig,
    val isPro: Boolean = false,
    val isCustom: Boolean = false,
    val isFavorite: Boolean = false,
    val sampleType: Int = 0 // 0=landscape, 1=portrait, 2=street
)

enum class ExportFormat(val label: String, val mimeType: String, val extension: String) {
    JPEG("JPEG", "image/jpeg", "jpg"),
    PNG("PNG", "image/png", "png"),
    WEBP("WebP", "image/webp", "webp")
}

enum class ExportResolution(val label: String, val maxDim: Int) {
    ORIGINAL("Original", Int.MAX_VALUE),
    RES_4K("4K (3840px)", 3840),
    RES_2K("2K (2048px)", 2048),
    RES_1080("Standard (1080px)", 1080)
}

enum class MediaSortOrder(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
    NAME("Name")
}

enum class LibraryFilter(val label: String) {
    ALL("All"),
    PHOTOS("Photos"),
    VIDEOS("Videos"),
    RAW("RAW"),
    FAVORITES("Favourites"),
    RECENT_EDITS("Edited")
}
