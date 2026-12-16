package com.independentapps.qrscanner.domain.repository

import com.independentapps.qrscanner.domain.model.AppThemeMode
import com.independentapps.qrscanner.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow

interface UserPreferencesRepository {
    val preferences: Flow<UserPreferences>

    suspend fun setThemeMode(mode: AppThemeMode)
    suspend fun setSaveHistory(enabled: Boolean)
    suspend fun setAutoCopy(enabled: Boolean)
    suspend fun setVibrateOnScan(enabled: Boolean)
    suspend fun setBeepOnScan(enabled: Boolean)
}
