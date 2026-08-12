package com.jatm.callfilter.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("settings")

class SettingsRepository(private val context: Context) {
    private val blockPrivateKey = booleanPreferencesKey("blockPrivateNumbers")
    private val historyEnabledKey = booleanPreferencesKey("historyEnabled")
    val blockPrivateNumbers = context.dataStore.data.map { it[blockPrivateKey] ?: false }
    val historyEnabled = context.dataStore.data.map { it[historyEnabledKey] ?: true }
    suspend fun setBlockPrivateNumbers(value: Boolean) { context.dataStore.edit { it[blockPrivateKey] = value } }
    suspend fun setHistoryEnabled(value: Boolean) { context.dataStore.edit { it[historyEnabledKey] = value } }
}
