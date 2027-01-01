package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.RawOn
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.db.LibraryItemEntity
import com.example.data.model.LibraryFilter
import com.example.data.model.MediaSortOrder
import com.example.ui.components.DuskPillChip
import com.example.ui.components.DuskWordmark
import com.example.ui.components.SmallStatusDot
import com.example.ui.components.SubtleBadge
import com.example.ui.theme.DuskTheme
import com.example.ui.theme.NumericValueStyle
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LibraryScreen(
    items: List<LibraryItemEntity>,
    onImportUris: (List<Uri>, forcedType: String?, openFirst: Boolean) -> Unit,
    onOpenPhoto: (String) -> Unit,
    onOpenVideo: (String) -> Unit,
    onOpenCamera: () -> Unit,
    onToggleFavorite: (LibraryItemEntity) -> Unit,
    onDeleteItems: (List<LibraryItemEntity>) -> Unit,
    contentPadding: PaddingValues = PaddingValues()
) {
    val colors = DuskTheme.colors
    var selectedFilter by remember { mutableStateOf(LibraryFilter.ALL) }
    var sortOrder by remember { mutableStateOf(MediaSortOrder.NEWEST) }
    var isGridView by remember { mutableStateOf(true) }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showSortMenu by remember { mutableStateOf(false) }
    var showImportMenu by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }

    val inSelectionMode = selectedIds.isNotEmpty()

    // Zero-permission Android Photo Picker launchers (Play Policy compliant)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 12)
    ) { uris ->
        if (uris.isNotEmpty()) onImportUris(uris, null, uris.size == 1)
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 6)
    ) { uris ->
        if (uris.isNotEmpty()) onImportUris(uris, "VIDEO", uris.size == 1)
    }

    val rawPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportUris(listOf(uri), "RAW", true)
    }

    val filteredItems = remember(items, selectedFilter, sortOrder, searchQuery) {
        val base = items.filter { item ->
            val matchesFilter = when (selectedFilter) {
                LibraryFilter.ALL -> true
                LibraryFilter.PHOTOS -> item.mediaType == "PHOTO" || item.mediaType == "RAW"
                LibraryFilter.VIDEOS -> item.mediaType == "VIDEO"
                LibraryFilter.RAW -> item.mediaType == "RAW"
                LibraryFilter.FAVORITES -> item.isFavorite
                LibraryFilter.RECENT_EDITS -> item.isEdited
            }
            val matchesSearch = searchQuery.isBlank() ||
                item.title.contains(searchQuery, ignoreCase = true) ||
                item.albumName.contains(searchQuery, ignoreCase = true) ||
                item.mediaType.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesSearch
        }
        when (sortOrder) {
            MediaSortOrder.NEWEST -> base.sortedByDescending { it.importedAt }
            MediaSortOrder.OLDEST -> base.sortedBy { it.importedAt }
            MediaSortOrder.NAME -> base.sortedBy { it.title.lowercase() }
        }
    }

    val recentlyEdited = remember(items) {
        items.filter { it.isEdited }.sortedByDescending { it.lastEditedAt ?: it.importedAt }.take(8)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(top = contentPadding.calculateTopPadding())
    ) {
        // Minimal top toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (inSelectionMode) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { selectedIds = emptySet() },
                        modifier = Modifier.testTag("library_cancel_selection")
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "Cancel selection", tint = colors.textPrimary)
                    }
                    Text(
                        text = "${selectedIds.size} selected",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                }
                IconButton(
                    onClick = {
                        val toDelete = items.filter { it.id in selectedIds }
                        onDeleteItems(toDelete)
                        selectedIds = emptySet()
                    },
                    modifier = Modifier.testTag("library_delete_selected")
                ) {
                    Icon(Icons.Outlined.Delete, contentDescription = "Delete selected", tint = colors.danger)
                }
            } else {
                DuskWordmark()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showSearch = !showSearch },
                        modifier = Modifier.testTag("library_search_btn")
                    ) {
                        Icon(
                            Icons.Outlined.Search,
                            contentDescription = "Search library",
                            tint = if (showSearch) colors.accent else colors.textSecondary
                        )
                    }
                    IconButton(
                        onClick = onOpenCamera,
                        modifier = Modifier.testTag("library_camera_btn")
                    ) {
                        Icon(
                            Icons.Outlined.CameraAlt,
                            contentDescription = "Open pro camera",
                            tint = colors.textSecondary
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { showImportMenu = true },
                            modifier = Modifier.testTag("library_import_btn")
                        ) {
                            Icon(
                                Icons.Outlined.AddPhotoAlternate,
                                contentDescription = "Import media",
                                tint = colors.accent
                            )
                        }
                        DropdownMenu(
                            expanded = showImportMenu,
                            onDismissRequest = { showImportMenu = false },
                            containerColor = colors.surfaceElevated
                        ) {
                            DropdownMenuItem(
                                text = { Text("Import Photos & Videos", color = colors.textPrimary) },
                                leadingIcon = { Icon(Icons.Outlined.PhotoLibrary, null, tint = colors.accent) },
                                onClick = {
                                    showImportMenu = false
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Import Videos", color = colors.textPrimary) },
                                leadingIcon = { Icon(Icons.Outlined.VideoLibrary, null, tint = colors.textSecondary) },
                                onClick = {
                                    showImportMenu = false
                                    videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Import RAW (DNG)", color = colors.textPrimary) },
                                leadingIcon = { Icon(Icons.Outlined.RawOn, null, tint = colors.textSecondary) },
                                onClick = {
                                    showImportMenu = false
                                    rawPicker.launch(arrayOf("image/x-adobe-dng", "image/dng", "image/*", "*/*"))
                                }
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = showSearch) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search photos, videos, albums…", color = colors.textMuted) },
                singleLine = true,
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search", tint = colors.textSecondary)
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.surfaceSecondary,
                    unfocusedContainerColor = colors.surfaceSecondary,
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.border,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .testTag("library_search_input")
            )
        }

        // Empty state when no device media has been imported yet
        if (items.isEmpty()) {
            EmptyLibraryState(
                onImportPhotos = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                },
                onImportVideos = {
                    videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                },
                onImportRaw = {
                    rawPicker.launch(arrayOf("image/x-adobe-dng", "image/dng", "image/*", "*/*"))
                },
                onOpenCamera = onOpenCamera,
                bottomPadding = contentPadding.calculateBottomPadding()
            )
            return@Column
        }

        // Filter row + Grid/List + Sort controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 20.dp, end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(LibraryFilter.entries) { filter ->
                    DuskPillChip(
                        label = filter.label,
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter }
                    )
                }
            }
            Box {
                IconButton(
                    onClick = { showSortMenu = true },
                    modifier = Modifier.testTag("library_sort_btn")
                ) {
                    Icon(Icons.Outlined.Sort, contentDescription = "Sort media", tint = colors.textSecondary, modifier = Modifier.size(20.dp))
                }
                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false },
                    containerColor = colors.surfaceElevated
                ) {
                    MediaSortOrder.entries.forEach { order ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    order.label,
                                    color = if (sortOrder == order) colors.accent else colors.textPrimary
                                )
                            },
                            onClick = {
                                sortOrder = order
                                showSortMenu = false
                            }
                        )
                    }
                }
            }
            IconButton(
                onClick = { isGridView = !isGridView },
                modifier = Modifier
                    .padding(end = 6.dp)
                    .testTag("library_view_toggle")
            ) {
                Icon(
                    if (isGridView) Icons.Outlined.ViewAgenda else Icons.Outlined.GridView,
                    contentDescription = "Toggle grid or list view",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (filteredItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("No matching media", style = MaterialTheme.typography.titleMedium, color = colors.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    Text("Try another filter or import new files.", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                }
            }
        } else if (isGridView) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 112.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 2.dp,
                    end = 2.dp,
                    top = 4.dp,
                    bottom = contentPadding.calculateBottomPadding() + 20.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (selectedFilter == LibraryFilter.ALL && searchQuery.isBlank() && recentlyEdited.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(modifier = Modifier.padding(bottom = 14.dp, top = 4.dp)) {
                            Text(
                                text = "RECENTLY EDITED",
                                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.4.sp),
                                color = colors.textMuted,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 18.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(recentlyEdited, key = { "recent_${it.id}" }) { item ->
                                    Box(
                                        modifier = Modifier
                                            .width(104.dp)
                                            .aspectRatio(4f / 5f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(0.6.dp, colors.border, RoundedCornerShape(8.dp))
                                            .clickable {
                                                if (item.mediaType == "VIDEO") onOpenVideo(item.id)
                                                else onOpenPhoto(item.id)
                                            }
                                    ) {
                                        AsyncImage(
                                            model = File(item.thumbnailPath),
                                            contentDescription = item.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth()
                                                .background(
                                                    Brush.verticalGradient(listOf(Color.Transparent, Color(0xBF000000)))
                                                )
                                                .padding(6.dp)
                                        ) {
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                                                color = Color(0xFFF5F5F2),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "ALL MEDIA  ·  ${filteredItems.size}",
                                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.4.sp),
                                color = colors.textMuted,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                items(filteredItems, key = { it.id }) { item ->
                    val isSelected = item.id in selectedIds
                    MediaGridCell(
                        item = item,
                        selected = isSelected,
                        selectionMode = inSelectionMode,
                        onClick = {
                            if (inSelectionMode) {
                                selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                            } else {
                                if (item.mediaType == "VIDEO") onOpenVideo(item.id) else onOpenPhoto(item.id)
                            }
                        },
                        onLongClick = {
                            selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                        }
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 20.dp)
            ) {
                items(filteredItems, key = { it.id }) { item ->
                    MediaListRow(
                        item = item,
                        onClick = {
                            if (item.mediaType == "VIDEO") onOpenVideo(item.id) else onOpenPhoto(item.id)
                        },
                        onToggleFavorite = { onToggleFavorite(item) }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 88.dp, end = 20.dp),
                        thickness = 0.5.dp,
                        color = colors.border.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyLibraryState(
    onImportPhotos: () -> Unit,
    onImportVideos: () -> Unit,
    onImportRaw: () -> Unit,
    onOpenCamera: () -> Unit,
    bottomPadding: androidx.compose.ui.unit.Dp
) {
    val colors = DuskTheme.colors
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_empty_darkroom) else null

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .padding(bottom = bottomPadding + 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AsyncImage(
                    model = R.drawable.img_empty_darkroom,
                    contentDescription = "Minimalist darkroom print frames",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(10.dp))
                        .border(0.6.dp, colors.border, RoundedCornerShape(10.dp))
                )
                Spacer(Modifier.height(28.dp))
                Text(
                    text = "Shape the light. Keep the feeling.",
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.6.sp),
                    color = colors.accent
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Your darkroom awaits",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Import photos, videos, or DNG RAW files from your device. Every adjustment is local, private, and non-destructive.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = onImportPhotos,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("empty_import_photo_btn"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    )
                ) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Import Photos & Videos", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onImportRaw,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("empty_import_raw_btn"),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(0.8.dp, colors.border)
                    ) {
                        Icon(Icons.Outlined.RawOn, null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("RAW (DNG)", color = colors.textPrimary, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenCamera,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("empty_open_camera_btn"),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(0.8.dp, colors.border)
                    ) {
                        Icon(Icons.Outlined.CameraAlt, null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Camera", color = colors.textPrimary, maxLines = 1)
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onImportVideos,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("empty_import_video_btn"),
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(0.6.dp, colors.border.copy(alpha = 0.6f))
                ) {
                    Icon(Icons.Outlined.VideoLibrary, null, tint = colors.textSecondary, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import Video Only", color = colors.textSecondary)
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun MediaGridCell(
    item: LibraryItemEntity,
    selected: Boolean,
    selectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = DuskTheme.colors
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .background(colors.surface)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .testTag("library_media_cell")
    ) {
        AsyncImage(
            model = File(item.thumbnailPath),
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        if (selected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.accent.copy(alpha = 0.25f))
                    .border(2.dp, colors.accent)
            )
        }
        // Subtle top-left media type badge
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (item.mediaType == "RAW") {
                SubtleBadge("RAW", color = Color(0xFFF5F5F2), bgColor = Color(0xA6101010))
            }
            if (item.isEdited) {
                SmallStatusDot(colors.accent)
            }
        }
        // Top-right selection or favourite
        if (selectionMode) {
            Icon(
                imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Outlined.CheckCircle,
                contentDescription = if (selected) "Selected" else "Not selected",
                tint = if (selected) colors.accent else Color(0xCCFFFFFF),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(20.dp)
            )
        } else if (item.isFavorite) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = "Favourite",
                tint = colors.accent,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(14.dp)
            )
        }
        // Bottom-right video duration
        if (item.mediaType == "VIDEO") {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xB3000000))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(11.dp))
                Text(
                    text = formatDuration(item.durationMs),
                    style = NumericValueStyle.copy(fontSize = 9.5.sp),
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun MediaListRow(
    item: LibraryItemEntity,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val colors = DuskTheme.colors
    val dateStr = remember(item.importedAt) {
        SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(item.importedAt))
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(colors.surface)
        ) {
            AsyncImage(
                model = File(item.thumbnailPath),
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (item.mediaType == "VIDEO") {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color(0xA6000000)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(14.dp))
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.mediaType == "RAW") SubtleBadge("RAW")
                if (item.isEdited) SmallStatusDot(colors.accent)
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = buildString {
                    append(dateStr)
                    if (item.width > 0 && item.height > 0) append("  ·  ${item.width}×${item.height}")
                    if (item.mediaType == "VIDEO" && item.durationMs > 0) append("  ·  ${formatDuration(item.durationMs)}")
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted
            )
        }
        IconButton(onClick = onToggleFavorite) {
            Icon(
                imageVector = if (item.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = "Toggle favourite",
                tint = if (item.isFavorite) colors.accent else colors.textMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%d:%02d".format(min, sec)
}
