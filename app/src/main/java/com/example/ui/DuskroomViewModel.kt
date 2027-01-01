package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.DuskroomApp
import com.example.R
import com.example.data.db.LibraryItemEntity
import com.example.data.db.ProjectEntity
import com.example.data.model.DuskPreset
import com.example.data.model.EditConfig
import com.example.data.model.ExportFormat
import com.example.data.model.ExportResolution
import com.example.data.model.PresetCategory
import com.example.data.prefs.UserPrefs
import com.example.engine.ExportResult
import com.example.engine.HistogramData
import com.example.engine.ImageProcessor
import com.example.engine.LutMetadata
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class StorageStats(
    val originalsBytes: Long = 0L,
    val thumbnailsBytes: Long = 0L,
    val cacheBytes: Long = 0L
) {
    val totalBytes: Long get() = originalsBytes + thumbnailsBytes + cacheBytes
}

sealed interface EditorSessionState {
    data object Idle : EditorSessionState
    data object Loading : EditorSessionState
    data class Ready(
        val mediaItem: LibraryItemEntity,
        val projectId: String?,
        val projectName: String,
        val config: EditConfig,
        val baseConfig: EditConfig, // untouched before current preset tweak
        val canUndo: Boolean,
        val canRedo: Boolean,
        val isRendering: Boolean = false
    ) : EditorSessionState
    data class Error(val message: String) : EditorSessionState
}

class DuskroomViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as DuskroomApp
    val repository = app.repository
    val storageManager = app.storageManager
    val lutStorageManager = app.lutStorageManager
    val userPreferences = app.userPreferences

    val libraryItems: StateFlow<List<LibraryItemEntity>> = repository.libraryItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val projects: StateFlow<List<ProjectEntity>> = repository.projects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val presets: StateFlow<List<DuskPreset>> = repository.allPresets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val prefs: StateFlow<UserPrefs> = userPreferences.prefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPrefs())

    private val _editorState = MutableStateFlow<EditorSessionState>(EditorSessionState.Idle)
    val editorState: StateFlow<EditorSessionState> = _editorState.asStateFlow()

    private val _baseBitmap = MutableStateFlow<Bitmap?>(null)
    val baseBitmap: StateFlow<Bitmap?> = _baseBitmap.asStateFlow()

    private val _previewBitmap = MutableStateFlow<Bitmap?>(null)
    val previewBitmap: StateFlow<Bitmap?> = _previewBitmap.asStateFlow()

    private val _histogram = MutableStateFlow(HistogramData())
    val histogram: StateFlow<HistogramData> = _histogram.asStateFlow()

    private val _originalHistogram = MutableStateFlow(HistogramData())
    val originalHistogram: StateFlow<HistogramData> = _originalHistogram.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    private val _exportResult = MutableStateFlow<ExportResult?>(null)
    val exportResult: StateFlow<ExportResult?> = _exportResult.asStateFlow()

    private val _storageStats = MutableStateFlow(StorageStats())
    val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    // Cached real-rendered preset preview bitmaps keyed by preset ID
    private val _presetPreviews = MutableStateFlow<Map<String, Bitmap>>(emptyMap())
    val presetPreviews: StateFlow<Map<String, Bitmap>> = _presetPreviews.asStateFlow()

    // Cached raw sample bitmaps for editorial preset previews
    private var sampleBitmaps: Map<Int, Bitmap>? = null

    private val undoStack = ArrayDeque<EditConfig>()
    private val redoStack = ArrayDeque<EditConfig>()
    private var renderJob: Job? = null
    private var saveDebounceJob: Job? = null
    private var currentConfigSnapshotForUndo: EditConfig? = null

    private var copiedEditConfig: EditConfig? = null
    private val _hasCopiedEdits = MutableStateFlow(false)
    val hasCopiedEdits: StateFlow<Boolean> = _hasCopiedEdits.asStateFlow()

    private val _importedLuts = MutableStateFlow<List<LutMetadata>>(emptyList())
    val importedLuts: StateFlow<List<LutMetadata>> = _importedLuts.asStateFlow()

    private val _lutPreviews = MutableStateFlow<Map<String, Bitmap>>(emptyMap())
    val lutPreviews: StateFlow<Map<String, Bitmap>> = _lutPreviews.asStateFlow()

    init {
        refreshStorageStats()
        viewModelScope.launch {
            _importedLuts.value = lutStorageManager.listLuts()
        }
    }

    fun emitToast(message: String) {
        _toastMessage.tryEmit(message)
    }

    fun clearExportResult() {
        _exportResult.value = null
    }

    fun refreshStorageStats() {
        viewModelScope.launch(Dispatchers.IO) {
            val (orig, thumbs, cache) = storageManager.computeStorageUsageBytes()
            _storageStats.value = StorageStats(orig, thumbs, cache)
        }
    }

    fun clearCache() {
        viewModelScope.launch(Dispatchers.IO) {
            val freed = storageManager.clearExportCache()
            refreshStorageStats()
            emitToast("Cleared ${formatBytes(freed)} export cache.")
        }
    }

    fun importMediaUris(uris: List<Uri>, forcedType: String? = null, openFirst: Boolean = false, onOpenPhoto: (String) -> Unit = {}, onOpenVideo: (String) -> Unit = {}) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            var importedCount = 0
            var firstItem: LibraryItemEntity? = null
            var lastError: String? = null
            for (uri in uris) {
                storageManager.importMedia(uri, forcedType)
                    .onSuccess { item ->
                        repository.addLibraryItem(item)
                        if (firstItem == null) firstItem = item
                        importedCount++
                    }
                    .onFailure { err ->
                        lastError = err.localizedMessage ?: "Import failed"
                    }
            }
            refreshStorageStats()
            if (importedCount > 0) {
                emitToast(if (importedCount == 1) "Imported ${firstItem?.title}" else "Imported $importedCount items")
                if (openFirst && firstItem != null) {
                    val item = firstItem!!
                    if (item.mediaType == "VIDEO") onOpenVideo(item.id) else onOpenPhoto(item.id)
                }
            } else if (lastError != null) {
                emitToast(lastError!!)
            }
        }
    }

    fun importCapturedFile(file: File, isRaw: Boolean, onImported: (LibraryItemEntity) -> Unit) {
        viewModelScope.launch {
            storageManager.importCapturedFile(file, isRaw)
                .onSuccess { item ->
                    repository.addLibraryItem(item)
                    refreshStorageStats()
                    emitToast("Captured ${item.title}")
                    onImported(item)
                }
                .onFailure { err ->
                    emitToast(err.localizedMessage ?: "Capture save failed.")
                }
        }
    }

    fun toggleLibraryFavorite(item: LibraryItemEntity) {
        viewModelScope.launch {
            repository.toggleLibraryFavorite(item)
        }
    }

    fun deleteLibraryItems(items: List<LibraryItemEntity>) {
        viewModelScope.launch(Dispatchers.IO) {
            items.forEach {
                storageManager.deleteMediaFiles(it)
                repository.deleteLibraryItem(it.id)
            }
            refreshStorageStats()
            emitToast(if (items.size == 1) "Removed from library" else "Removed ${items.size} items")
        }
    }

    fun openPhotoEditor(
        mediaItemId: String,
        projectId: String? = null,
        pendingPreset: DuskPreset? = null,
        pendingPresetIntensity: Float = 1.0f
    ) {
        viewModelScope.launch {
            _editorState.value = EditorSessionState.Loading
            undoStack.clear()
            redoStack.clear()

            val mediaItem = repository.getLibraryItem(mediaItemId)
            if (mediaItem == null) {
                _editorState.value = EditorSessionState.Error("Media file no longer exists.")
                return@launch
            }
            val existingProject = when {
                projectId != null -> repository.getProjectById(projectId)
                else -> repository.getLatestProjectForMedia(mediaItem.id)
            }
            var initialConfig = existingProject?.let { repository.decodeEditConfig(it.editConfigJson) } ?: EditConfig()
            if (pendingPreset != null) {
                initialConfig = initialConfig.blendedWithPreset(pendingPreset.config, pendingPresetIntensity, pendingPreset.id)
            }

            val decoded = withContext(Dispatchers.IO) {
                storageManager.decodeSampledBitmap(File(mediaItem.localPath), 1150)
            }
            if (decoded == null) {
                _editorState.value = EditorSessionState.Error(
                    if (mediaItem.mediaType == "RAW") "Unable to decode this RAW file format on this device."
                    else "Could not load photograph."
                )
                return@launch
            }

            _baseBitmap.value = decoded
            _lutPreviews.value = emptyMap()
            viewModelScope.launch(Dispatchers.Default) {
                _originalHistogram.value = ImageProcessor.buildHistogram(decoded, fastSample = false)
            }
            _editorState.value = EditorSessionState.Ready(
                mediaItem = mediaItem,
                projectId = existingProject?.id,
                projectName = existingProject?.name ?: mediaItem.title,
                config = initialConfig,
                baseConfig = initialConfig,
                canUndo = false,
                canRedo = false,
                isRendering = true
            )
            triggerRender(initialConfig, decoded, isInteractive = false)
        }
    }

    fun beginGestureEdit() {
        val current = _editorState.value as? EditorSessionState.Ready ?: return
        currentConfigSnapshotForUndo = current.config
    }

    fun commitGestureEdit() {
        val snapshot = currentConfigSnapshotForUndo ?: return
        val current = _editorState.value as? EditorSessionState.Ready ?: return
        if (snapshot != current.config) {
            pushUndo(snapshot)
            _editorState.value = current.copy(canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty())
            scheduleAutoSave(current.config)
        }
        currentConfigSnapshotForUndo = null
    }

    fun updateConfig(transform: (EditConfig) -> EditConfig, recordUndo: Boolean = false, interactive: Boolean = true) {
        val current = _editorState.value as? EditorSessionState.Ready ?: return
        val newConfig = transform(current.config)
        if (newConfig == current.config) return

        if (recordUndo) {
            pushUndo(current.config)
        }
        _editorState.value = current.copy(
            config = newConfig,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            isRendering = true
        )
        val bmp = _baseBitmap.value ?: return
        triggerRender(newConfig, bmp, isInteractive = interactive)
        if (!interactive) {
            scheduleAutoSave(newConfig)
        }
    }

    fun applyPreset(preset: DuskPreset, intensity: Float = 1.0f) {
        val current = _editorState.value as? EditorSessionState.Ready ?: return
        pushUndo(current.config)
        val next = current.config.blendedWithPreset(preset.config, intensity, preset.id)
        _editorState.value = current.copy(
            config = next,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            isRendering = true
        )
        val bmp = _baseBitmap.value ?: return
        triggerRender(next, bmp, isInteractive = false)
        scheduleAutoSave(next)
    }

    fun undo() {
        val current = _editorState.value as? EditorSessionState.Ready ?: return
        if (undoStack.isEmpty()) return
        redoStack.addLast(current.config)
        val prev = undoStack.removeLast()
        _editorState.value = current.copy(
            config = prev,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            isRendering = true
        )
        val bmp = _baseBitmap.value ?: return
        triggerRender(prev, bmp, isInteractive = false)
        scheduleAutoSave(prev)
    }

    fun redo() {
        val current = _editorState.value as? EditorSessionState.Ready ?: return
        if (redoStack.isEmpty()) return
        undoStack.addLast(current.config)
        val next = redoStack.removeLast()
        _editorState.value = current.copy(
            config = next,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            isRendering = true
        )
        val bmp = _baseBitmap.value ?: return
        triggerRender(next, bmp, isInteractive = false)
        scheduleAutoSave(next)
    }

    fun resetAllEdits() {
        val current = _editorState.value as? EditorSessionState.Ready ?: return
        pushUndo(current.config)
        val clean = EditConfig()
        _editorState.value = current.copy(
            config = clean,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            isRendering = true
        )
        val bmp = _baseBitmap.value ?: return
        triggerRender(clean, bmp, isInteractive = false)
        scheduleAutoSave(clean)
    }

    fun applyAutoTone() {
        val current = _editorState.value as? EditorSessionState.Ready ?: return
        val bmp = _baseBitmap.value ?: return
        viewModelScope.launch {
            val next = withContext(Dispatchers.Default) {
                ImageProcessor.computeAutoTone(bmp, current.config)
            }
            val latest = _editorState.value as? EditorSessionState.Ready ?: return@launch
            pushUndo(latest.config)
            _editorState.value = latest.copy(
                config = next,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                isRendering = true
            )
            triggerRender(next, bmp, isInteractive = false)
            scheduleAutoSave(next)
            emitToast("Applied Auto Tone")
        }
    }

    fun copyEdits() {
        val current = _editorState.value as? EditorSessionState.Ready ?: return
        copiedEditConfig = current.config
        _hasCopiedEdits.value = true
        emitToast("Copied edits")
    }

    fun pasteEdits() {
        val copied = copiedEditConfig ?: return
        val current = _editorState.value as? EditorSessionState.Ready ?: return
        pushUndo(current.config)
        // Preserve the destination photo's own geometry, mask, and video trim
        val merged = copied.copy(
            crop = current.config.crop,
            mask = current.config.mask,
            trimStartMs = current.config.trimStartMs,
            trimEndMs = current.config.trimEndMs
        )
        _editorState.value = current.copy(
            config = merged,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            isRendering = true
        )
        val bmp = _baseBitmap.value ?: return
        triggerRender(merged, bmp, isInteractive = false)
        scheduleAutoSave(merged)
        emitToast("Pasted edits")
    }

    private fun pushUndo(config: EditConfig) {
        if (undoStack.size >= 40) undoStack.removeFirst()
        undoStack.addLast(config)
        redoStack.clear()
    }

    private fun triggerRender(config: EditConfig, base: Bitmap, isInteractive: Boolean) {
        renderJob?.cancel()
        renderJob = viewModelScope.launch {
            if (isInteractive) delay(16L)
            val result = withContext(Dispatchers.Default) {
                val activeLut = if (config.lutId != null) lutStorageManager.loadLutSync(config.lutId) else null
                val bmp = ImageProcessor.process(
                    source = base,
                    config = config,
                    applyCrop = true,
                    isPreview = isInteractive,
                    lut3d = activeLut
                )
                val hist = ImageProcessor.buildHistogram(bmp, fastSample = isInteractive)
                bmp to hist
            }
            _previewBitmap.value = result.first
            _histogram.value = result.second
            val curr = _editorState.value
            if (curr is EditorSessionState.Ready) {
                _editorState.value = curr.copy(isRendering = false)
            }
        }
    }

    private fun scheduleAutoSave(config: EditConfig) {
        saveDebounceJob?.cancel()
        saveDebounceJob = viewModelScope.launch {
            delay(450L)
            saveCurrentProject(silent = true)
        }
    }

    fun saveCurrentProject(customName: String? = null, silent: Boolean = false) {
        val current = _editorState.value as? EditorSessionState.Ready ?: return
        viewModelScope.launch {
            val preview = _previewBitmap.value
            val thumbPath = withContext(Dispatchers.IO) {
                if (preview != null) storageManager.saveEditedThumbnail(current.mediaItem.id, preview)
                else current.mediaItem.thumbnailPath
            }
            val saved = repository.saveProject(
                existingProjectId = current.projectId,
                mediaItem = current.mediaItem,
                name = customName ?: current.projectName,
                config = current.config,
                thumbnailPath = thumbPath
            )
            val latest = _editorState.value
            if (latest is EditorSessionState.Ready) {
                _editorState.value = latest.copy(projectId = saved.id, projectName = saved.name)
            }
            refreshStorageStats()
            if (!silent) emitToast("Saved project \"${saved.name}\"")
        }
    }

    fun exportCurrentPhoto(format: ExportFormat, quality: Int, resolution: ExportResolution) {
        val current = _editorState.value as? EditorSessionState.Ready ?: return
        if (_isExporting.value) return
        _isExporting.value = true
        viewModelScope.launch {
            // Ensure latest project snapshot is persisted first
            val preview = _previewBitmap.value
            val thumbPath = withContext(Dispatchers.IO) {
                if (preview != null) storageManager.saveEditedThumbnail(current.mediaItem.id, preview)
                else current.mediaItem.thumbnailPath
            }
            val savedProject = repository.saveProject(
                existingProjectId = current.projectId,
                mediaItem = current.mediaItem,
                name = current.projectName,
                config = current.config,
                thumbnailPath = thumbPath
            )
            val activeLut = if (current.config.lutId != null) {
                lutStorageManager.loadLut(current.config.lutId)
            } else null
            val result = storageManager.exportImage(
                sourceFile = File(current.mediaItem.localPath),
                projectName = savedProject.name,
                config = current.config,
                format = format,
                quality = quality,
                resolution = resolution,
                lut3d = activeLut
            )
            if (result.success) {
                repository.markProjectExported(savedProject.id, result.uri?.toString())
            }
            _exportResult.value = result
            _isExporting.value = false
            refreshStorageStats()
        }
    }

    fun importCubeLut(uri: Uri) {
        viewModelScope.launch {
            lutStorageManager.importLut(uri)
                .onSuccess { meta ->
                    val updated = lutStorageManager.listLuts()
                    _importedLuts.value = updated
                    emitToast("Imported LUT \"${meta.name}\" (${meta.size}³)")
                    // Auto-apply newly imported LUT in photo editor for instant feedback
                    if (_editorState.value is EditorSessionState.Ready) {
                        updateConfig({ it.copy(lutId = meta.id, lutIntensity = 1.0f) }, recordUndo = true, interactive = false)
                    }
                    ensureLutPreviewsLoaded()
                }
                .onFailure { err ->
                    emitToast(err.localizedMessage ?: "Invalid .cube LUT file.")
                }
        }
    }

    fun renameLut(id: String, newName: String) {
        viewModelScope.launch {
            _importedLuts.value = lutStorageManager.renameLut(id, newName)
            emitToast("Renamed LUT")
        }
    }

    fun deleteLut(id: String) {
        viewModelScope.launch {
            _importedLuts.value = lutStorageManager.deleteLut(id)
            _lutPreviews.value = _lutPreviews.value - id
            val current = _editorState.value as? EditorSessionState.Ready
            if (current?.config?.lutId == id) {
                updateConfig({ it.copy(lutId = null, lutIntensity = 1f) }, recordUndo = true, interactive = false)
            }
            emitToast("Removed LUT")
        }
    }

    fun ensureLutPreviewsLoaded() {
        val list = _importedLuts.value
        val base = _baseBitmap.value ?: return
        if (list.isEmpty()) return
        viewModelScope.launch(Dispatchers.Default) {
            val scale = 140f / maxOf(1, maxOf(base.width, base.height))
            val thumbBase = Bitmap.createScaledBitmap(
                base,
                maxOf(1, (base.width * scale).toInt()),
                maxOf(1, (base.height * scale).toInt()),
                true
            )
            val currentMap = _lutPreviews.value.toMutableMap()
            var changed = false
            for (meta in list) {
                if (currentMap.containsKey(meta.id)) continue
                val lut = lutStorageManager.loadLutSync(meta.id) ?: continue
                currentMap[meta.id] = ImageProcessor.process(
                    source = thumbBase,
                    config = EditConfig(lutId = meta.id, lutIntensity = 1f),
                    applyCrop = false,
                    isPreview = true,
                    lut3d = lut
                )
                changed = true
            }
            if (changed) {
                _lutPreviews.value = currentMap.toMap()
            }
        }
    }

    fun saveVideoProject(mediaItem: LibraryItemEntity, projectId: String?, config: EditConfig) {
        viewModelScope.launch {
            repository.saveProject(
                existingProjectId = projectId,
                mediaItem = mediaItem,
                name = "${mediaItem.title} Cut",
                config = config,
                thumbnailPath = mediaItem.thumbnailPath
            )
            emitToast("Video project saved")
        }
    }

    fun saveCustomPreset(name: String, description: String, category: PresetCategory, config: EditConfig, existingId: String? = null) {
        viewModelScope.launch {
            repository.saveCustomPreset(name, description, category, config, existingId)
            if (existingId != null) {
                _presetPreviews.value = _presetPreviews.value - existingId
            }
            emitToast(if (existingId != null) "Updated preset \"${name.uppercase()}\"" else "Saved preset \"${name.uppercase()}\"")
        }
    }

    fun duplicatePreset(preset: DuskPreset) {
        viewModelScope.launch {
            repository.duplicatePreset(preset)
            emitToast("Duplicated preset")
        }
    }

    fun deleteCustomPreset(preset: DuskPreset) {
        if (!preset.isCustom) return
        viewModelScope.launch {
            repository.deleteCustomPreset(preset.id)
            emitToast("Deleted \"${preset.name}\"")
        }
    }

    fun toggleFavoritePreset(preset: DuskPreset) {
        viewModelScope.launch {
            repository.toggleFavoritePreset(preset)
        }
    }

    fun renameProject(project: ProjectEntity, newName: String) {
        viewModelScope.launch {
            repository.renameProject(project.id, newName)
        }
    }

    fun duplicateProject(project: ProjectEntity) {
        viewModelScope.launch {
            repository.duplicateProject(project)
            emitToast("Duplicated project")
        }
    }

    fun deleteProject(project: ProjectEntity) {
        viewModelScope.launch {
            repository.deleteProject(project.id)
            emitToast("Deleted project")
        }
    }

    fun ensurePresetPreviewsLoaded(list: List<DuskPreset>) {
        if (list.isEmpty()) return
        viewModelScope.launch(Dispatchers.Default) {
            val samples = sampleBitmaps ?: loadSampleBitmaps().also { sampleBitmaps = it }
            val currentMap = _presetPreviews.value.toMutableMap()
            var changed = false
            for (preset in list) {
                if (currentMap.containsKey(preset.id)) continue
                val src = samples[preset.sampleType] ?: samples[0] ?: continue
                val graded = ImageProcessor.process(
                    source = src,
                    config = preset.config,
                    applyCrop = false,
                    isPreview = true
                )
                currentMap[preset.id] = graded
                changed = true
                if (currentMap.size % 4 == 0) {
                    _presetPreviews.value = currentMap.toMap()
                }
            }
            if (changed) {
                _presetPreviews.value = currentMap.toMap()
            }
        }
    }

    fun getRawSampleBitmap(sampleType: Int): Bitmap? {
        val samples = sampleBitmaps ?: loadSampleBitmaps().also { sampleBitmaps = it }
        return samples[sampleType] ?: samples[0]
    }

    private fun loadSampleBitmaps(): Map<Int, Bitmap> {
        val res = app.resources
        fun decode(id: Int, targetW: Int): Bitmap {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(res, id, opts)
            var sample = 1
            while (opts.outWidth / sample > targetW * 1.5f) sample *= 2
            val bmp = BitmapFactory.decodeResource(res, id, BitmapFactory.Options().apply { inSampleSize = sample })
            val scale = targetW.toFloat() / maxOf(1, bmp.width)
            return Bitmap.createScaledBitmap(bmp, targetW, maxOf(1, (bmp.height * scale).toInt()), true)
        }
        return mapOf(
            0 to decode(R.drawable.img_dusk_landscape, 360),
            1 to decode(R.drawable.img_dusk_portrait, 360),
            2 to decode(R.drawable.img_dusk_street, 360)
        )
    }

    // Preferences wrappers
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { userPreferences.setThemeMode(mode) }
    fun setExportFormat(format: ExportFormat) = viewModelScope.launch { userPreferences.setExportFormat(format) }
    fun setExportQuality(q: Int) = viewModelScope.launch { userPreferences.setExportQuality(q) }
    fun setExportResolution(r: ExportResolution) = viewModelScope.launch { userPreferences.setExportResolution(r) }
    fun setVideoQuality(q: String) = viewModelScope.launch { userPreferences.setVideoQuality(q) }
    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch { userPreferences.setHapticsEnabled(enabled) }

    fun closeEditor() {
        renderJob?.cancel()
        saveDebounceJob?.cancel()
        _editorState.value = EditorSessionState.Idle
        _baseBitmap.value = null
        _previewBitmap.value = null
        _lutPreviews.value = emptyMap()
        _histogram.value = HistogramData()
        _originalHistogram.value = HistogramData()
    }

    companion object {
        fun formatBytes(bytes: Long): String {
            return when {
                bytes >= 1_073_741_824L -> "%.1f GB".format(bytes / 1_073_741_824f)
                bytes >= 1_048_576L -> "%.1f MB".format(bytes / 1_048_576f)
                bytes >= 1_024L -> "%.0f KB".format(bytes / 1_024f)
                else -> "$bytes B"
            }
        }
    }
}
