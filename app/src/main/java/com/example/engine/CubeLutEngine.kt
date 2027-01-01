package com.example.engine

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.util.UUID
import kotlin.math.floor

@JsonClass(generateAdapter = true)
data class LutMetadata(
    val id: String,
    val name: String,
    val size: Int,
    val fileName: String,
    val importedAt: Long = System.currentTimeMillis()
)

/**
 * In-memory 3D Look-Up Table parsed from a standard Adobe / Iridas `.cube` file.
 * Triplet layout follows the `.cube` specification: Red varies fastest, then Green, then Blue.
 */
class CubeLut3D(
    val title: String,
    val size: Int,
    val data: FloatArray, // length == size * size * size * 3
    val domainMinR: Float = 0f,
    val domainMinG: Float = 0f,
    val domainMinB: Float = 0f,
    val domainMaxR: Float = 1f,
    val domainMaxG: Float = 1f,
    val domainMaxB: Float = 1f
) {
    private val invSpanR = 1f / (domainMaxR - domainMinR).coerceAtLeast(1e-5f)
    private val invSpanG = 1f / (domainMaxG - domainMinG).coerceAtLeast(1e-5f)
    private val invSpanB = 1f / (domainMaxB - domainMinB).coerceAtLeast(1e-5f)
    private val maxIdx = (size - 1).toFloat()
    private val strideG = size * 3
    private val strideB = size * size * 3

    /**
     * Evaluates the 3D LUT with trilinear interpolation.
     * Writes output RGB (0f..1f) into `out` (length >= 3) to avoid per-pixel allocations.
     */
    fun apply(r: Float, g: Float, b: Float, out: FloatArray) {
        val nr = ((r - domainMinR) * invSpanR).coerceIn(0f, 1f) * maxIdx
        val ng = ((g - domainMinG) * invSpanG).coerceIn(0f, 1f) * maxIdx
        val nb = ((b - domainMinB) * invSpanB).coerceIn(0f, 1f) * maxIdx

        val r0 = floor(nr).toInt().coerceIn(0, size - 1)
        val g0 = floor(ng).toInt().coerceIn(0, size - 1)
        val b0 = floor(nb).toInt().coerceIn(0, size - 1)

        val r1 = (r0 + 1).coerceAtMost(size - 1)
        val g1 = (g0 + 1).coerceAtMost(size - 1)
        val b1 = (b0 + 1).coerceAtMost(size - 1)

        val fr = nr - r0
        val fg = ng - g0
        val fb = nb - b0

        val b0Off = b0 * strideB
        val b1Off = b1 * strideB
        val g0Off = g0 * strideG
        val g1Off = g1 * strideG
        val r0Off = r0 * 3
        val r1Off = r1 * 3

        val i000 = b0Off + g0Off + r0Off
        val i100 = b0Off + g0Off + r1Off
        val i010 = b0Off + g1Off + r0Off
        val i110 = b0Off + g1Off + r1Off
        val i001 = b1Off + g0Off + r0Off
        val i101 = b1Off + g0Off + r1Off
        val i011 = b1Off + g1Off + r0Off
        val i111 = b1Off + g1Off + r1Off

        // Red channel trilinear interpolation
        val r00 = data[i000] + (data[i100] - data[i000]) * fr
        val r10 = data[i010] + (data[i110] - data[i010]) * fr
        val r01 = data[i001] + (data[i101] - data[i001]) * fr
        val r11 = data[i011] + (data[i111] - data[i011]) * fr
        val rr0 = r00 + (r10 - r00) * fg
        val rr1 = r01 + (r11 - r01) * fg
        out[0] = (rr0 + (rr1 - rr0) * fb).coerceIn(0f, 1f)

        // Green channel
        val g00 = data[i000 + 1] + (data[i100 + 1] - data[i000 + 1]) * fr
        val g10 = data[i010 + 1] + (data[i110 + 1] - data[i010 + 1]) * fr
        val g01 = data[i001 + 1] + (data[i101 + 1] - data[i001 + 1]) * fr
        val g11 = data[i011 + 1] + (data[i111 + 1] - data[i011 + 1]) * fr
        val gg0 = g00 + (g10 - g00) * fg
        val gg1 = g01 + (g11 - g01) * fg
        out[1] = (gg0 + (gg1 - gg0) * fb).coerceIn(0f, 1f)

        // Blue channel
        val b00 = data[i000 + 2] + (data[i100 + 2] - data[i000 + 2]) * fr
        val b10 = data[i010 + 2] + (data[i110 + 2] - data[i010 + 2]) * fr
        val b01 = data[i001 + 2] + (data[i101 + 2] - data[i001 + 2]) * fr
        val b11 = data[i011 + 2] + (data[i111 + 2] - data[i011 + 2]) * fr
        val bb0 = b00 + (b10 - b00) * fg
        val bb1 = b01 + (b11 - b01) * fg
        out[2] = (bb0 + (bb1 - bb0) * fb).coerceIn(0f, 1f)
    }
}

object CubeLutParser {
    private val whitespace = Regex("\\s+")
    private const val MIN_CUBE_SIZE = 2
    private const val MAX_CUBE_SIZE = 65

    fun parse(inputStream: InputStream, fallbackTitle: String): Result<CubeLut3D> = runCatching {
        var title = fallbackTitle.trim().ifBlank { "Imported LUT" }
        var size = -1
        var has1D = false
        var minR = 0f; var minG = 0f; var minB = 0f
        var maxR = 1f; var maxG = 1f; var maxB = 1f
        var table: FloatArray? = null
        var writeIdx = 0

        BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8), 32 * 1024).use { reader ->
            var lineNumber = 0
            while (true) {
                val raw = reader.readLine() ?: break
                lineNumber++
                val line = raw.substringBefore('#').trim()
                if (line.isEmpty()) continue

                val firstChar = line[0]
                if (firstChar.isLetter()) {
                    val tokens = line.split(whitespace)
                    val keyword = tokens[0].uppercase()
                    when (keyword) {
                        "TITLE" -> {
                            val extracted = line.substringAfter("TITLE", "").trim().trim('"').trim('\'')
                            if (extracted.isNotBlank()) title = extracted
                        }
                        "LUT_1D_SIZE" -> {
                            has1D = true
                        }
                        "LUT_3D_SIZE" -> {
                            val parsed = tokens.getOrNull(1)?.toIntOrNull()
                                ?: throw IllegalArgumentException("Invalid LUT_3D_SIZE on line $lineNumber.")
                            if (parsed < MIN_CUBE_SIZE || parsed > MAX_CUBE_SIZE) {
                                throw IllegalArgumentException("LUT_3D_SIZE $parsed is out of supported range ($MIN_CUBE_SIZE–$MAX_CUBE_SIZE).")
                            }
                            size = parsed
                            table = FloatArray(size * size * size * 3)
                        }
                        "DOMAIN_MIN" -> {
                            if (tokens.size >= 4) {
                                minR = tokens[1].toFloatOrNull() ?: 0f
                                minG = tokens[2].toFloatOrNull() ?: 0f
                                minB = tokens[3].toFloatOrNull() ?: 0f
                            }
                        }
                        "DOMAIN_MAX" -> {
                            if (tokens.size >= 4) {
                                maxR = tokens[1].toFloatOrNull() ?: 1f
                                maxG = tokens[2].toFloatOrNull() ?: 1f
                                maxB = tokens[3].toFloatOrNull() ?: 1f
                            }
                        }
                        "LUT_3D_INPUT_RANGE" -> {
                            if (tokens.size >= 3) {
                                val lo = tokens[1].toFloatOrNull() ?: 0f
                                val hi = tokens[2].toFloatOrNull() ?: 1f
                                minR = lo; minG = lo; minB = lo
                                maxR = hi; maxG = hi; maxB = hi
                            }
                        }
                        else -> {
                            // Ignore benign metadata headers like LUT_1D_INPUT_RANGE
                        }
                    }
                    continue
                }

                // Data triplet line: R G B
                val target = table ?: throw IllegalArgumentException(
                    if (has1D) "Only 3D .cube LUTs are supported (1D LUT detected)."
                    else "Missing LUT_3D_SIZE header before data."
                )
                val parts = line.split(whitespace)
                if (parts.size < 3) {
                    throw IllegalArgumentException("Malformed RGB triplet on line $lineNumber.")
                }
                if (writeIdx + 2 >= target.size) {
                    throw IllegalArgumentException("Too many RGB entries for ${size}³ LUT.")
                }
                val r = parts[0].toFloatOrNull() ?: throw IllegalArgumentException("Invalid number on line $lineNumber.")
                val g = parts[1].toFloatOrNull() ?: throw IllegalArgumentException("Invalid number on line $lineNumber.")
                val b = parts[2].toFloatOrNull() ?: throw IllegalArgumentException("Invalid number on line $lineNumber.")
                target[writeIdx++] = r
                target[writeIdx++] = g
                target[writeIdx++] = b
            }
        }

        if (size < MIN_CUBE_SIZE || table == null) {
            throw IllegalArgumentException(
                if (has1D) "Only 3D .cube LUTs are supported."
                else "Not a valid .cube 3D LUT file (missing LUT_3D_SIZE)."
            )
        }
        val expected = size * size * size * 3
        if (writeIdx != expected) {
            throw IllegalArgumentException("Incomplete .cube file: expected ${expected / 3} RGB entries, found ${writeIdx / 3}.")
        }

        CubeLut3D(
            title = title,
            size = size,
            data = table!!,
            domainMinR = minR,
            domainMinG = minG,
            domainMinB = minB,
            domainMaxR = maxR,
            domainMaxG = maxG,
            domainMaxB = maxB
        )
    }
}

class LutStorageManager(private val context: Context) {
    private val lutsDir = File(context.filesDir, "luts").apply { mkdirs() }
    private val indexFile = File(lutsDir, "luts_index.json")

    private val moshi = Moshi.Builder().build()
    private val listType = Types.newParameterizedType(List::class.java, LutMetadata::class.java)
    private val adapter = moshi.adapter<List<LutMetadata>>(listType)

    // Bounded LRU cache to keep memory usage reasonable even with large 65³ LUTs
    private val cacheLock = Any()
    private val lutCache = object : LinkedHashMap<String, CubeLut3D>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CubeLut3D>?): Boolean {
            return size > 6
        }
    }

    suspend fun listLuts(): List<LutMetadata> = withContext(Dispatchers.IO) {
        if (!indexFile.exists()) return@withContext emptyList()
        runCatching {
            val json = indexFile.readText(Charsets.UTF_8)
            adapter.fromJson(json).orEmpty()
                .filter { File(lutsDir, it.fileName).exists() }
                .sortedByDescending { it.importedAt }
        }.getOrDefault(emptyList())
    }

    suspend fun importLut(uri: Uri): Result<LutMetadata> = withContext(Dispatchers.IO) {
        runCatching {
            val displayName = queryDisplayName(uri) ?: "Cinema LUT.cube"
            val sizeBytes = queryFileSize(uri)
            if (sizeBytes > 24L * 1024L * 1024L) {
                throw IllegalArgumentException("LUT file exceeds the 24 MB safety limit.")
            }

            val id = UUID.randomUUID().toString()
            val fileName = "$id.cube"
            val destFile = File(lutsDir, fileName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: throw IllegalStateException("Could not read the selected .cube file.")

            val fallbackName = displayName.substringBeforeLast('.').replace('_', ' ').trim().ifBlank { "Cinema LUT" }
            val parsedResult = FileInputStream(destFile).use { CubeLutParser.parse(it, fallbackName) }
            if (parsedResult.isFailure) {
                destFile.delete()
                throw parsedResult.exceptionOrNull()!!
            }
            val parsed = parsedResult.getOrThrow()

            val meta = LutMetadata(
                id = id,
                name = parsed.title.take(40),
                size = parsed.size,
                fileName = fileName,
                importedAt = System.currentTimeMillis()
            )
            val updated = listLuts() + meta
            saveIndex(updated)
            synchronized(cacheLock) {
                lutCache[id] = parsed
            }
            meta
        }
    }

    suspend fun renameLut(id: String, newName: String): List<LutMetadata> = withContext(Dispatchers.IO) {
        val clean = newName.trim().take(40)
        if (clean.isEmpty()) return@withContext listLuts()
        val updated = listLuts().map { if (it.id == id) it.copy(name = clean) else it }
        saveIndex(updated)
        updated
    }

    suspend fun deleteLut(id: String): List<LutMetadata> = withContext(Dispatchers.IO) {
        val current = listLuts()
        val target = current.find { it.id == id }
        if (target != null) {
            runCatching { File(lutsDir, target.fileName).delete() }
        }
        synchronized(cacheLock) {
            lutCache.remove(id)
        }
        val remaining = current.filterNot { it.id == id }
        saveIndex(remaining)
        remaining
    }

    fun loadLutSync(id: String?): CubeLut3D? {
        if (id.isNullOrBlank()) return null
        synchronized(cacheLock) {
            lutCache[id]?.let { return it }
        }
        val file = File(lutsDir, "$id.cube")
        if (!file.exists()) return null
        val parsed = runCatching {
            FileInputStream(file).use { CubeLutParser.parse(it, id).getOrNull() }
        }.getOrNull() ?: return null
        synchronized(cacheLock) {
            lutCache[id] = parsed
        }
        return parsed
    }

    suspend fun loadLut(id: String?): CubeLut3D? = withContext(Dispatchers.Default) {
        loadLutSync(id)
    }

    private fun saveIndex(list: List<LutMetadata>) {
        val json = adapter.toJson(list)
        indexFile.writeText(json, Charsets.UTF_8)
    }

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
    }.getOrNull()

    private fun queryFileSize(uri: Uri): Long = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getLong(0) else -1L
            } ?: -1L
    }.getOrDefault(-1L)
}
