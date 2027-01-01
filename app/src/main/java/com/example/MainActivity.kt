package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.db.LibraryItemEntity
import com.example.data.model.DuskPreset
import com.example.data.model.EditConfig
import com.example.ui.DuskroomViewModel
import com.example.ui.components.DuskMonogramMark
import com.example.ui.screens.CameraScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.PhotoEditorScreen
import com.example.ui.screens.PresetsScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VideoEditorScreen
import com.example.ui.theme.DuskTheme
import com.example.ui.theme.DuskroomTheme
import com.example.ui.theme.WordmarkStyle
import kotlinx.coroutines.delay

enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    LIBRARY("Library", Icons.Filled.PhotoLibrary, Icons.Outlined.PhotoLibrary),
    PRESETS("Presets", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    DISCOVER("Discover", Icons.Filled.Explore, Icons.Outlined.Explore),
    PROJECTS("Projects", Icons.Filled.FolderCopy, Icons.Outlined.FolderCopy),
    SETTINGS("Settings", Icons.Filled.Tune, Icons.Outlined.Tune)
}

sealed interface AppDestination {
    data object MainTabs : AppDestination
    data object PhotoEditor : AppDestination
    data class VideoEditor(
        val mediaItem: LibraryItemEntity,
        val initialConfig: EditConfig,
        val projectId: String?
    ) : AppDestination
    data object Camera : AppDestination
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: DuskroomViewModel = viewModel()
            DuskroomRootApp(vm)
        }
    }
}

@Composable
private fun DuskroomRootApp(vm: DuskroomViewModel) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val libraryItems by vm.libraryItems.collectAsStateWithLifecycle()
    val projects by vm.projects.collectAsStateWithLifecycle()
    val presets by vm.presets.collectAsStateWithLifecycle()
    val presetPreviews by vm.presetPreviews.collectAsStateWithLifecycle()
    val editorState by vm.editorState.collectAsStateWithLifecycle()
    val baseBitmap by vm.baseBitmap.collectAsStateWithLifecycle()
    val previewBitmap by vm.previewBitmap.collectAsStateWithLifecycle()
    val histogram by vm.histogram.collectAsStateWithLifecycle()
    val originalHistogram by vm.originalHistogram.collectAsStateWithLifecycle()
    val isExporting by vm.isExporting.collectAsStateWithLifecycle()
    val exportResult by vm.exportResult.collectAsStateWithLifecycle()
    val storageStats by vm.storageStats.collectAsStateWithLifecycle()
    val hasCopiedEdits by vm.hasCopiedEdits.collectAsStateWithLifecycle()
    val importedLuts by vm.importedLuts.collectAsStateWithLifecycle()
    val lutPreviews by vm.lutPreviews.collectAsStateWithLifecycle()

    var showSplash by remember { mutableStateOf(true) }
    var currentTab by remember { mutableStateOf(MainTab.LIBRARY) }
    var destination by remember { mutableStateOf<AppDestination>(AppDestination.MainTabs) }
    var pendingPresetForImport by remember { mutableStateOf<DuskPreset?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        delay(850L)
        showSplash = false
    }

    LaunchedEffect(Unit) {
        vm.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val pickPhotoWithPresetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val preset = pendingPresetForImport
        pendingPresetForImport = null
        if (uri != null) {
            vm.importMediaUris(
                uris = listOf(uri),
                forcedType = "PHOTO",
                openFirst = true,
                onOpenPhoto = { id ->
                    vm.openPhotoEditor(id, pendingPreset = preset)
                    destination = AppDestination.PhotoEditor
                }
            )
        }
    }

    fun openVideoItem(mediaId: String, projectId: String? = null) {
        val item = libraryItems.find { it.id == mediaId } ?: return
        val proj = when {
            projectId != null -> projects.find { it.id == projectId }
            else -> projects.firstOrNull { it.mediaItemId == mediaId }
        }
        val cfg = proj?.let { vm.repository.decodeEditConfig(it.editConfigJson) } ?: EditConfig()
        destination = AppDestination.VideoEditor(item, cfg, proj?.id)
    }

    DuskroomTheme(themeMode = prefs.themeMode) {
        val colors = DuskTheme.colors

        Box(modifier = Modifier.fillMaxSize().background(colors.background)) {
            when (val dest = destination) {
                AppDestination.PhotoEditor -> {
                    PhotoEditorScreen(
                        state = editorState,
                        baseBitmap = baseBitmap,
                        previewBitmap = previewBitmap,
                        histogram = histogram,
                        originalHistogram = originalHistogram,
                        presets = presets,
                        presetPreviews = presetPreviews,
                        importedLuts = importedLuts,
                        lutPreviews = lutPreviews,
                        prefs = prefs,
                        isExporting = isExporting,
                        exportResult = exportResult,
                        hasCopiedEdits = hasCopiedEdits,
                        onRequestPresetPreviews = vm::ensurePresetPreviewsLoaded,
                        onRequestLutPreviews = vm::ensureLutPreviewsLoaded,
                        onImportCubeLut = vm::importCubeLut,
                        onRenameLut = vm::renameLut,
                        onDeleteLut = vm::deleteLut,
                        onBack = {
                            vm.saveCurrentProject(silent = true)
                            vm.closeEditor()
                            destination = AppDestination.MainTabs
                        },
                        onUndo = vm::undo,
                        onRedo = vm::redo,
                        onResetAll = vm::resetAllEdits,
                        onAutoTone = vm::applyAutoTone,
                        onCopyEdits = vm::copyEdits,
                        onPasteEdits = vm::pasteEdits,
                        onBeginGesture = vm::beginGestureEdit,
                        onCommitGesture = vm::commitGestureEdit,
                        onUpdateConfig = vm::updateConfig,
                        onApplyPreset = vm::applyPreset,
                        onSaveProject = { name -> vm.saveCurrentProject(customName = name, silent = false) },
                        onSaveCustomPreset = vm::saveCustomPreset,
                        onExport = vm::exportCurrentPhoto,
                        onClearExportResult = vm::clearExportResult,
                        onShareExport = { res, fmt -> res.uri?.let { vm.storageManager.shareUri(it, fmt.mimeType) } }
                    )
                }

                is AppDestination.VideoEditor -> {
                    VideoEditorScreen(
                        mediaItem = dest.mediaItem,
                        initialConfig = dest.initialConfig,
                        projectId = dest.projectId,
                        presets = presets,
                        storageManager = vm.storageManager,
                        onSaveProject = { cfg -> vm.saveVideoProject(dest.mediaItem, dest.projectId, cfg) },
                        onShareUri = { uri -> vm.storageManager.shareUri(uri, "video/mp4") },
                        onBack = { destination = AppDestination.MainTabs }
                    )
                }

                AppDestination.Camera -> {
                    CameraScreen(
                        onCapturedFile = { file, isRaw ->
                            vm.importCapturedFile(file, isRaw) { item ->
                                vm.openPhotoEditor(item.id)
                                destination = AppDestination.PhotoEditor
                            }
                        },
                        onBack = { destination = AppDestination.MainTabs }
                    )
                }

                AppDestination.MainTabs -> {
                    val navItems = remember {
                        MainTab.entries.map { tab ->
                            com.example.ui.components.LiquidNavItem(
                                id = tab.name,
                                label = tab.label,
                                selectedIcon = tab.selectedIcon,
                                unselectedIcon = tab.unselectedIcon,
                                testTag = "nav_${tab.name.lowercase()}"
                            )
                        }
                    }

                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useRail = maxWidth >= 700.dp

                        Scaffold(
                            containerColor = colors.background,
                            contentWindowInsets = WindowInsets.statusBars,
                            snackbarHost = {
                                SnackbarHost(
                                    hostState = snackbarHostState,
                                    modifier = Modifier.padding(bottom = if (useRail) 12.dp else 94.dp)
                                ) { data ->
                                    Snackbar(
                                        containerColor = colors.surfaceElevated,
                                        contentColor = colors.textPrimary,
                                        snackbarData = data
                                    )
                                }
                            }
                        ) { innerPadding ->
                            Box(modifier = Modifier.fillMaxSize()) {
                                val contentPad = if (useRail) {
                                    PaddingValues(
                                        start = 94.dp,
                                        top = innerPadding.calculateTopPadding(),
                                        bottom = 24.dp
                                    )
                                } else {
                                    PaddingValues(
                                        top = innerPadding.calculateTopPadding(),
                                        bottom = innerPadding.calculateBottomPadding() + 98.dp
                                    )
                                }

                                AnimatedContent(
                                    targetState = currentTab,
                                    transitionSpec = {
                                        fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                                    },
                                    label = "main_tabs",
                                    modifier = Modifier.fillMaxSize()
                                ) { tab ->
                                    when (tab) {
                                        MainTab.LIBRARY -> LibraryScreen(
                                            items = libraryItems,
                                            onImportUris = { uris, forced, openFirst ->
                                                vm.importMediaUris(
                                                    uris = uris,
                                                    forcedType = forced,
                                                    openFirst = openFirst,
                                                    onOpenPhoto = { id ->
                                                        vm.openPhotoEditor(id)
                                                        destination = AppDestination.PhotoEditor
                                                    },
                                                    onOpenVideo = { id -> openVideoItem(id) }
                                                )
                                            },
                                            onOpenPhoto = { id ->
                                                vm.openPhotoEditor(id)
                                                destination = AppDestination.PhotoEditor
                                            },
                                            onOpenVideo = { id -> openVideoItem(id) },
                                            onOpenCamera = { destination = AppDestination.Camera },
                                            onToggleFavorite = vm::toggleLibraryFavorite,
                                            onDeleteItems = vm::deleteLibraryItems,
                                            contentPadding = contentPad
                                        )

                                        MainTab.PRESETS -> PresetsScreen(
                                            presets = presets,
                                            presetPreviews = presetPreviews,
                                            hasLibraryMedia = libraryItems.any { it.mediaType != "VIDEO" },
                                            onRequestPreviews = vm::ensurePresetPreviewsLoaded,
                                            getRawSampleBitmap = vm::getRawSampleBitmap,
                                            onToggleFavorite = vm::toggleFavoritePreset,
                                            onDuplicatePreset = vm::duplicatePreset,
                                            onDeletePreset = vm::deleteCustomPreset,
                                            onCreateCustomPreset = vm::saveCustomPreset,
                                            onUpdateCustomPreset = { id, name, desc, cat, cfg ->
                                                vm.saveCustomPreset(name, desc, cat, cfg, existingId = id)
                                            },
                                            onApplyPresetToPhoto = { preset, intensity ->
                                                val target = libraryItems.firstOrNull { it.mediaType != "VIDEO" }
                                                if (target != null) {
                                                    vm.openPhotoEditor(
                                                        mediaItemId = target.id,
                                                        pendingPreset = preset,
                                                        pendingPresetIntensity = intensity
                                                    )
                                                    destination = AppDestination.PhotoEditor
                                                }
                                            },
                                            onPickPhotoWithPreset = { preset ->
                                                pendingPresetForImport = preset
                                                pickPhotoWithPresetLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            contentPadding = contentPad
                                        )

                                        MainTab.DISCOVER -> DiscoverScreen(
                                            presets = presets,
                                            presetPreviews = presetPreviews,
                                            onRequestPreviews = vm::ensurePresetPreviewsLoaded,
                                            onOpenPresetsTab = { currentTab = MainTab.PRESETS },
                                            onSelectPreset = { preset ->
                                                val target = libraryItems.firstOrNull { it.mediaType != "VIDEO" }
                                                if (target != null) {
                                                    vm.openPhotoEditor(target.id, pendingPreset = preset)
                                                    destination = AppDestination.PhotoEditor
                                                } else {
                                                    currentTab = MainTab.PRESETS
                                                }
                                            },
                                            contentPadding = contentPad
                                        )

                                        MainTab.PROJECTS -> ProjectsScreen(
                                            projects = projects,
                                            onOpenProject = { proj ->
                                                if (proj.mediaType == "VIDEO") {
                                                    openVideoItem(proj.mediaItemId, proj.id)
                                                } else {
                                                    vm.openPhotoEditor(proj.mediaItemId, projectId = proj.id)
                                                    destination = AppDestination.PhotoEditor
                                                }
                                            },
                                            onRenameProject = vm::renameProject,
                                            onDuplicateProject = vm::duplicateProject,
                                            onDeleteProject = vm::deleteProject,
                                            onGoToLibrary = { currentTab = MainTab.LIBRARY },
                                            contentPadding = contentPad
                                        )

                                        MainTab.SETTINGS -> SettingsScreen(
                                            prefs = prefs,
                                            storageStats = storageStats,
                                            onRefreshStorage = vm::refreshStorageStats,
                                            onClearCache = vm::clearCache,
                                            onSetThemeMode = vm::setThemeMode,
                                            onSetExportFormat = vm::setExportFormat,
                                            onSetExportQuality = vm::setExportQuality,
                                            onSetExportResolution = vm::setExportResolution,
                                            onSetVideoQuality = vm::setVideoQuality,
                                            onSetHaptics = vm::setHapticsEnabled,
                                            contentPadding = contentPad
                                        )
                                    }
                                }

                                // Soft feathered bottom vignette so floating glass dock pops smoothly over any photo
                                if (!useRail) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .height(112.dp)
                                            .background(
                                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                                    listOf(
                                                        Color.Transparent,
                                                        colors.background.copy(alpha = 0.28f),
                                                        colors.background.copy(alpha = 0.58f)
                                                    )
                                                )
                                            )
                                    )
                                    com.example.ui.components.LiquidGlassNavBar(
                                        items = navItems,
                                        selectedIndex = currentTab.ordinal,
                                        onSelect = { idx -> currentTab = MainTab.entries[idx] },
                                        hapticsEnabled = prefs.hapticsEnabled,
                                        modifier = Modifier.align(Alignment.BottomCenter)
                                    )
                                } else {
                                    com.example.ui.components.LiquidGlassNavRail(
                                        items = navItems,
                                        selectedIndex = currentTab.ordinal,
                                        onSelect = { idx -> currentTab = MainTab.entries[idx] },
                                        modifier = Modifier.align(Alignment.CenterStart)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Minimalist refined Splash Overlay (short fade-in/out)
            AnimatedVisibility(
                visible = showSplash,
                enter = fadeIn(tween(240)),
                exit = fadeOut(tween(380))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF101010)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        DuskMonogramMark(color = Color(0xFFD6C7AE), modifier = Modifier.size(44.dp))
                        Text(
                            text = "DUSKROOM",
                            style = WordmarkStyle.copy(fontSize = 18.sp, letterSpacing = 6.sp),
                            color = Color(0xFFF5F5F2)
                        )
                        Text(
                            text = "Shape the light. Keep the feeling.",
                            style = MaterialTheme.typography.bodySmall.copy(letterSpacing = 1.0.sp),
                            color = Color(0xFF7A7974)
                        )
                    }
                }
            }
        }
    }
}
