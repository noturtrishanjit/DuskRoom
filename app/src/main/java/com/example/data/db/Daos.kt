package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LibraryDao {
    @Query("SELECT * FROM library_items ORDER BY importedAt DESC")
    fun observeAll(): Flow<List<LibraryItemEntity>>

    @Query("SELECT * FROM library_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): LibraryItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: LibraryItemEntity)

    @Update
    suspend fun update(item: LibraryItemEntity)

    @Query("UPDATE library_items SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: String, isFavorite: Boolean)

    @Query("UPDATE library_items SET isEdited = 1, lastEditedAt = :timestamp WHERE id = :id")
    suspend fun markEdited(id: String, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE library_items SET thumbnailPath = :thumbPath, isEdited = 1, lastEditedAt = :timestamp WHERE id = :id")
    suspend fun updateEditedThumbnail(id: String, thumbPath: String, timestamp: Long = System.currentTimeMillis())

    @Query("DELETE FROM library_items WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT * FROM library_items")
    suspend fun getAllOnce(): List<LibraryItemEntity>
}

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE mediaItemId = :mediaItemId ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getLatestForMedia(mediaItemId: String): ProjectEntity?

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(project: ProjectEntity)

    @Query("UPDATE projects SET name = :name, updatedAt = :timestamp WHERE id = :id")
    suspend fun rename(id: String, name: String, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE projects SET exportStatus = :status, lastExportUri = :uri, updatedAt = :timestamp WHERE id = :id")
    suspend fun markExported(id: String, status: String, uri: String?, timestamp: Long = System.currentTimeMillis())

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM projects WHERE mediaItemId = :mediaItemId")
    suspend fun deleteForMedia(mediaItemId: String)
}

@Dao
interface PresetDao {
    @Query("SELECT * FROM custom_presets ORDER BY createdAt DESC")
    fun observeCustomPresets(): Flow<List<CustomPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustom(preset: CustomPresetEntity)

    @Query("DELETE FROM custom_presets WHERE id = :id")
    suspend fun deleteCustom(id: String)

    @Query("UPDATE custom_presets SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun setCustomFavorite(id: String, isFavorite: Boolean)

    @Query("SELECT presetId FROM favorite_presets")
    fun observeFavoritePresetIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(entity: FavoritePresetEntity)

    @Query("DELETE FROM favorite_presets WHERE presetId = :presetId")
    suspend fun removeFavorite(presetId: String)
}
