package com.independentapps.qrscanner.domain.generator

import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

enum class QrErrorCorrection(
    val displayName: String,
    val description: String,
    val zxingLevel: ErrorCorrectionLevel
) {
    LOW("Bajo (L · 7%)", "Código más compacto", ErrorCorrectionLevel.L),
    MEDIUM("Medio (M · 15%)", "Equilibrado (recomendado)", ErrorCorrectionLevel.M),
    QUARTILE("Alto (Q · 25%)", "Mayor resistencia a daños", ErrorCorrectionLevel.Q),
    HIGH("Máximo (H · 30%)", "Máxima tolerancia a errores", ErrorCorrectionLevel.H)
}

data class QrMatrix(
    val width: Int,
    val height: Int,
    val pixels: IntArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is QrMatrix) return false
        return width == other.width && height == other.height && pixels.contentEquals(other.pixels)
    }

    override fun hashCode(): Int {
        var result = width
        result = 31 * result + height
        result = 31 * result + pixels.contentHashCode()
        return result
    }
}

object QrCodeGenerator {

    fun generateMatrix(
        content: String,
        sizePx: Int = 512,
        foregroundArgb: Int = 0xFF0F172A.toInt(),
        backgroundArgb: Int = 0xFFFFFFFF.toInt(),
        errorCorrection: QrErrorCorrection = QrErrorCorrection.MEDIUM,
        marginModules: Int = 2
    ): Result<QrMatrix> = runCatching {
        require(content.isNotBlank()) { "El contenido no puede estar vacío." }
        require(sizePx in 128..2048) { "El tamaño debe estar entre 128 y 2048 píxeles." }

        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.ERROR_CORRECTION to errorCorrection.zxingLevel,
            EncodeHintType.MARGIN to marginModules
        )
        val bitMatrix = QRCodeWriter().encode(
            content,
            BarcodeFormat.QR_CODE,
            sizePx,
            sizePx,
            hints
        )
        val w = bitMatrix.width
        val h = bitMatrix.height
        val pixels = IntArray(w * h)
        for (y in 0 until h) {
            val offset = y * w
            for (x in 0 until w) {
                pixels[offset + x] = if (bitMatrix.get(x, y)) foregroundArgb else backgroundArgb
            }
        }
        QrMatrix(width = w, height = h, pixels = pixels)
    }

    /**
     * Decodes a generated QrMatrix back via ZXing to guarantee the exported QR is readable.
     */
    fun verifyReadable(matrix: QrMatrix, expectedContent: String): Boolean {
        return runCatching {
            val source = RGBLuminanceSource(matrix.width, matrix.height, matrix.pixels)
            val bitmap = BinaryBitmap(HybridBinarizer(source))
            val hints = mapOf(
                DecodeHintType.TRY_HARDER to true,
                DecodeHintType.CHARACTER_SET to "UTF-8",
                DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE)
            )
            val decoded = MultiFormatReader().decode(bitmap, hints)
            decoded.text == expectedContent
        }.getOrDefault(false)
    }
}
