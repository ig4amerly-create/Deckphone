package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.deckDataStore: DataStore<Preferences> by preferencesDataStore(name = "deckpc_prefs")

data class DeckPrefsData(
    val keepScreenOn: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val gridColumns: Int = 0, // 0 = Auto, 2, 3, 4
    val themeMode: ThemeMode = ThemeMode.DARK,
    val appLanguage: AppLanguage = AppLanguage.SPANISH,
    val activeProfileId: Long = 0L,
    val activePcId: Long = 0L
)

class DeckPreferences(context: Context) {
    private val dataStore = context.applicationContext.deckDataStore

    private object Keys {
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val ACTIVE_PROFILE_ID = longPreferencesKey("active_profile_id")
        val ACTIVE_PC_ID = longPreferencesKey("active_pc_id")
    }

    val prefsFlow: Flow<DeckPrefsData> = dataStore.data.map { prefs ->
        DeckPrefsData(
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            gridColumns = (prefs[Keys.GRID_COLUMNS] ?: 0).coerceIn(0, 4),
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            appLanguage = AppLanguage.fromKey(prefs[Keys.APP_LANGUAGE]),
            activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID] ?: 0L,
            activePcId = prefs[Keys.ACTIVE_PC_ID] ?: 0L
        )
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        dataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setGridColumns(columns: Int) {
        dataStore.edit { it[Keys.GRID_COLUMNS] = columns.coerceIn(0, 4) }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        dataStore.edit { it[Keys.APP_LANGUAGE] = language.key }
    }

    suspend fun setActiveProfileId(profileId: Long) {
        dataStore.edit { it[Keys.ACTIVE_PROFILE_ID] = profileId }
    }

    suspend fun setActivePcId(pcId: Long) {
        dataStore.edit { it[Keys.ACTIVE_PC_ID] = pcId }
    }
}
