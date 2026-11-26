package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "sales_harian_prefs")

class AppPreferences(private val context: Context) {

    companion object {
        const val DEFAULT_GAS_URL =
            "https://script.google.com/macros/s/AKfycbzo82zpcC6MFGWVRp8yImBrpktqWcimUm518_Ld1PBRy2DEftp1ezw1s9blX7vl5X6r/exec"

        private val KEY_GAS_URL = stringPreferencesKey("gas_web_app_url")
        private val KEY_LAST_SYNC = longPreferencesKey("last_sync_millis")
    }

    val gasUrlFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_GAS_URL]?.takeIf { it.isNotBlank() } ?: DEFAULT_GAS_URL
    }

    val lastSyncFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[KEY_LAST_SYNC] ?: 0L
    }

    suspend fun getGasUrl(): String = gasUrlFlow.first()

    suspend fun saveGasUrl(url: String) {
        val clean = url.trim().ifBlank { DEFAULT_GAS_URL }
        context.dataStore.edit { prefs ->
            prefs[KEY_GAS_URL] = clean
        }
    }

    suspend fun updateLastSync(millis: Long = System.currentTimeMillis()) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LAST_SYNC] = millis
        }
    }
}
