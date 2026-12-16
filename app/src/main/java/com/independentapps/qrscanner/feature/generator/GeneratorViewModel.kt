package com.independentapps.qrscanner.feature.generator

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.independentapps.qrscanner.core.common.IntentActions
import com.independentapps.qrscanner.core.common.QrImageExporter
import com.independentapps.qrscanner.domain.generator.ContrastAssessment
import com.independentapps.qrscanner.domain.generator.QrCodeGenerator
import com.independentapps.qrscanner.domain.generator.QrContrastValidator
import com.independentapps.qrscanner.domain.generator.QrErrorCorrection
import com.independentapps.qrscanner.domain.generator.QrGeneratorType
import com.independentapps.qrscanner.domain.generator.QrMatrix
import com.independentapps.qrscanner.domain.generator.QrPayloadBuildResult
import com.independentapps.qrscanner.domain.generator.QrPayloadBuilder
import com.independentapps.qrscanner.domain.generator.QrPayloadInput
import com.independentapps.qrscanner.domain.model.BarcodeFormatType
import com.independentapps.qrscanner.domain.model.ContentType
import com.independentapps.qrscanner.domain.model.RecordOrigin
import com.independentapps.qrscanner.domain.model.ScanRecord
import com.independentapps.qrscanner.domain.model.WifiSecurityType
import com.independentapps.qrscanner.domain.parser.BarcodeContentParser
import com.independentapps.qrscanner.domain.repository.ScanHistoryRepository
import com.independentapps.qrscanner.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class ColorPreset(
    val name: String,
    val argb: Int
)

object QrColorPresets {
    val foregroundPresets = listOf(
        ColorPreset("Grafito", 0xFF0F172A.toInt()),
        ColorPreset("Negro", 0xFF000000.toInt()),
        ColorPreset("Verde azulado", 0xFF0F766E.toInt()),
        ColorPreset("Azul marino", 0xFF1E3A8A.toInt()),
        ColorPreset("Índigo", 0xFF312E81.toInt()),
        ColorPreset("Burdeos", 0xFF881337.toInt())
    )

    val backgroundPresets = listOf(
        ColorPreset("Blanco", 0xFFFFFFFF.toInt()),
        ColorPreset("Marfil", 0xFFF8FAFC.toInt()),
        ColorPreset("Menta suave", 0xFFF0FDFA.toInt()),
        ColorPreset("Cielo suave", 0xFFF0F9FF.toInt()),
        ColorPreset("Arena", 0xFFFFFBEB.toInt()),
        ColorPreset("Oscuro", 0xFF0F172A.toInt())
    )

    val sizeOptions = listOf(512, 1024, 1536)
}

data class GeneratorUiState(
    val selectedType: QrGeneratorType = QrGeneratorType.TEXT,
    // Input fields
    val textInput: String = "",
    val urlInput: String = "",
    val wifiSsid: String = "",
    val wifiPassword: String = "",
    val wifiSecurity: WifiSecurityType = WifiSecurityType.WPA,
    val wifiHidden: Boolean = false,
    val contactName: String = "",
    val contactPhone: String = "",
    val contactEmail: String = "",
    val contactOrg: String = "",
    val phoneInput: String = "",
    val emailAddress: String = "",
    val emailSubject: String = "",
    val emailBody: String = "",
    val smsNumber: String = "",
    val smsMessage: String = "",
    // Customization
    val foregroundArgb: Int = QrColorPresets.foregroundPresets.first().argb,
    val backgroundArgb: Int = QrColorPresets.backgroundPresets.first().argb,
    val exportSizePx: Int = 1024,
    val errorCorrection: QrErrorCorrection = QrErrorCorrection.MEDIUM,
    // Preview & validation
    val generatedPayload: String? = null,
    val previewBitmap: Bitmap? = null,
    val isPreviewVerifiedReadable: Boolean = false,
    val validationMessage: String? = null,
    val contrastAssessment: ContrastAssessment = QrContrastValidator.evaluate(
        QrColorPresets.foregroundPresets.first().argb,
        QrColorPresets.backgroundPresets.first().argb
    ),
    val isExporting: Boolean = false
)

sealed interface GeneratorEvent {
    data class ShowMessage(val message: String) : GeneratorEvent
    data class LaunchShareIntent(val intent: Intent) : GeneratorEvent
}

@HiltViewModel
class GeneratorViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val historyRepository: ScanHistoryRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val imageExporter: QrImageExporter
) : ViewModel() {

    private val _uiState = MutableStateFlow(GeneratorUiState())
    val uiState: StateFlow<GeneratorUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<GeneratorEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<GeneratorEvent> = _events.asSharedFlow()

    private var previewJob: Job? = null
    private var lastMatrix: QrMatrix? = null

    fun selectType(type: QrGeneratorType) {
        _uiState.update { it.copy(selectedType = type) }
        regeneratePreview()
    }

    fun updateTextInput(value: String) = updateAndRegenerate { it.copy(textInput = value) }
    fun updateUrlInput(value: String) = updateAndRegenerate { it.copy(urlInput = value) }
    fun updateWifiSsid(value: String) = updateAndRegenerate { it.copy(wifiSsid = value) }
    fun updateWifiPassword(value: String) = updateAndRegenerate { it.copy(wifiPassword = value) }
    fun updateWifiSecurity(value: WifiSecurityType) = updateAndRegenerate { it.copy(wifiSecurity = value) }
    fun updateWifiHidden(value: Boolean) = updateAndRegenerate { it.copy(wifiHidden = value) }
    fun updateContactName(value: String) = updateAndRegenerate { it.copy(contactName = value) }
    fun updateContactPhone(value: String) = updateAndRegenerate { it.copy(contactPhone = value) }
    fun updateContactEmail(value: String) = updateAndRegenerate { it.copy(contactEmail = value) }
    fun updateContactOrg(value: String) = updateAndRegenerate { it.copy(contactOrg = value) }
    fun updatePhoneInput(value: String) = updateAndRegenerate { it.copy(phoneInput = value) }
    fun updateEmailAddress(value: String) = updateAndRegenerate { it.copy(emailAddress = value) }
    fun updateEmailSubject(value: String) = updateAndRegenerate { it.copy(emailSubject = value) }
    fun updateEmailBody(value: String) = updateAndRegenerate { it.copy(emailBody = value) }
    fun updateSmsNumber(value: String) = updateAndRegenerate { it.copy(smsNumber = value) }
    fun updateSmsMessage(value: String) = updateAndRegenerate { it.copy(smsMessage = value) }

    fun selectForegroundColor(argb: Int) {
        _uiState.update { state ->
            state.copy(
                foregroundArgb = argb,
                contrastAssessment = QrContrastValidator.evaluate(argb, state.backgroundArgb)
            )
        }
        regeneratePreview()
    }

    fun selectBackgroundColor(argb: Int) {
        _uiState.update { state ->
            state.copy(
                backgroundArgb = argb,
                contrastAssessment = QrContrastValidator.evaluate(state.foregroundArgb, argb)
            )
        }
        regeneratePreview()
    }

    fun selectExportSize(sizePx: Int) {
        _uiState.update { it.copy(exportSizePx = sizePx) }
    }

    fun selectErrorCorrection(level: QrErrorCorrection) {
        _uiState.update { it.copy(errorCorrection = level) }
        regeneratePreview()
    }

    fun saveQrToGallery() {
        val state = _uiState.value
        val payload = state.generatedPayload ?: run {
            _events.tryEmit(GeneratorEvent.ShowMessage(state.validationMessage ?: "Completa los campos para generar el QR."))
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            val result = withContext(Dispatchers.Default) {
                val matrix = QrCodeGenerator.generateMatrix(
                    content = payload,
                    sizePx = state.exportSizePx,
                    foregroundArgb = state.foregroundArgb,
                    backgroundArgb = state.backgroundArgb,
                    errorCorrection = state.errorCorrection
                ).getOrThrow()
                val readable = QrCodeGenerator.verifyReadable(matrix, payload)
                Pair(matrix, readable)
            }

            val (matrix, readable) = result
            if (!readable) {
                _uiState.update { it.copy(isExporting = false) }
                _events.emit(
                    GeneratorEvent.ShowMessage(
                        "No se pudo verificar la legibilidad del QR con estos colores. Aumenta el contraste antes de guardarlo."
                    )
                )
                return@launch
            }

            val bitmap = imageExporter.toBitmap(matrix)
            val saveResult = imageExporter.savePngToGallery(bitmap)
            if (saveResult.isSuccess) {
                persistGeneratedRecordIfAllowed(payload)
                _events.emit(GeneratorEvent.ShowMessage("Código QR guardado en PNG (${state.exportSizePx}x${state.exportSizePx})."))
            } else {
                _events.emit(GeneratorEvent.ShowMessage("Error al guardar la imagen PNG."))
            }
            _uiState.update { it.copy(isExporting = false) }
        }
    }

    fun shareQrImage() {
        val state = _uiState.value
        val payload = state.generatedPayload ?: run {
            _events.tryEmit(GeneratorEvent.ShowMessage(state.validationMessage ?: "Genera un QR antes de compartir."))
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            val matrix = withContext(Dispatchers.Default) {
                QrCodeGenerator.generateMatrix(
                    content = payload,
                    sizePx = state.exportSizePx,
                    foregroundArgb = state.foregroundArgb,
                    backgroundArgb = state.backgroundArgb,
                    errorCorrection = state.errorCorrection
                ).getOrNull()
            }
            if (matrix == null) {
                _uiState.update { it.copy(isExporting = false) }
                _events.emit(GeneratorEvent.ShowMessage("No se pudo generar la imagen para compartir."))
                return@launch
            }

            val bitmap = imageExporter.toBitmap(matrix)
            val intentResult = imageExporter.createShareImageIntent(bitmap)
            _uiState.update { it.copy(isExporting = false) }
            intentResult.onSuccess { intent ->
                persistGeneratedRecordIfAllowed(payload)
                _events.emit(GeneratorEvent.LaunchShareIntent(intent))
            }.onFailure {
                _events.emit(GeneratorEvent.ShowMessage("No se pudo preparar la imagen para compartir."))
            }
        }
    }

    fun copyPayload() {
        val state = _uiState.value
        val payload = state.generatedPayload ?: return
        IntentActions.copyToClipboard(
            context = appContext,
            label = "Código QR",
            text = payload,
            isSensitive = state.selectedType == QrGeneratorType.WIFI
        )
        _events.tryEmit(GeneratorEvent.ShowMessage("Contenido copiado al portapapeles"))
    }

    private suspend fun persistGeneratedRecordIfAllowed(payload: String) {
        val prefs = preferencesRepository.preferences.first()
        if (!prefs.saveHistory) return
        val parsed = BarcodeContentParser.parse(payload, BarcodeFormatType.QR_CODE)
        historyRepository.insertRecord(
            ScanRecord(
                content = payload,
                barcodeFormat = BarcodeFormatType.QR_CODE,
                contentType = parsed.contentType,
                timestampMillis = System.currentTimeMillis(),
                origin = RecordOrigin.GENERATED,
                isFavorite = false
            )
        )
    }

    private fun updateAndRegenerate(transform: (GeneratorUiState) -> GeneratorUiState) {
        _uiState.update(transform)
        regeneratePreview()
    }

    private fun regeneratePreview() {
        previewJob?.cancel()
        val state = _uiState.value
        val buildResult = QrPayloadBuilder.build(state.toPayloadInput())

        when (buildResult) {
            is QrPayloadBuildResult.Invalid -> {
                lastMatrix = null
                _uiState.update {
                    it.copy(
                        generatedPayload = null,
                        previewBitmap = null,
                        isPreviewVerifiedReadable = false,
                        validationMessage = buildResult.reason
                    )
                }
            }

            is QrPayloadBuildResult.Success -> {
                val payload = buildResult.payload
                previewJob = viewModelScope.launch {
                    delay(100L)
                    val generated = withContext(Dispatchers.Default) {
                        val matrix = QrCodeGenerator.generateMatrix(
                            content = payload,
                            sizePx = 512,
                            foregroundArgb = state.foregroundArgb,
                            backgroundArgb = state.backgroundArgb,
                            errorCorrection = state.errorCorrection
                        ).getOrNull() ?: return@withContext null
                        val readable = QrCodeGenerator.verifyReadable(matrix, payload)
                        Triple(matrix, imageExporter.toBitmap(matrix), readable)
                    }

                    if (generated != null) {
                        lastMatrix = generated.first
                        _uiState.update {
                            it.copy(
                                generatedPayload = payload,
                                previewBitmap = generated.second,
                                isPreviewVerifiedReadable = generated.third,
                                validationMessage = null
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                generatedPayload = null,
                                previewBitmap = null,
                                isPreviewVerifiedReadable = false,
                                validationMessage = "No se pudo codificar el contenido en QR."
                            )
                        }
                    }
                }
            }
        }
    }

    private fun GeneratorUiState.toPayloadInput(): QrPayloadInput = when (selectedType) {
        QrGeneratorType.TEXT -> QrPayloadInput.Text(textInput)
        QrGeneratorType.URL -> QrPayloadInput.Url(urlInput)
        QrGeneratorType.WIFI -> QrPayloadInput.Wifi(wifiSsid, wifiPassword, wifiSecurity, wifiHidden)
        QrGeneratorType.CONTACT -> QrPayloadInput.Contact(contactName, contactPhone, contactEmail, contactOrg)
        QrGeneratorType.PHONE -> QrPayloadInput.Phone(phoneInput)
        QrGeneratorType.EMAIL -> QrPayloadInput.Email(emailAddress, emailSubject, emailBody)
        QrGeneratorType.SMS -> QrPayloadInput.Sms(smsNumber, smsMessage)
    }
}
