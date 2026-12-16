package com.independentapps.qrscanner.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.independentapps.qrscanner.domain.model.AppThemeMode
import com.independentapps.qrscanner.domain.model.UserPreferences
import com.independentapps.qrscanner.domain.repository.ScanHistoryRepository
import com.independentapps.qrscanner.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val historyRepository: ScanHistoryRepository
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences()
        )

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setSaveHistory(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setSaveHistory(enabled) }
    }

    fun setAutoCopy(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoCopy(enabled) }
    }

    fun setVibrateOnScan(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setVibrateOnScan(enabled) }
    }

    fun setBeepOnScan(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setBeepOnScan(enabled) }
    }

    fun clearAllHistory() {
        viewModelScope.launch { historyRepository.clearHistory() }
    }
}
