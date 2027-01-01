package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import com.example.data.db.LibraryItemEntity
import com.example.data.model.EditConfig
import com.example.data.model.ExportFormat
import com.example.data.model.ExportResolution
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max

data class ExportResult(
    val success: Boolean,
    val displayLocation: String,
    val uri: Uri? = null,
    val fileSizeBytes: Long = 0L,
    val errorMessage: String? = null
)

class MediaStorageManager(private val context: Context) {

    private val originalsDir: File = File(context.filesDir, "originals").apply { mkdirs() }
    private val thumbnailsDir: File = File(context.filesDir, "thumbnails").apply { mkdirs() }
    private val exportsDir: File = File(context.cacheDir, "exports").apply { mkdirs() }

    suspend fun importMedia(uri: Uri, forcedType: String? = null): Result<LibraryItemEntity> =
        withContext(Dispatchers.IO) {
            runCatching {
                val id = UUID.randomUUID().toString()
                val mimeType = context.contentResolver.getType(uri) ?: "image/jpeg"
                val displayName = queryDisplayName(uri) ?: "Duskroom_${System.currentTimeMillis()}"
                val lowerName = displayName.lowercase()
                val isRaw = forcedType == "RAW" ||
                    mimeType.contains("dng", ignoreCase = true) ||
                    mimeType.contains("raw", ignoreCase = true) ||
                    lowerName.endsWith(".dng") ||
                    lowerName.endsWith(".raw") ||
                    lowerName.endsWith(".cr2") ||
                    lowerName.endsWith(".nef") ||
                    lowerName.endsWith(".arw")
                val isVideo = forcedType == "VIDEO" || mimeType.startsWith("video/")

                val ext = when {
                    isRaw -> lowerName.substringAfterLast('.', "dng")
                    isVideo -> lowerName.substringAfterLast('.', "mp4")
                    mimeType.contains("png") -> "png"
                    mimeType.contains("webp") -> "webp"
                    else -> "jpg"
                }

                val destFile = File(originalsDir, "$id.$ext")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: throw IllegalStateException("Could not read selected file.")

                val mediaType = when {
                    isRaw -> "RAW"
                    isVideo -> "VIDEO"
                    else -> "PHOTO"
                }

                var width = 0
                var height = 0
                var durationMs = 0L
                val thumbFile = File(thumbnailsDir, "${id}_thumb.jpg")

                if (isVideo) {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(destFile.absolutePath)
                        durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                        width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                        height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                        val frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        if (frame != null) {
                            saveBitmapJpeg(scaleDown(frame, 640), thumbFile, 84)
                            frame.recycle()
                        }
                    } finally {
                        runCatching { retriever.release() }
                    }
                } else {
                    val decoded = decodeSampledBitmap(destFile, 640)
                        ?: throw IllegalStateException(
                            if (isRaw) "This RAW format ($ext) is not natively supported on this device. DNG is recommended."
                            else "Unsupported or corrupted image file."
                        )
                    val fullBounds = readImageBounds(destFile)
                    width = fullBounds.first
                    height = fullBounds.second
                    saveBitmapJpeg(decoded, thumbFile, 86)
                    decoded.recycle()
                }

                val cleanTitle = displayName.substringBeforeLast('.').ifBlank { "Untitled" }
                LibraryItemEntity(
                    id = id,
                    title = cleanTitle,
                    localPath = destFile.absolutePath,
                    originalUri = uri.toString(),
                    thumbnailPath = thumbFile.absolutePath,
                    mediaType = mediaType,
                    mimeType = mimeType,
                    width = width,
                    height = height,
                    durationMs = durationMs,
                    fileSizeBytes = destFile.length(),
                    albumName = when (mediaType) {
                        "VIDEO" -> "Videos"
                        "RAW" -> "RAW Negatives"
                        else -> "Imports"
                    }
                )
            }
        }

    suspend fun importCapturedFile(file: File, isRaw: Boolean): Result<LibraryItemEntity> =
        withContext(Dispatchers.IO) {
            runCatching {
                val id = UUID.randomUUID().toString()
                val ext = if (isRaw) "dng" else "jpg"
                val destFile = File(originalsDir, "$id.$ext")
                file.copyTo(destFile, overwrite = true)
                val thumbFile = File(thumbnailsDir, "${id}_thumb.jpg")
                val decoded = decodeSampledBitmap(destFile, 640)
                val bounds = readImageBounds(destFile)
                if (decoded != null) {
                    saveBitmapJpeg(decoded, thumbFile, 86)
                    decoded.recycle()
                }
                LibraryItemEntity(
                    id = id,
                    title = if (isRaw) "DUSK_RAW_${id.take(5).uppercase()}" else "DUSK_${id.take(5).uppercase()}",
                    localPath = destFile.absolutePath,
                    originalUri = Uri.fromFile(destFile).toString(),
                    thumbnailPath = thumbFile.absolutePath,
                    mediaType = if (isRaw) "RAW" else "PHOTO",
                    mimeType = if (isRaw) "image/x-adobe-dng" else "image/jpeg",
                    width = bounds.first,
                    height = bounds.second,
                    fileSizeBytes = destFile.length(),
                    albumName = "Camera"
                )
            }
        }

    fun decodeSampledBitmap(file: File, maxDimension: Int): Bitmap? {
        if (!file.exists()) return null
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        if (opts.outWidth <= 0 || opts.outHeight <= 0) return null

        var sampleSize = 1
        while (max(opts.outWidth / sampleSize, opts.outHeight / sampleSize) > maxDimension * 1.4f) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = BitmapFactory.decodeFile(file.absolutePath, decodeOpts) ?: return null
        val oriented = applyExifOrientation(file, raw)
        return scaleDown(oriented, maxDimension)
    }

    fun saveEditedThumbnail(mediaId: String, processedPreview: Bitmap): String {
        val thumbFile = File(thumbnailsDir, "${mediaId}_edited_${System.currentTimeMillis()}.jpg")
        val scaled = scaleDown(processedPreview, 480)
        saveBitmapJpeg(scaled, thumbFile, 82)
        return thumbFile.absolutePath
    }

    suspend fun exportImage(
        sourceFile: File,
        projectName: String,
        config: EditConfig,
        format: ExportFormat,
        quality: Int,
        resolution: ExportResolution,
        lut3d: CubeLut3D? = null
    ): ExportResult = withContext(Dispatchers.IO) {
        try {
            val targetMax = if (resolution == ExportResolution.ORIGINAL) 4096 else resolution.maxDim
            val sourceBitmap = decodeSampledBitmap(sourceFile, targetMax)
                ?: return@withContext ExportResult(
                    success = false,
                    displayLocation = "",
                    errorMessage = "Could not decode original image for export."
                )

            val processed = ImageProcessor.process(
                source = sourceBitmap,
                config = config,
                applyCrop = true,
                isPreview = false,
                lut3d = lut3d
            )
            sourceBitmap.recycle()

            val safeName = projectName.replace(Regex("[^A-Za-z0-9_\\-]"), "_").ifBlank { "duskroom_edit" }
            val fileName = "${safeName}_${System.currentTimeMillis()}.${format.extension}"

            val compressFormat = when (format) {
                ExportFormat.JPEG -> Bitmap.CompressFormat.JPEG
                ExportFormat.PNG -> Bitmap.CompressFormat.PNG
                ExportFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
            }

            // Always create a verified shareable cache copy first
            val shareFile = File(exportsDir, fileName)
            FileOutputStream(shareFile).use { out ->
                val ok = processed.compress(compressFormat, quality.coerceIn(50, 100), out)
                if (!ok) throw IllegalStateException("Compression failed.")
            }

            val bytesWritten = shareFile.length()
            if (!shareFile.exists() || bytesWritten <= 0L) {
                processed.recycle()
                return@withContext ExportResult(
                    success = false,
                    displayLocation = "",
                    errorMessage = "Export file could not be written."
                )
            }

            var savedUri: Uri? = null
            var displayLoc = "Internal Export Cache"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, format.mimeType)
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/DUSKROOM")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val inserted = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                if (inserted != null) {
                    resolver.openOutputStream(inserted)?.use { out ->
                        shareFile.inputStream().use { inp -> inp.copyTo(out) }
                    }
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(inserted, values, null, null)
                    savedUri = inserted
                    displayLoc = "Pictures/DUSKROOM/$fileName"
                }
            }

            if (savedUri == null) {
                savedUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    shareFile
                )
                displayLoc = "App Exports/$fileName"
            }

            processed.recycle()
            ExportResult(
                success = true,
                displayLocation = displayLoc,
                uri = savedUri,
                fileSizeBytes = bytesWritten
            )
        } catch (e: Exception) {
            ExportResult(
                success = false,
                displayLocation = "",
                errorMessage = e.localizedMessage ?: "Export failed."
            )
        }
    }

    fun saveVideoExportToGallery(sourceVideo: File, projectName: String): ExportResult {
        if (!sourceVideo.exists() || sourceVideo.length() <= 0L) {
            return ExportResult(false, "", errorMessage = "Exported video file is empty.")
        }
        val safeName = projectName.replace(Regex("[^A-Za-z0-9_\\-]"), "_").ifBlank { "duskroom_video" }
        val fileName = "${safeName}_${System.currentTimeMillis()}.mp4"
        return try {
            var uri: Uri? = null
            var loc = "App Exports/$fileName"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/DUSKROOM")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val inserted = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                if (inserted != null) {
                    resolver.openOutputStream(inserted)?.use { out ->
                        sourceVideo.inputStream().use { inp -> inp.copyTo(out) }
                    }
                    values.clear()
                    values.put(MediaStore.Video.Media.IS_PENDING, 0)
                    resolver.update(inserted, values, null, null)
                    uri = inserted
                    loc = "Movies/DUSKROOM/$fileName"
                }
            }
            if (uri == null) {
                val shareCopy = File(exportsDir, fileName)
                sourceVideo.copyTo(shareCopy, overwrite = true)
                uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", shareCopy)
            }
            ExportResult(true, loc, uri, sourceVideo.length())
        } catch (e: Exception) {
            ExportResult(false, "", errorMessage = e.localizedMessage ?: "Failed to save video.")
        }
    }

    fun shareUri(uri: Uri, mimeType: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share via Duskroom")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    fun computeStorageUsageBytes(): Triple<Long, Long, Long> {
        val orig = dirSize(originalsDir)
        val thumbs = dirSize(thumbnailsDir)
        val cache = dirSize(exportsDir)
        return Triple(orig, thumbs, cache)
    }

    fun clearExportCache(): Long {
        val before = dirSize(exportsDir)
        exportsDir.listFiles()?.forEach { it.delete() }
        return before
    }

    fun deleteMediaFiles(item: LibraryItemEntity) {
        runCatching { File(item.localPath).delete() }
        runCatching { File(item.thumbnailPath).delete() }
    }

    fun createExportTempVideoFile(): File {
        return File(exportsDir, "duskroom_render_${System.currentTimeMillis()}.mp4")
    }

    private fun dirSize(dir: File): Long {
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()
    }

    private fun readImageBounds(file: File): Pair<Int, Int> {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        return opts.outWidth to opts.outHeight
    }

    private fun applyExifOrientation(file: File, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            else -> return bitmap
        }
        return runCatching {
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated !== bitmap) bitmap.recycle()
            rotated
        }.getOrDefault(bitmap)
    }

    private fun scaleDown(bitmap: Bitmap, maxDim: Int): Bitmap {
        val maxSide = max(bitmap.width, bitmap.height)
        if (maxSide <= maxDim || maxDim <= 0) return bitmap
        val ratio = maxDim.toFloat() / maxSide.toFloat()
        val w = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val h = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }

    private fun saveBitmapJpeg(bitmap: Bitmap, target: File, quality: Int) {
        FileOutputStream(target).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        }
    }
}
