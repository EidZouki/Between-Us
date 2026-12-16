package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.betweenUsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "between_us_prefs"
)

data class LocalAppPreferences(
    val soundEnabled: Boolean = true,
    val animationsEnabled: Boolean = true,
    val silentMode: Boolean = false,
    val activeRoomCode: String = "",
    val recentlyPlayedIds: Set<String> = emptySet()
)

class PreferencesManager(private val context: Context) {

    private object Keys {
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")
        val SILENT_MODE = booleanPreferencesKey("silent_mode")
        val ACTIVE_ROOM_CODE = stringPreferencesKey("active_room_code")
        val RECENT_QUESTION_IDS = stringSetPreferencesKey("recent_question_ids")
    }

    val preferencesFlow: Flow<LocalAppPreferences> = context.betweenUsDataStore.data.map { prefs ->
        LocalAppPreferences(
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
            silentMode = prefs[Keys.SILENT_MODE] ?: false,
            activeRoomCode = prefs[Keys.ACTIVE_ROOM_CODE] ?: "",
            recentlyPlayedIds = prefs[Keys.RECENT_QUESTION_IDS] ?: emptySet()
        )
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.betweenUsDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setAnimationsEnabled(enabled: Boolean) {
        context.betweenUsDataStore.edit { it[Keys.ANIMATIONS_ENABLED] = enabled }
    }

    suspend fun setSilentMode(enabled: Boolean) {
        context.betweenUsDataStore.edit { it[Keys.SILENT_MODE] = enabled }
    }

    suspend fun setActiveRoomCode(code: String) {
        context.betweenUsDataStore.edit { it[Keys.ACTIVE_ROOM_CODE] = code }
    }

    suspend fun addPlayedQuestions(questionIds: Collection<String>) {
        if (questionIds.isEmpty()) return
        context.betweenUsDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_QUESTION_IDS] ?: emptySet()
            val combined = (current + questionIds).toList().takeLast(200).toSet()
            prefs[Keys.RECENT_QUESTION_IDS] = combined
        }
    }

    suspend fun clearAll() {
        context.betweenUsDataStore.edit { it.clear() }
    }
}
