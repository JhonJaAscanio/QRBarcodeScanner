package com.independentapps.qrscanner.feature.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.independentapps.qrscanner.domain.model.ScanRecord
import com.independentapps.qrscanner.domain.repository.ScanHistoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FavoritesUiState(
    val query: String = "",
    val favorites: List<ScanRecord> = emptyList(),
    val isLoading: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val historyRepository: ScanHistoryRepository
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")

    val uiState: StateFlow<FavoritesUiState> = queryFlow
        .flatMapLatest { query ->
            historyRepository.observeFavorites(query).combine(queryFlow) { list, q ->
                FavoritesUiState(
                    query = q,
                    favorites = list,
                    isLoading = false
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = FavoritesUiState()
        )

    fun updateQuery(query: String) {
        queryFlow.value = query
    }

    fun removeFavorite(record: ScanRecord) {
        viewModelScope.launch {
            historyRepository.setFavorite(record.id, false)
        }
    }
}
