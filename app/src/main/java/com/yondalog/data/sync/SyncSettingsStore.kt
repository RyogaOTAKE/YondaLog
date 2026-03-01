package com.yondalog.data.sync

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject

data class SyncSettings(
    val syncEnabled: Boolean,
    val syncUri: String?,
    val syncDisplayName: String?,
    val lastSyncAt: Long?,
    val lastError: String?,
    val dirty: Boolean,
    val lastLocalChangeAt: Long?,
    val needsInitialImport: Boolean
)

private val Context.syncDataStore by preferencesDataStore("sync_settings")

class SyncSettingsStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val SYNC_ENABLED = booleanPreferencesKey("sync_enabled")
        val SYNC_URI = stringPreferencesKey("sync_uri")
        val SYNC_DISPLAY_NAME = stringPreferencesKey("sync_display_name")
        val LAST_SYNC_AT = longPreferencesKey("last_sync_at")
        val LAST_ERROR = stringPreferencesKey("last_error")
        val DIRTY = booleanPreferencesKey("dirty")
        val LAST_LOCAL_CHANGE_AT = longPreferencesKey("last_local_change_at")
        val NEEDS_INITIAL_IMPORT = booleanPreferencesKey("needs_initial_import")
    }

    val settingsFlow: Flow<SyncSettings> = context.syncDataStore.data.map { prefs ->
        SyncSettings(
            syncEnabled = prefs[Keys.SYNC_ENABLED] ?: false,
            syncUri = prefs[Keys.SYNC_URI],
            syncDisplayName = prefs[Keys.SYNC_DISPLAY_NAME],
            lastSyncAt = prefs[Keys.LAST_SYNC_AT],
            lastError = prefs[Keys.LAST_ERROR],
            dirty = prefs[Keys.DIRTY] ?: false,
            lastLocalChangeAt = prefs[Keys.LAST_LOCAL_CHANGE_AT],
            needsInitialImport = prefs[Keys.NEEDS_INITIAL_IMPORT] ?: false
        )
    }

    suspend fun get(): SyncSettings {
        return context.syncDataStore.data.map { prefs ->
            SyncSettings(
                syncEnabled = prefs[Keys.SYNC_ENABLED] ?: false,
                syncUri = prefs[Keys.SYNC_URI],
                syncDisplayName = prefs[Keys.SYNC_DISPLAY_NAME],
                lastSyncAt = prefs[Keys.LAST_SYNC_AT],
                lastError = prefs[Keys.LAST_ERROR],
                dirty = prefs[Keys.DIRTY] ?: false,
                lastLocalChangeAt = prefs[Keys.LAST_LOCAL_CHANGE_AT],
                needsInitialImport = prefs[Keys.NEEDS_INITIAL_IMPORT] ?: false
            )
        }.first()
    }

    suspend fun setSyncFile(uri: String, displayName: String?) {
        context.syncDataStore.edit { prefs ->
            prefs[Keys.SYNC_URI] = uri
            if (displayName != null) {
                prefs[Keys.SYNC_DISPLAY_NAME] = displayName
            }
            prefs[Keys.SYNC_ENABLED] = true
            prefs[Keys.NEEDS_INITIAL_IMPORT] = true
            prefs.remove(Keys.LAST_ERROR)
        }
    }

    suspend fun setSyncEnabled(enabled: Boolean) {
        context.syncDataStore.edit { prefs ->
            prefs[Keys.SYNC_ENABLED] = enabled
        }
    }

    suspend fun markDirty(now: Long) {
        context.syncDataStore.edit { prefs ->
            prefs[Keys.DIRTY] = true
            prefs[Keys.LAST_LOCAL_CHANGE_AT] = now
        }
    }

    suspend fun markSynced(now: Long) {
        context.syncDataStore.edit { prefs ->
            prefs[Keys.DIRTY] = false
            prefs[Keys.LAST_SYNC_AT] = now
            prefs.remove(Keys.LAST_ERROR)
            prefs[Keys.NEEDS_INITIAL_IMPORT] = false
        }
    }

    suspend fun setError(message: String?) {
        context.syncDataStore.edit { prefs ->
            if (message.isNullOrBlank()) {
                prefs.remove(Keys.LAST_ERROR)
            } else {
                prefs[Keys.LAST_ERROR] = message
            }
        }
    }

    suspend fun clearInitialImportFlag() {
        context.syncDataStore.edit { prefs ->
            prefs[Keys.NEEDS_INITIAL_IMPORT] = false
        }
    }
}
