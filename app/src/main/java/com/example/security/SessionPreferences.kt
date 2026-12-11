package com.example.security

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.bizTrackDataStore: DataStore<Preferences> by preferencesDataStore(name = "biztrack_prefs")

data class AppPreferencesState(
    val darkThemeEnabled: Boolean = false,
    val lastAuditMillis: Long = 0L,
    val lastLowStockAlertCount: Int = 0,
    val lastDebtorCount: Int = 0,
    val lastBackupMillis: Long = 0L
)

class SessionPreferences(private val context: Context) {

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val LAST_AUDIT_MILLIS = longPreferencesKey("last_audit_millis")
        val LAST_LOW_STOCK_COUNT = intPreferencesKey("last_low_stock_count")
        val LAST_DEBTOR_COUNT = intPreferencesKey("last_debtor_count")
        val LAST_BACKUP_MILLIS = longPreferencesKey("last_backup_millis")
    }

    val preferencesFlow: Flow<AppPreferencesState> = context.bizTrackDataStore.data.map { prefs ->
        AppPreferencesState(
            darkThemeEnabled = prefs[Keys.DARK_THEME] ?: false,
            lastAuditMillis = prefs[Keys.LAST_AUDIT_MILLIS] ?: 0L,
            lastLowStockAlertCount = prefs[Keys.LAST_LOW_STOCK_COUNT] ?: 0,
            lastDebtorCount = prefs[Keys.LAST_DEBTOR_COUNT] ?: 0,
            lastBackupMillis = prefs[Keys.LAST_BACKUP_MILLIS] ?: 0L
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.bizTrackDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun recordAuditResult(timestampMillis: Long, lowStockCount: Int, debtorCount: Int) {
        context.bizTrackDataStore.edit {
            it[Keys.LAST_AUDIT_MILLIS] = timestampMillis
            it[Keys.LAST_LOW_STOCK_COUNT] = lowStockCount
            it[Keys.LAST_DEBTOR_COUNT] = debtorCount
        }
    }

    suspend fun recordBackupTimestamp(timestampMillis: Long) {
        context.bizTrackDataStore.edit { it[Keys.LAST_BACKUP_MILLIS] = timestampMillis }
    }
}
