package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dantePrefs by preferencesDataStore(name = "dante_settings")

class SettingsStore(private val context: Context) {
    private object Keys {
        val AUTOSAVE_MS = longPreferencesKey("autosave_interval_ms")
        val CACHE_LIMIT = longPreferencesKey("cache_limit_bytes")
        val RESOLUTION = stringPreferencesKey("default_resolution")
        val AUTO_PROXY = booleanPreferencesKey("auto_proxy")
        val PROXY_HEIGHT = intPreferencesKey("proxy_height")
    }

    val settingsFlow: Flow<AppSettings> = context.dantePrefs.data.map { prefs ->
        AppSettings(
            autosaveIntervalMs = prefs[Keys.AUTOSAVE_MS] ?: 15_000L,
            cacheLimitBytes = prefs[Keys.CACHE_LIMIT] ?: (256L * 1000L * 1000L),
            defaultResolution = prefs[Keys.RESOLUTION] ?: "1080p",
            autoProxy = prefs[Keys.AUTO_PROXY] ?: true,
            proxyHeight = prefs[Keys.PROXY_HEIGHT] ?: 540,
        )
    }

    suspend fun setAutosave(ms: Long) {
        context.dantePrefs.edit { it[Keys.AUTOSAVE_MS] = ms }
    }

    suspend fun setCacheLimit(bytes: Long) {
        context.dantePrefs.edit { it[Keys.CACHE_LIMIT] = bytes }
    }

    suspend fun setDefaultResolution(res: String) {
        context.dantePrefs.edit { it[Keys.RESOLUTION] = res }
    }

    suspend fun setAutoProxy(enabled: Boolean) {
        context.dantePrefs.edit { it[Keys.AUTO_PROXY] = enabled }
    }

    suspend fun setProxyHeight(height: Int) {
        context.dantePrefs.edit { it[Keys.PROXY_HEIGHT] = height }
    }
}
