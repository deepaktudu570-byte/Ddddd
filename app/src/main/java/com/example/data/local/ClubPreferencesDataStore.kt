package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.clubDataStore: DataStore<Preferences> by preferencesDataStore(name = "sdyc_club_prefs")

data class ClubSettingsState(
    val darkMode: Boolean = true,
    val notifyMatches: Boolean = true,
    val notifyFixtures: Boolean = true,
    val notifyGallery: Boolean = true,
    val notifyNotices: Boolean = true,
    val notifyFinance: Boolean = true,
    val lastSyncedEpochMs: Long = 0L
)

class ClubPreferencesDataStore(context: Context) {
    private val dataStore = context.applicationContext.clubDataStore

    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val NOTIFY_MATCHES = booleanPreferencesKey("notify_matches")
        val NOTIFY_FIXTURES = booleanPreferencesKey("notify_fixtures")
        val NOTIFY_GALLERY = booleanPreferencesKey("notify_gallery")
        val NOTIFY_NOTICES = booleanPreferencesKey("notify_notices")
        val NOTIFY_FINANCE = booleanPreferencesKey("notify_finance")
        val LAST_SYNCED_MS = longPreferencesKey("last_synced_ms")
    }

    val settingsFlow: Flow<ClubSettingsState> = dataStore.data.map { prefs ->
        ClubSettingsState(
            darkMode = prefs[Keys.DARK_MODE] ?: true,
            notifyMatches = prefs[Keys.NOTIFY_MATCHES] ?: true,
            notifyFixtures = prefs[Keys.NOTIFY_FIXTURES] ?: true,
            notifyGallery = prefs[Keys.NOTIFY_GALLERY] ?: true,
            notifyNotices = prefs[Keys.NOTIFY_NOTICES] ?: true,
            notifyFinance = prefs[Keys.NOTIFY_FINANCE] ?: true,
            lastSyncedEpochMs = prefs[Keys.LAST_SYNCED_MS] ?: 0L
        )
    }

    suspend fun setDarkMode(enabled: Boolean) {
        dataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setNotifyMatches(enabled: Boolean) {
        dataStore.edit { it[Keys.NOTIFY_MATCHES] = enabled }
    }

    suspend fun setNotifyFixtures(enabled: Boolean) {
        dataStore.edit { it[Keys.NOTIFY_FIXTURES] = enabled }
    }

    suspend fun setNotifyGallery(enabled: Boolean) {
        dataStore.edit { it[Keys.NOTIFY_GALLERY] = enabled }
    }

    suspend fun setNotifyNotices(enabled: Boolean) {
        dataStore.edit { it[Keys.NOTIFY_NOTICES] = enabled }
    }

    suspend fun setNotifyFinance(enabled: Boolean) {
        dataStore.edit { it[Keys.NOTIFY_FINANCE] = enabled }
    }

    suspend fun updateLastSynced(epochMs: Long) {
        dataStore.edit { it[Keys.LAST_SYNCED_MS] = epochMs }
    }
}
