package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "library_items")
data class LibraryItemEntity(
    @PrimaryKey val id: String,
    val title: String,
    val localPath: String,        // app-internal copy of the untouched original
    val originalUri: String,      // source URI reference for display/metadata
    val thumbnailPath: String,    // cached preview thumbnail
    val mediaType: String,        // "PHOTO", "VIDEO", "RAW"
    val mimeType: String,
    val width: Int = 0,
    val height: Int = 0,
    val durationMs: Long = 0L,
    val fileSizeBytes: Long = 0L,
    val albumName: String = "Imports",
    val isFavorite: Boolean = false,
    val isEdited: Boolean = false,
    val importedAt: Long = System.currentTimeMillis(),
    val lastEditedAt: Long? = null
)

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val mediaItemId: String,
    val name: String,
    val mediaType: String,        // "PHOTO", "VIDEO", "RAW"
    val originalPath: String,
    val thumbnailPath: String,
    val editConfigJson: String,
    val exportStatus: String = "Draft", // "Draft", "Exported"
    val lastExportUri: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_presets")
data class CustomPresetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val category: String,
    val editConfigJson: String,
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorite_presets")
data class FavoritePresetEntity(
    @PrimaryKey val presetId: String
)
