package com.independentapps.qrscanner.core.camera

import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.independentapps.qrscanner.core.barcode.DetectedBarcode
import com.independentapps.qrscanner.core.barcode.MlKitBarcodeMapper
import java.util.concurrent.atomic.AtomicBoolean

class BarcodeImageAnalyzer(
    private val isPausedProvider: () -> Boolean,
    private val onBarcodeDetected: (DetectedBarcode) -> Unit
) : ImageAnalysis.Analyzer {

    private val scanner: BarcodeScanner =
        BarcodeScanning.getClient(MlKitBarcodeMapper.createScannerOptions())

    private val isProcessing = AtomicBoolean(false)
    private val isClosed = AtomicBoolean(false)

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        if (isClosed.get() || isPausedProvider()) {
            imageProxy.close()
            return
        }

        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }

        if (!isProcessing.compareAndSet(false, true)) {
            imageProxy.close()
            return
        }

        val inputImage = InputImage.fromMediaImage(
            mediaImage,
            imageProxy.imageInfo.rotationDegrees
        )

        scanner.process(inputImage)
            .addOnSuccessListener { barcodes ->
                if (!isClosed.get() && !isPausedProvider()) {
                    val detected = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }
                    val rawValue = detected?.rawValue
                    if (detected != null && !rawValue.isNullOrBlank()) {
                        onBarcodeDetected(
                            DetectedBarcode(
                                rawValue = rawValue,
                                format = MlKitBarcodeMapper.mapFormat(detected.format)
                            )
                        )
                    }
                }
            }
            .addOnFailureListener {
                // Intentionally silent to avoid leaking frame/payload details to Logcat.
            }
            .addOnCompleteListener {
                isProcessing.set(false)
                imageProxy.close()
            }
    }

    fun close() {
        if (isClosed.compareAndSet(false, true)) {
            scanner.close()
        }
    }
}
