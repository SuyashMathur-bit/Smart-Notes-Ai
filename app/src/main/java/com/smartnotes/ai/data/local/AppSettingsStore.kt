package com.smartnotes.ai.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.smartnotes.ai.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appSettingsDataStore by preferencesDataStore(name = "smart_notes_app_settings")

data class AppSettings(
    val darkTheme: Boolean = false,
    val allowBixbyNoteAccess: Boolean = true,
    val confirmBeforeAiMutation: Boolean = true,
    val bixbyProxyBaseUrl: String = BuildConfig.BIXBY_PROXY_BASE_URL
)

class AppSettingsStore(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val ALLOW_BIXBY = booleanPreferencesKey("allow_bixby_note_access")
        val CONFIRM_AI = booleanPreferencesKey("confirm_before_ai_mutation")
        val PROXY_URL = stringPreferencesKey("bixby_proxy_base_url")
    }

    val settingsFlow: Flow<AppSettings> = context.appSettingsDataStore.data.map { p ->
        AppSettings(
            darkTheme = p[Keys.DARK_THEME] ?: false,
            allowBixbyNoteAccess = p[Keys.ALLOW_BIXBY] ?: true,
            confirmBeforeAiMutation = p[Keys.CONFIRM_AI] ?: true,
            bixbyProxyBaseUrl = p[Keys.PROXY_URL] ?: BuildConfig.BIXBY_PROXY_BASE_URL
        )
    }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.appSettingsDataStore.edit { e ->
            val current = AppSettings(
                darkTheme = e[Keys.DARK_THEME] ?: false,
                allowBixbyNoteAccess = e[Keys.ALLOW_BIXBY] ?: true,
                confirmBeforeAiMutation = e[Keys.CONFIRM_AI] ?: true,
                bixbyProxyBaseUrl = e[Keys.PROXY_URL] ?: BuildConfig.BIXBY_PROXY_BASE_URL
            )
            val next = transform(current)
            e[Keys.DARK_THEME] = next.darkTheme
            e[Keys.ALLOW_BIXBY] = next.allowBixbyNoteAccess
            e[Keys.CONFIRM_AI] = next.confirmBeforeAiMutation
            e[Keys.PROXY_URL] = next.bixbyProxyBaseUrl.trim().trimEnd('/')
        }
    }
}
