package com.example.engine

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.RgbAdjustment
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult as Media3ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.example.data.model.EditConfig
import java.io.File
import kotlin.math.pow

object VideoExportEngine {

    /**
     * Builds a real Compose ColorFilter approximating exposure, contrast, saturation,
     * highlights/shadows, temperature, and tint for live 60fps video preview feedback.
     */
    fun buildPreviewColorMatrix(config: EditConfig): ColorFilter {
        val exposure = 2f.pow(config.exposure)
        val contrast = (1f + config.contrast * 0.7f).coerceIn(0.35f, 2f)
        val shift = (config.shadows - config.highlights) * 18f + (1f - contrast) * 127.5f
        val rMul = exposure * contrast * (1f + config.temperature * 0.2f + config.tint * 0.06f)
        val gMul = exposure * contrast * (1f - config.tint * 0.1f)
        val bMul = exposure * contrast * (1f - config.temperature * 0.2f + config.tint * 0.06f)

        val sat = (1f + config.saturation).coerceIn(0f, 2.2f)
        val lr = 0.299f * (1f - sat)
        val lg = 0.587f * (1f - sat)
        val lb = 0.114f * (1f - sat)

        val matrix = ColorMatrix(
            floatArrayOf(
                (lr + sat) * rMul, lg * rMul, lb * rMul, 0f, shift,
                lr * gMul, (lg + sat) * gMul, lb * gMul, 0f, shift,
                lr * bMul, lg * bMul, (lb + sat) * bMul, 0f, shift,
                0f, 0f, 0f, 1f, 0f
            )
        )
        return ColorFilter.colorMatrix(matrix)
    }

    @OptIn(UnstableApi::class)
    fun exportTrimmedAndGradedVideo(
        context: Context,
        inputFile: File,
        outputFile: File,
        config: EditConfig,
        durationMs: Long,
        onProgress: (Float) -> Unit,
        onSuccess: (File) -> Unit,
        onError: (String) -> Unit
    ): Transformer {
        val startMs = config.trimStartMs.coerceIn(0L, maxOf(0L, durationMs - 200L))
        val endMs = if (config.trimEndMs > startMs + 200L) config.trimEndMs.coerceAtMost(durationMs) else durationMs

        val clipping = MediaItem.ClippingConfiguration.Builder()
            .setStartPositionMs(startMs)
            .apply { if (endMs > startMs) setEndPositionMs(endMs) }
            .build()

        val mediaItem = MediaItem.Builder()
            .setUri(Uri.fromFile(inputFile))
            .setClippingConfiguration(clipping)
            .build()

        val videoEffects = mutableListOf<Effect>()
        val exp = 2f.pow(config.exposure)
        val rScale = (exp * (1f + config.temperature * 0.22f + config.tint * 0.06f)).coerceIn(0.2f, 3.0f)
        val gScale = (exp * (1f - config.tint * 0.1f)).coerceIn(0.2f, 3.0f)
        val bScale = (exp * (1f - config.temperature * 0.22f + config.tint * 0.06f)).coerceIn(0.2f, 3.0f)

        if (config.exposure != 0f || config.temperature != 0f || config.tint != 0f) {
            videoEffects += RgbAdjustment.Builder()
                .setRedScale(rScale)
                .setGreenScale(gScale)
                .setBlueScale(bScale)
                .build()
        }
        if (config.contrast != 0f) {
            videoEffects += Contrast(config.contrast.coerceIn(-0.9f, 0.9f))
        }
        if (config.saturation != 0f) {
            videoEffects += HslAdjustment.Builder()
                .adjustSaturation((config.saturation * 100f).coerceIn(-100f, 100f))
                .build()
        }

        val editedItem = EditedMediaItem.Builder(mediaItem)
            .setEffects(Effects(emptyList(), videoEffects))
            .build()

        val mainHandler = Handler(Looper.getMainLooper())
        val progressHolder = ProgressHolder()
        var finished = false

        val transformer = Transformer.Builder(context)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: Media3ExportResult) {
                    finished = true
                    onProgress(1f)
                    onSuccess(outputFile)
                }

                override fun onError(
                    composition: Composition,
                    exportResult: Media3ExportResult,
                    exportException: ExportException
                ) {
                    finished = true
                    onError(exportException.localizedMessage ?: "Video export failed.")
                }
            })
            .build()

        mainHandler.post {
            transformer.start(editedItem, outputFile.absolutePath)
            val poller = object : Runnable {
                override fun run() {
                    if (finished) return
                    val state = transformer.getProgress(progressHolder)
                    if (state != Transformer.PROGRESS_STATE_UNAVAILABLE) {
                        onProgress((progressHolder.progress / 100f).coerceIn(0f, 0.99f))
                    }
                    mainHandler.postDelayed(this, 180L)
                }
            }
            mainHandler.postDelayed(poller, 180L)
        }

        return transformer
    }
}
