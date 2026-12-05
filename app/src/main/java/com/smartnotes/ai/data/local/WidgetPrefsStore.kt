package com.smartnotes.ai.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.widgetPrefsDataStore by preferencesDataStore(name = "smart_notes_widget_prefs")

data class WidgetButtonStyle(
    val backgroundColorHex: String,
    val iconColorHex: String,
    val shape: String, // "circle", "rounded", "squircle"
    val cornerRadiusDp: Int
)

data class WidgetPrefs(
    val themeMode: String = "light",
    val layoutMode: String = "expanded", // "compact" or "expanded"
    val sizePreset: String = "4x3", // "2x2", "4x2", "4x3", "4x4"
    val backgroundColorHex: String = "#FFFFFF",
    val transparencyPercent: Int = 92,
    val sourceFilter: String = "all", // "all", "notebook:<id>", "folder:<id>"
    val maxNotes: Int = 5,
    val showContentPreview: Boolean = true,
    val editButton: WidgetButtonStyle = WidgetButtonStyle("#1A73E8", "#FFFFFF", "circle", 20),
    val addButton: WidgetButtonStyle = WidgetButtonStyle("#16A34A", "#FFFFFF", "circle", 20),
    val voiceButton: WidgetButtonStyle = WidgetButtonStyle("#7C3AED", "#FFFFFF", "circle", 20)
)

class WidgetPrefsStore(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val LAYOUT = stringPreferencesKey("layout_mode")
        val SIZE = stringPreferencesKey("size_preset")
        val BG_HEX = stringPreferencesKey("bg_hex")
        val TRANSPARENCY = intPreferencesKey("transparency_percent")
        val SOURCE_FILTER = stringPreferencesKey("source_filter")
        val MAX_NOTES = intPreferencesKey("max_notes")
        val SHOW_PREVIEW = booleanPreferencesKey("show_preview")

        val EDIT_BG = stringPreferencesKey("edit_bg")
        val EDIT_ICON = stringPreferencesKey("edit_icon")
        val EDIT_SHAPE = stringPreferencesKey("edit_shape")
        val EDIT_RADIUS = intPreferencesKey("edit_radius")

        val ADD_BG = stringPreferencesKey("add_bg")
        val ADD_ICON = stringPreferencesKey("add_icon")
        val ADD_SHAPE = stringPreferencesKey("add_shape")
        val ADD_RADIUS = intPreferencesKey("add_radius")

        val VOICE_BG = stringPreferencesKey("voice_bg")
        val VOICE_ICON = stringPreferencesKey("voice_icon")
        val VOICE_SHAPE = stringPreferencesKey("voice_shape")
        val VOICE_RADIUS = intPreferencesKey("voice_radius")
    }

    val prefsFlow: Flow<WidgetPrefs> = context.widgetPrefsDataStore.data.map { p ->
        WidgetPrefs(
            themeMode = p[Keys.THEME] ?: "light",
            layoutMode = p[Keys.LAYOUT] ?: "expanded",
            sizePreset = p[Keys.SIZE] ?: "4x3",
            backgroundColorHex = p[Keys.BG_HEX] ?: "#FFFFFF",
            transparencyPercent = p[Keys.TRANSPARENCY] ?: 92,
            sourceFilter = p[Keys.SOURCE_FILTER] ?: "all",
            maxNotes = p[Keys.MAX_NOTES] ?: 5,
            showContentPreview = p[Keys.SHOW_PREVIEW] ?: true,
            editButton = WidgetButtonStyle(
                backgroundColorHex = p[Keys.EDIT_BG] ?: "#1A73E8",
                iconColorHex = p[Keys.EDIT_ICON] ?: "#FFFFFF",
                shape = p[Keys.EDIT_SHAPE] ?: "circle",
                cornerRadiusDp = p[Keys.EDIT_RADIUS] ?: 20
            ),
            addButton = WidgetButtonStyle(
                backgroundColorHex = p[Keys.ADD_BG] ?: "#16A34A",
                iconColorHex = p[Keys.ADD_ICON] ?: "#FFFFFF",
                shape = p[Keys.ADD_SHAPE] ?: "circle",
                cornerRadiusDp = p[Keys.ADD_RADIUS] ?: 20
            ),
            voiceButton = WidgetButtonStyle(
                backgroundColorHex = p[Keys.VOICE_BG] ?: "#7C3AED",
                iconColorHex = p[Keys.VOICE_ICON] ?: "#FFFFFF",
                shape = p[Keys.VOICE_SHAPE] ?: "circle",
                cornerRadiusDp = p[Keys.VOICE_RADIUS] ?: 20
            )
        )
    }

    suspend fun readConfig(): WidgetPrefs = prefsFlow.first()

    suspend fun saveConfig(prefs: WidgetPrefs) {
        context.widgetPrefsDataStore.edit { e ->
            e[Keys.THEME] = prefs.themeMode
            e[Keys.LAYOUT] = prefs.layoutMode
            e[Keys.SIZE] = prefs.sizePreset
            e[Keys.BG_HEX] = prefs.backgroundColorHex
            e[Keys.TRANSPARENCY] = prefs.transparencyPercent
            e[Keys.SOURCE_FILTER] = prefs.sourceFilter
            e[Keys.MAX_NOTES] = prefs.maxNotes
            e[Keys.SHOW_PREVIEW] = prefs.showContentPreview

            e[Keys.EDIT_BG] = prefs.editButton.backgroundColorHex
            e[Keys.EDIT_ICON] = prefs.editButton.iconColorHex
            e[Keys.EDIT_SHAPE] = prefs.editButton.shape
            e[Keys.EDIT_RADIUS] = prefs.editButton.cornerRadiusDp

            e[Keys.ADD_BG] = prefs.addButton.backgroundColorHex
            e[Keys.ADD_ICON] = prefs.addButton.iconColorHex
            e[Keys.ADD_SHAPE] = prefs.addButton.shape
            e[Keys.ADD_RADIUS] = prefs.addButton.cornerRadiusDp

            e[Keys.VOICE_BG] = prefs.voiceButton.backgroundColorHex
            e[Keys.VOICE_ICON] = prefs.voiceButton.iconColorHex
            e[Keys.VOICE_SHAPE] = prefs.voiceButton.shape
            e[Keys.VOICE_RADIUS] = prefs.voiceButton.cornerRadiusDp
        }
    }
}
