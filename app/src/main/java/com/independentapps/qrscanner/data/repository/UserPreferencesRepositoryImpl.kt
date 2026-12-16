package com.independentapps.qrscanner.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.independentapps.qrscanner.domain.model.AppThemeMode
import com.independentapps.qrscanner.domain.model.UserPreferences
import com.independentapps.qrscanner.domain.repository.UserPreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "qr_scanner_preferences"
)

@Singleton
class UserPreferencesRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : UserPreferencesRepository {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SAVE_HISTORY = booleanPreferencesKey("save_history")
        val AUTO_COPY = booleanPreferencesKey("auto_copy")
        val VIBRATE_ON_SCAN = booleanPreferencesKey("vibrate_on_scan")
        val BEEP_ON_SCAN = booleanPreferencesKey("beep_on_scan")
    }

    override val preferences: Flow<UserPreferences> = context.userPreferencesDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            UserPreferences(
                themeMode = AppThemeMode.fromStorageName(prefs[Keys.THEME_MODE]),
                saveHistory = prefs[Keys.SAVE_HISTORY] ?: true,
                autoCopy = prefs[Keys.AUTO_COPY] ?: false,
                vibrateOnScan = prefs[Keys.VIBRATE_ON_SCAN] ?: true,
                beepOnScan = prefs[Keys.BEEP_ON_SCAN] ?: false
            )
        }

    override suspend fun setThemeMode(mode: AppThemeMode) {
        context.userPreferencesDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    override suspend fun setSaveHistory(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.SAVE_HISTORY] = enabled }
    }

    override suspend fun setAutoCopy(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.AUTO_COPY] = enabled }
    }

    override suspend fun setVibrateOnScan(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.VIBRATE_ON_SCAN] = enabled }
    }

    override suspend fun setBeepOnScan(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.BEEP_ON_SCAN] = enabled }
    }
}
