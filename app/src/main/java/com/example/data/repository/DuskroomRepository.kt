package com.example.data.repository

import com.example.data.db.CustomPresetEntity
import com.example.data.db.DuskroomDatabase
import com.example.data.db.FavoritePresetEntity
import com.example.data.db.LibraryItemEntity
import com.example.data.db.ProjectEntity
import com.example.data.model.DuskPreset
import com.example.data.model.EditConfig
import com.example.data.model.PresetCatalog
import com.example.data.model.PresetCategory
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.UUID

class DuskroomRepository(private val db: DuskroomDatabase) {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val editConfigAdapter = moshi.adapter(EditConfig::class.java)

    val libraryItems: Flow<List<LibraryItemEntity>> = db.libraryDao().observeAll()
    val projects: Flow<List<ProjectEntity>> = db.projectDao().observeAll()

    val allPresets: Flow<List<DuskPreset>> = combine(
        db.presetDao().observeCustomPresets(),
        db.presetDao().observeFavoritePresetIds()
    ) { customEntities, favIds ->
        val favSet = favIds.toSet()
        val builtIns = PresetCatalog.builtInPresets.map { it.copy(isFavorite = it.id in favSet) }
        val customs = customEntities.map { entity ->
            DuskPreset(
                id = entity.id,
                name = entity.name,
                description = entity.description,
                category = runCatching { PresetCategory.valueOf(entity.category) }
                    .getOrDefault(PresetCategory.CUSTOM),
                config = decodeEditConfig(entity.editConfigJson),
                isPro = false,
                isCustom = true,
                isFavorite = entity.isFavorite || entity.id in favSet,
                sampleType = 0
            )
        }
        customs + builtIns
    }

    fun encodeEditConfig(config: EditConfig): String {
        return runCatching { editConfigAdapter.toJson(config) }.getOrDefault("{}")
    }

    fun decodeEditConfig(json: String): EditConfig {
        return runCatching { editConfigAdapter.fromJson(json) ?: EditConfig() }.getOrDefault(EditConfig())
    }

    suspend fun addLibraryItem(item: LibraryItemEntity) {
        db.libraryDao().upsert(item)
    }

    suspend fun getLibraryItem(id: String): LibraryItemEntity? = db.libraryDao().getById(id)

    suspend fun toggleLibraryFavorite(item: LibraryItemEntity) {
        db.libraryDao().setFavorite(item.id, !item.isFavorite)
    }

    suspend fun deleteLibraryItem(id: String) {
        db.projectDao().deleteForMedia(id)
        db.libraryDao().deleteById(id)
    }

    suspend fun getAllLibraryItemsOnce(): List<LibraryItemEntity> = db.libraryDao().getAllOnce()

    suspend fun getLatestProjectForMedia(mediaItemId: String): ProjectEntity? {
        return db.projectDao().getLatestForMedia(mediaItemId)
    }

    suspend fun getProjectById(id: String): ProjectEntity? = db.projectDao().getById(id)

    suspend fun saveProject(
        existingProjectId: String?,
        mediaItem: LibraryItemEntity,
        name: String,
        config: EditConfig,
        thumbnailPath: String
    ): ProjectEntity {
        val now = System.currentTimeMillis()
        val existing = existingProjectId?.let { db.projectDao().getById(it) }
        val project = ProjectEntity(
            id = existing?.id ?: UUID.randomUUID().toString(),
            mediaItemId = mediaItem.id,
            name = name.ifBlank { mediaItem.title },
            mediaType = mediaItem.mediaType,
            originalPath = mediaItem.localPath,
            thumbnailPath = thumbnailPath.ifBlank { mediaItem.thumbnailPath },
            editConfigJson = encodeEditConfig(config),
            exportStatus = existing?.exportStatus ?: "Draft",
            lastExportUri = existing?.lastExportUri,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        db.projectDao().upsert(project)
        db.libraryDao().updateEditedThumbnail(mediaItem.id, thumbnailPath.ifBlank { mediaItem.thumbnailPath }, now)
        return project
    }

    suspend fun renameProject(id: String, newName: String) {
        db.projectDao().rename(id, newName.trim().ifBlank { "Untitled Edit" })
    }

    suspend fun duplicateProject(project: ProjectEntity) {
        val now = System.currentTimeMillis()
        val copy = project.copy(
            id = UUID.randomUUID().toString(),
            name = "${project.name} Copy",
            exportStatus = "Draft",
            createdAt = now,
            updatedAt = now
        )
        db.projectDao().upsert(copy)
    }

    suspend fun deleteProject(id: String) {
        db.projectDao().deleteById(id)
    }

    suspend fun markProjectExported(projectId: String, uri: String?) {
        db.projectDao().markExported(projectId, "Exported", uri)
    }

    suspend fun saveCustomPreset(
        name: String,
        description: String,
        category: PresetCategory,
        config: EditConfig,
        existingId: String? = null
    ) {
        val entity = CustomPresetEntity(
            id = existingId ?: "custom_${UUID.randomUUID()}",
            name = name.trim().uppercase(),
            description = description.trim().ifBlank { "Custom non-destructive film grade." },
            category = category.name,
            editConfigJson = encodeEditConfig(config),
            createdAt = System.currentTimeMillis()
        )
        db.presetDao().upsertCustom(entity)
    }

    suspend fun duplicatePreset(preset: DuskPreset) {
        saveCustomPreset(
            name = "${preset.name} COPY",
            description = preset.description,
            category = if (preset.category == PresetCategory.ALL) PresetCategory.CUSTOM else preset.category,
            config = preset.config
        )
    }

    suspend fun deleteCustomPreset(id: String) {
        db.presetDao().deleteCustom(id)
    }

    suspend fun toggleFavoritePreset(preset: DuskPreset) {
        if (preset.isCustom) {
            db.presetDao().setCustomFavorite(preset.id, !preset.isFavorite)
        } else {
            if (preset.isFavorite) {
                db.presetDao().removeFavorite(preset.id)
            } else {
                db.presetDao().addFavorite(FavoritePresetEntity(preset.id))
            }
        }
    }
}
