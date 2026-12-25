package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "micalc_prefs")

data class CalcHistoryEntry(
    val expression: String,
    val result: String,
    val timestamp: Long
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val CALC_HISTORY = stringPreferencesKey("calc_history")
        val HAS_SEEN_SPLASH = booleanPreferencesKey("has_seen_splash_v1")
        val PRIVACY_CONSENT = booleanPreferencesKey("privacy_consent_enabled")
    }

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        when (prefs[Keys.THEME_MODE]) {
            ThemeMode.LIGHT.name -> ThemeMode.LIGHT
            ThemeMode.DARK.name -> ThemeMode.DARK
            else -> ThemeMode.SYSTEM
        }
    }

    val hapticsEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.HAPTICS_ENABLED] ?: true
    }

    val hasSeenSplash: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.HAS_SEEN_SPLASH] ?: false
    }

    val privacyConsentEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.PRIVACY_CONSENT] ?: true
    }

    val history: Flow<List<CalcHistoryEntry>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.CALC_HISTORY].orEmpty()
        if (raw.isBlank()) {
            emptyList()
        } else {
            raw.lines().mapNotNull { line ->
                val parts = line.split("\t")
                if (parts.size >= 3) {
                    CalcHistoryEntry(
                        expression = parts[0],
                        result = parts[1],
                        timestamp = parts[2].toLongOrNull() ?: 0L
                    )
                } else null
            }
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setHasSeenSplash(seen: Boolean) {
        context.dataStore.edit { it[Keys.HAS_SEEN_SPLASH] = seen }
    }

    suspend fun setPrivacyConsentEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PRIVACY_CONSENT] = enabled }
    }

    suspend fun addHistoryEntry(entry: CalcHistoryEntry) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.CALC_HISTORY].orEmpty()
                .lines()
                .filter { it.isNotBlank() }
                .toMutableList()
            val serialized = "${entry.expression.replace("\t", " ")}\t${entry.result.replace("\t", " ")}\t${entry.timestamp}"
            current.add(0, serialized)
            prefs[Keys.CALC_HISTORY] = current.take(40).joinToString("\n")
        }
    }

    suspend fun clearHistory() {
        context.dataStore.edit { it.remove(Keys.CALC_HISTORY) }
    }
}
