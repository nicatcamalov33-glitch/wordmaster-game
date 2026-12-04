package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AudioPreferences
import com.example.domain.InputStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.wordMasterDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "wordmaster_prefs"
)

class PreferencesStore(private val context: Context) {

    private object Keys {
        val MUSIC_MUTED = booleanPreferencesKey("music_muted")
        val SFX_MUTED = booleanPreferencesKey("sfx_muted")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val INPUT_STYLE = stringPreferencesKey("input_style")
        val ACTIVE_THEME = stringPreferencesKey("active_theme")
        val CUSTOM_AVATAR_URI = stringPreferencesKey("custom_avatar_uri")
        val LOCAL_ENTITLEMENTS = stringSetPreferencesKey("local_entitlements")
    }

    val audioPreferences: Flow<AudioPreferences> = context.wordMasterDataStore.data.map { prefs ->
        val rawInput = prefs[Keys.INPUT_STYLE] ?: InputStyle.TILES.name
        val style = InputStyle.entries.firstOrNull { it.name == rawInput } ?: InputStyle.TILES
        AudioPreferences(
            musicMuted = prefs[Keys.MUSIC_MUTED] ?: false,
            sfxMuted = prefs[Keys.SFX_MUTED] ?: false,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            preferredInput = style,
            customAvatarUri = prefs[Keys.CUSTOM_AVATAR_URI]?.takeIf { it.isNotBlank() }
        )
    }

    val activeThemeId: Flow<String> = context.wordMasterDataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_THEME] ?: "cyber_neon"
    }

    val localEntitlements: Flow<Set<String>> = context.wordMasterDataStore.data.map { prefs ->
        prefs[Keys.LOCAL_ENTITLEMENTS] ?: emptySet()
    }

    suspend fun setMusicMuted(muted: Boolean) {
        context.wordMasterDataStore.edit { it[Keys.MUSIC_MUTED] = muted }
    }

    suspend fun setSfxMuted(muted: Boolean) {
        context.wordMasterDataStore.edit { it[Keys.SFX_MUTED] = muted }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.wordMasterDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setPreferredInput(style: InputStyle) {
        context.wordMasterDataStore.edit { it[Keys.INPUT_STYLE] = style.name }
    }

    suspend fun setActiveThemeId(themeId: String) {
        context.wordMasterDataStore.edit { it[Keys.ACTIVE_THEME] = themeId }
    }

    suspend fun setCustomAvatarUri(uri: String?) {
        context.wordMasterDataStore.edit { prefs ->
            if (uri.isNullOrBlank()) prefs.remove(Keys.CUSTOM_AVATAR_URI)
            else prefs[Keys.CUSTOM_AVATAR_URI] = uri
        }
    }

    suspend fun addLocalEntitlements(ids: Collection<String>) {
        context.wordMasterDataStore.edit { prefs ->
            val current = prefs[Keys.LOCAL_ENTITLEMENTS] ?: emptySet()
            prefs[Keys.LOCAL_ENTITLEMENTS] = current + ids
        }
    }

    suspend fun setLocalEntitlements(ids: Set<String>) {
        context.wordMasterDataStore.edit { prefs ->
            prefs[Keys.LOCAL_ENTITLEMENTS] = ids
        }
    }
}
