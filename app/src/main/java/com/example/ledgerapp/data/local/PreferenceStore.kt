package com.example.ledgerapp.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private val Context.preferenceDataStore: DataStore<Preferences> by preferencesDataStore(name = "ledger_prefs")

@Singleton
class PreferenceStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val deviceId = stringPreferencesKey("device_id")
        val lastSyncTimestamp = stringPreferencesKey("last_sync_timestamp")
    }

    val deviceIdFlow: Flow<String> = context.preferenceDataStore.data
        .map { prefs ->
            prefs[Keys.deviceId] ?: run {
                val newId = UUID.randomUUID().toString()
                saveDeviceId(newId)
                newId
            }
        }

    private suspend fun saveDeviceId(id: String) {
        context.preferenceDataStore.edit { it[Keys.deviceId] = id }
    }

    val lastSyncTimestampFlow: Flow<String?> = context.preferenceDataStore.data
        .map { it[Keys.lastSyncTimestamp] }

    suspend fun updateLastSyncTimestamp(timestamp: String) {
        context.preferenceDataStore.edit { it[Keys.lastSyncTimestamp] = timestamp }
    }
}
