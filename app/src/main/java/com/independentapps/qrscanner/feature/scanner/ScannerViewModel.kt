package com.independentapps.qrscanner.feature.scanner

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.independentapps.qrscanner.core.barcode.DetectedBarcode
import com.independentapps.qrscanner.core.barcode.GalleryBarcodeScanner
import com.independentapps.qrscanner.core.barcode.GalleryScanResult
import com.independentapps.qrscanner.core.common.FeedbackController
import com.independentapps.qrscanner.core.common.IntentActions
import com.independentapps.qrscanner.core.navigation.ResultSessionStore
import com.independentapps.qrscanner.domain.model.ContentType
import com.independentapps.qrscanner.domain.model.RecordOrigin
import com.independentapps.qrscanner.domain.model.ScanRecord
import com.independentapps.qrscanner.domain.parser.BarcodeContentParser
import com.independentapps.qrscanner.domain.repository.ScanHistoryRepository
import com.independentapps.qrscanner.domain.repository.UserPreferencesRepository
import com.independentapps.qrscanner.domain.scanner.ScanDeduplicator
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ScannerUiState(
    val isPaused: Boolean = false,
    val isTorchEnabled: Boolean = false,
    val hasFlashUnit: Boolean = false,
    val useFrontCamera: Boolean = false,
    val hasFrontCamera: Boolean = false,
    val isAnalyzingGallery: Boolean = false
)

sealed interface ScannerEvent {
    data class OpenSavedResult(val recordId: Long) : ScannerEvent
    data object OpenTransientResult : ScannerEvent
    data class ShowMessage(val message: String) : ScannerEvent
}

@HiltViewModel
class ScannerViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val historyRepository: ScanHistoryRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val galleryBarcodeScanner: GalleryBarcodeScanner,
    private val feedbackController: FeedbackController,
    private val deduplicator: ScanDeduplicator,
    private val resultSessionStore: ResultSessionStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScannerUiState())
    val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<ScannerEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<ScannerEvent> = _events.asSharedFlow()

    fun updateCameraCapabilities(hasFlashUnit: Boolean, hasFrontCamera: Boolean) {
        _uiState.update { state ->
            state.copy(
                hasFlashUnit = hasFlashUnit,
                hasFrontCamera = hasFrontCamera,
                isTorchEnabled = if (hasFlashUnit) state.isTorchEnabled else false
            )
        }
    }

    fun toggleTorch() {
        _uiState.update { state ->
            if (!state.hasFlashUnit) state else state.copy(isTorchEnabled = !state.isTorchEnabled)
        }
    }

    fun toggleCameraLens() {
        _uiState.update { state ->
            if (!state.hasFrontCamera) state else state.copy(
                useFrontCamera = !state.useFrontCamera,
                isTorchEnabled = false
            )
        }
    }

    fun togglePause() {
        _uiState.update { state ->
            val nextPaused = !state.isPaused
            if (!nextPaused) {
                deduplicator.reset()
            }
            state.copy(isPaused = nextPaused)
        }
    }

    fun resumeScanning() {
        deduplicator.reset()
        _uiState.update { it.copy(isPaused = false) }
    }

    fun onLiveBarcodeDetected(detected: DetectedBarcode) {
        if (_uiState.value.isPaused) return
        if (!deduplicator.shouldAccept(detected.rawValue, detected.format)) return

        // Pause immediately while transitioning to the result screen to avoid duplicate reads
        _uiState.update { it.copy(isPaused = true) }
        handleDetectedBarcode(detected)
    }

    fun onGalleryImageSelected(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzingGallery = true) }
            when (val result = galleryBarcodeScanner.scanImageUri(uri)) {
                is GalleryScanResult.Found -> {
                    _uiState.update { it.copy(isAnalyzingGallery = false, isPaused = true) }
                    handleDetectedBarcode(result.barcode)
                }
                GalleryScanResult.NoBarcodeFound -> {
                    _uiState.update { it.copy(isAnalyzingGallery = false) }
                    _events.tryEmit(
                        ScannerEvent.ShowMessage("No se detectó ningún código QR ni de barras en la imagen.")
                    )
                }
                is GalleryScanResult.Error -> {
                    _uiState.update { it.copy(isAnalyzingGallery = false) }
                    _events.tryEmit(ScannerEvent.ShowMessage(result.message))
                }
            }
        }
    }

    private fun handleDetectedBarcode(detected: DetectedBarcode) {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferences.first()
            feedbackController.triggerScanFeedback(
                vibrate = prefs.vibrateOnScan,
                beep = prefs.beepOnScan
            )

            val parsed = BarcodeContentParser.parse(detected.rawValue, detected.format)

            if (prefs.autoCopy) {
                IntentActions.copyToClipboard(
                    context = appContext,
                    label = parsed.contentType.displayName,
                    text = detected.rawValue,
                    isSensitive = parsed.contentType == ContentType.WIFI
                )
            }

            val record = ScanRecord(
                content = detected.rawValue,
                barcodeFormat = detected.format,
                contentType = parsed.contentType,
                timestampMillis = System.currentTimeMillis(),
                origin = RecordOrigin.SCANNED,
                isFavorite = false
            )

            if (prefs.saveHistory) {
                val id = historyRepository.insertRecord(record)
                _events.emit(ScannerEvent.OpenSavedResult(id))
            } else {
                resultSessionStore.putTransient(record)
                _events.emit(ScannerEvent.OpenTransientResult)
            }
        }
    }
}
