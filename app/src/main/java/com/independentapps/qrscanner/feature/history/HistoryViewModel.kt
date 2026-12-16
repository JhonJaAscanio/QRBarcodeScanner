package com.independentapps.qrscanner.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.independentapps.qrscanner.domain.model.ContentType
import com.independentapps.qrscanner.domain.model.RecordOrigin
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

data class HistoryUiState(
    val query: String = "",
    val selectedContentType: ContentType? = null,
    val selectedOrigin: RecordOrigin? = null,
    val records: List<ScanRecord> = emptyList(),
    val isLoading: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val historyRepository: ScanHistoryRepository
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")
    private val contentTypeFlow = MutableStateFlow<ContentType?>(null)
    private val originFlow = MutableStateFlow<RecordOrigin?>(null)

    private val filterFlow = combine(queryFlow, contentTypeFlow, originFlow) { q, type, origin ->
        Triple(q, type, origin)
    }

    val uiState: StateFlow<HistoryUiState> = filterFlow
        .flatMapLatest { (query, contentType, origin) ->
            historyRepository.observeHistory(
                query = query,
                contentType = contentType,
                origin = origin
            ).combine(filterFlow) { records, (q, t, o) ->
                HistoryUiState(
                    query = q,
                    selectedContentType = t,
                    selectedOrigin = o,
                    records = records,
                    isLoading = false
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HistoryUiState()
        )

    fun updateQuery(query: String) {
        queryFlow.value = query
    }

    fun selectContentType(type: ContentType?) {
        contentTypeFlow.value = if (contentTypeFlow.value == type) null else type
    }

    fun selectOrigin(origin: RecordOrigin?) {
        originFlow.value = if (originFlow.value == origin) null else origin
    }

    fun toggleFavorite(record: ScanRecord) {
        viewModelScope.launch {
            historyRepository.setFavorite(record.id, !record.isFavorite)
        }
    }

    fun deleteRecord(record: ScanRecord) {
        viewModelScope.launch {
            historyRepository.deleteRecord(record.id)
        }
    }

    fun restoreRecord(record: ScanRecord) {
        viewModelScope.launch {
            historyRepository.insertRecord(record.copy(id = 0L))
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            historyRepository.clearHistory()
        }
    }
}
