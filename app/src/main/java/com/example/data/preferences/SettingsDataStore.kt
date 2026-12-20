package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.CanvasPreset
import com.example.model.ExportFormat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "screenframe_settings")

data class UserPreferences(
    val hasCompletedOnboarding: Boolean = false,
    val useFullGlassBlur: Boolean = true,
    val defaultExportFormat: ExportFormat = ExportFormat.PNG,
    val defaultExportQuality: Int = 94,
    val defaultCanvasPreset: CanvasPreset = CanvasPreset.PLAY_STORE_PORTRAIT,
    val snapToGuidesEnabled: Boolean = true
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("has_completed_onboarding")
        val FULL_GLASS_BLUR = booleanPreferencesKey("use_full_glass_blur")
        val DEFAULT_EXPORT_FORMAT = stringPreferencesKey("default_export_format")
        val DEFAULT_EXPORT_QUALITY = intPreferencesKey("default_export_quality")
        val DEFAULT_CANVAS_PRESET = stringPreferencesKey("default_canvas_preset")
        val SNAP_TO_GUIDES = booleanPreferencesKey("snap_to_guides_enabled")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val format = prefs[Keys.DEFAULT_EXPORT_FORMAT]?.let { name ->
            ExportFormat.entries.firstOrNull { it.name == name }
        } ?: ExportFormat.PNG
        val preset = prefs[Keys.DEFAULT_CANVAS_PRESET]?.let { name ->
            CanvasPreset.entries.firstOrNull { it.name == name }
        } ?: CanvasPreset.PLAY_STORE_PORTRAIT

        UserPreferences(
            hasCompletedOnboarding = prefs[Keys.ONBOARDING_DONE] ?: false,
            useFullGlassBlur = prefs[Keys.FULL_GLASS_BLUR] ?: true,
            defaultExportFormat = format,
            defaultExportQuality = (prefs[Keys.DEFAULT_EXPORT_QUALITY] ?: 94).coerceIn(50, 100),
            defaultCanvasPreset = preset,
            snapToGuidesEnabled = prefs[Keys.SNAP_TO_GUIDES] ?: true
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_DONE] = completed }
    }

    suspend fun setFullGlassBlur(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FULL_GLASS_BLUR] = enabled }
    }

    suspend fun setDefaultExportFormat(format: ExportFormat) {
        context.dataStore.edit { it[Keys.DEFAULT_EXPORT_FORMAT] = format.name }
    }

    suspend fun setDefaultExportQuality(quality: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_EXPORT_QUALITY] = quality.coerceIn(50, 100) }
    }

    suspend fun setDefaultCanvasPreset(preset: CanvasPreset) {
        context.dataStore.edit { it[Keys.DEFAULT_CANVAS_PRESET] = preset.name }
    }

    suspend fun setSnapToGuidesEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SNAP_TO_GUIDES] = enabled }
    }
}
