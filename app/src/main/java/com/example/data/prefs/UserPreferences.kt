package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ExportFormat
import com.example.data.model.ExportResolution
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "duskroom_prefs")

data class UserPrefs(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val exportFormat: ExportFormat = ExportFormat.JPEG,
    val exportQuality: Int = 92,
    val exportResolution: ExportResolution = ExportResolution.ORIGINAL,
    val videoExportQuality: String = "High (1080p)",
    val hapticsEnabled: Boolean = true
)

class UserPreferences(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val EXPORT_FORMAT = stringPreferencesKey("export_format")
        val EXPORT_QUALITY = intPreferencesKey("export_quality")
        val EXPORT_RESOLUTION = stringPreferencesKey("export_resolution")
        val VIDEO_QUALITY = stringPreferencesKey("video_quality")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
    }

    val prefs: Flow<UserPrefs> = context.dataStore.data.map { p ->
        UserPrefs(
            themeMode = runCatching { ThemeMode.valueOf(p[Keys.THEME_MODE] ?: "DARK") }.getOrDefault(ThemeMode.DARK),
            exportFormat = runCatching { ExportFormat.valueOf(p[Keys.EXPORT_FORMAT] ?: "JPEG") }.getOrDefault(ExportFormat.JPEG),
            exportQuality = p[Keys.EXPORT_QUALITY] ?: 92,
            exportResolution = runCatching { ExportResolution.valueOf(p[Keys.EXPORT_RESOLUTION] ?: "ORIGINAL") }.getOrDefault(ExportResolution.ORIGINAL),
            videoExportQuality = p[Keys.VIDEO_QUALITY] ?: "High (1080p)",
            hapticsEnabled = p[Keys.HAPTICS] ?: true
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) = context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    suspend fun setExportFormat(format: ExportFormat) = context.dataStore.edit { it[Keys.EXPORT_FORMAT] = format.name }
    suspend fun setExportQuality(quality: Int) = context.dataStore.edit { it[Keys.EXPORT_QUALITY] = quality.coerceIn(50, 100) }
    suspend fun setExportResolution(res: ExportResolution) = context.dataStore.edit { it[Keys.EXPORT_RESOLUTION] = res.name }
    suspend fun setVideoQuality(quality: String) = context.dataStore.edit { it[Keys.VIDEO_QUALITY] = quality }
    suspend fun setHapticsEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.HAPTICS] = enabled }
}
