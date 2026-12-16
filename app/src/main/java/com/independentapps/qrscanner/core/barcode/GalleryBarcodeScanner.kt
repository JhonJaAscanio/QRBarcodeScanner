package com.independentapps.qrscanner.core.barcode

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.independentapps.qrscanner.domain.model.BarcodeFormatType
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class DetectedBarcode(
    val rawValue: String,
    val format: BarcodeFormatType
)

sealed interface GalleryScanResult {
    data class Found(val barcode: DetectedBarcode) : GalleryScanResult
    data object NoBarcodeFound : GalleryScanResult
    data class Error(val message: String) : GalleryScanResult
}

@Singleton
class GalleryBarcodeScanner @Inject constructor(
    @ApplicationContext private val context: Context
) {
    suspend fun scanImageUri(uri: Uri): GalleryScanResult = withContext(Dispatchers.IO) {
        val scanner = BarcodeScanning.getClient(MlKitBarcodeMapper.createScannerOptions())
        try {
            val image = InputImage.fromFilePath(context, uri)
            val barcodes = scanner.process(image).await()
            val match = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }
            if (match != null && !match.rawValue.isNullOrBlank()) {
                GalleryScanResult.Found(
                    DetectedBarcode(
                        rawValue = match.rawValue.orEmpty(),
                        format = MlKitBarcodeMapper.mapFormat(match.format)
                    )
                )
            } else {
                GalleryScanResult.NoBarcodeFound
            }
        } catch (_: OutOfMemoryError) {
            GalleryScanResult.Error("La imagen seleccionada es demasiado grande para analizarla.")
        } catch (_: Throwable) {
            GalleryScanResult.Error("No se pudo analizar la imagen seleccionada.")
        } finally {
            scanner.close()
        }
    }
}
