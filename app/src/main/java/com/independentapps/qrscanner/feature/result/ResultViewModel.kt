package com.independentapps.qrscanner.feature.result

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.independentapps.qrscanner.core.navigation.ResultSessionStore
import com.independentapps.qrscanner.domain.model.ParsedContent
import com.independentapps.qrscanner.domain.model.ScanRecord
import com.independentapps.qrscanner.domain.parser.BarcodeContentParser
import com.independentapps.qrscanner.domain.repository.ScanHistoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ResultUiState(
    val isLoading: Boolean = true,
    val record: ScanRecord? = null,
    val parsedContent: ParsedContent? = null,
    val isPersisted: Boolean = false,
    val notFound: Boolean = false
)

@HiltViewModel
class ResultViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val historyRepository: ScanHistoryRepository,
    private val resultSessionStore: ResultSessionStore
) : ViewModel() {

    private val recordId: Long = savedStateHandle.get<Long>("recordId") ?: -1L

    private val _uiState = MutableStateFlow(ResultUiState())
    val uiState: StateFlow<ResultUiState> = _uiState.asStateFlow()

    init {
        if (recordId > 0L) {
            viewModelScope.launch {
                historyRepository.observeRecord(recordId).collect { record ->
                    if (record != null) {
                        _uiState.value = ResultUiState(
                            isLoading = false,
                            record = record,
                            parsedContent = BarcodeContentParser.parse(record.content, record.barcodeFormat),
                            isPersisted = true,
                            notFound = false
                        )
                    } else {
                        _uiState.value = ResultUiState(isLoading = false, notFound = true)
                    }
                }
            }
        } else {
            val transient = resultSessionStore.getTransient()
            if (transient != null) {
                _uiState.value = ResultUiState(
                    isLoading = false,
                    record = transient,
                    parsedContent = BarcodeContentParser.parse(transient.content, transient.barcodeFormat),
                    isPersisted = false,
                    notFound = false
                )
            } else {
                _uiState.value = ResultUiState(isLoading = false, notFound = true)
            }
        }
    }

    fun toggleFavorite() {
        val current = _uiState.value.record ?: return
        viewModelScope.launch {
            if (_uiState.value.isPersisted && current.id > 0L) {
                historyRepository.setFavorite(current.id, !current.isFavorite)
            } else {
                // Save transient record when the user explicitly stars it
                val newId = historyRepository.insertRecord(current.copy(isFavorite = true))
                val saved = current.copy(id = newId, isFavorite = true)
                _uiState.update {
                    it.copy(record = saved, isPersisted = true)
                }
            }
        }
    }

    fun deleteRecord(onDeleted: () -> Unit) {
        val current = _uiState.value.record ?: return
        viewModelScope.launch {
            if (_uiState.value.isPersisted && current.id > 0L) {
                historyRepository.deleteRecord(current.id)
            } else {
                resultSessionStore.clear()
            }
            onDeleted()
        }
    }
}
