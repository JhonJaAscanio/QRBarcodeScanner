package com.independentapps.qrscanner.qa

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.independentapps.qrscanner.core.common.QrImageExporter
import com.independentapps.qrscanner.domain.generator.QrCodeGenerator
import com.independentapps.qrscanner.domain.generator.QrContrastValidator
import com.independentapps.qrscanner.domain.generator.QrErrorCorrection
import com.independentapps.qrscanner.domain.generator.QrPayloadBuildResult
import com.independentapps.qrscanner.domain.generator.QrPayloadBuilder
import com.independentapps.qrscanner.domain.generator.QrPayloadInput
import com.independentapps.qrscanner.domain.model.WifiSecurityType
import com.independentapps.qrscanner.feature.generator.QrColorPresets
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class QrRoundTripAndStressTest {

    private fun independentDecodeBitmap(bitmap: Bitmap): String {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val source = RGBLuminanceSource(w, h, pixels)
        val binary = BinaryBitmap(HybridBinarizer(source))
        val hints = mapOf(
            DecodeHintType.TRY_HARDER to true,
            DecodeHintType.CHARACTER_SET to "UTF-8",
            DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE)
        )
        return MultiFormatReader().decode(binary, hints).text
    }

    @Test
    fun roundTripsAll7GeneratorTypesThroughPngCompressionAndIndependentDecoder() {
        val exporter = QrImageExporter(ApplicationProvider.getApplicationContext())
        val inputs = listOf(
            QrPayloadInput.Text("Texto Unicode completo: áéíóú ñ 🚀 こんにちは"),
            QrPayloadInput.Url("https://independentapps.example.com/apps/qr-scanner?ref=qa"),
            QrPayloadInput.Wifi("Studio_5G;Lab", "Sup3r:Secr3t\\Key", WifiSecurityType.WPA, isHidden = true),
            QrPayloadInput.Contact("Elena Ruiz", "+34611223344", "elena@studio.example", "Independent Apps"),
            QrPayloadInput.Phone("+1-800-555-0199"),
            QrPayloadInput.Email("qa@studio.example", "Informe RC 1.0", "Prueba completa UTF-8"),
            QrPayloadInput.Sms("+34699001122", "Código verificado 2026")
        )

        for (input in inputs) {
            val built = QrPayloadBuilder.build(input)
            assertTrue("Expected valid payload for $input", built is QrPayloadBuildResult.Success)
            val payload = (built as QrPayloadBuildResult.Success).payload

            val matrix = QrCodeGenerator.generateMatrix(
                content = payload,
                sizePx = 512,
                errorCorrection = QrErrorCorrection.MEDIUM
            ).getOrThrow()

            val bitmap = exporter.toBitmap(matrix)
            val pngOut = ByteArrayOutputStream()
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, pngOut))

            val decodedBitmap = BitmapFactory.decodeByteArray(pngOut.toByteArray(), 0, pngOut.size())
            assertNotNull(decodedBitmap)
            assertEquals(payload, independentDecodeBitmap(decodedBitmap))
        }
    }

    @Test
    fun roundTripsLongTextAndMinimumDimensionsAndRejectsExcessiveLength() {
        val longText = "QR-STRESS-2026-".repeat(60) // 900 chars
        val matrix = QrCodeGenerator.generateMatrix(
            content = longText,
            sizePx = 512,
            errorCorrection = QrErrorCorrection.LOW
        ).getOrThrow()
        assertTrue(QrCodeGenerator.verifyReadable(matrix, longText))

        // Minimum allowed dimension (128px) for short content
        val smallMatrix = QrCodeGenerator.generateMatrix(
            content = "https://ex.co",
            sizePx = 128,
            errorCorrection = QrErrorCorrection.MEDIUM
        ).getOrThrow()
        assertTrue(QrCodeGenerator.verifyReadable(smallMatrix, "https://ex.co"))

        // Out-of-bounds dimensions rejected
        assertTrue(QrCodeGenerator.generateMatrix("test", sizePx = 127).isFailure)
        assertTrue(QrCodeGenerator.generateMatrix("test", sizePx = 2049).isFailure)

        // Over-max payload rejected
        val tooLong = "A".repeat(2950)
        assertTrue(QrPayloadBuilder.build(QrPayloadInput.Text(tooLong)) is QrPayloadBuildResult.Invalid)
    }

    @Test
    fun verifiesCustomColorPresetsAndContrastGuardrails() {
        val payload = "https://example.com/custom-colors"
        val lightBackgrounds = QrColorPresets.backgroundPresets.filter {
            QrContrastValidator.relativeLuminance(it.argb) > 0.5
        }
        for (fg in QrColorPresets.foregroundPresets) {
            for (bg in lightBackgrounds) {
                val contrast = QrContrastValidator.evaluate(fg.argb, bg.argb)
                assertTrue("Expected high contrast for ${fg.name} on ${bg.name}", contrast.isReadable)
                assertFalse(contrast.isInverted)
                val matrix = QrCodeGenerator.generateMatrix(
                    content = payload,
                    sizePx = 320,
                    foregroundArgb = fg.argb,
                    backgroundArgb = bg.argb
                ).getOrThrow()
                assertTrue(
                    "QR with ${fg.name} on ${bg.name} should decode cleanly",
                    QrCodeGenerator.verifyReadable(matrix, payload)
                )
            }
        }

        // Dark-on-dark fails contrast guardrail
        val darkOnDark = QrContrastValidator.evaluate(0xFF0F172A.toInt(), 0xFF1E293B.toInt())
        assertFalse(darkOnDark.isReadable)
        assertNotNull(darkOnDark.warningMessage)
    }

    @Test
    fun exporterWritesCleanPngToSharedCacheAndCleansStaleFiles() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val shareDir = java.io.File(context.cacheDir, "shared_qr").apply { mkdirs() }
        val staleFile = java.io.File(shareDir, "old_qr.png").apply { writeBytes(byteArrayOf(1, 2, 3)) }

        val exporter = QrImageExporter(context)
        val matrix = QrCodeGenerator.generateMatrix("share-test-payload", sizePx = 256).getOrThrow()
        val bitmap = exporter.toBitmap(matrix)

        // Note: On Windows JVM, AndroidX FileProvider checks '/' separators against Windows '\' paths,
        // so we assert cache cleanup + valid PNG generation here and full FileProvider URI in androidTest.
        exporter.createShareImageIntent(bitmap)

        assertFalse("Stale cached QR image should be cleaned up", staleFile.exists())
        val createdFiles = shareDir.listFiles()?.filter { it.extension == "png" }.orEmpty()
        assertEquals(1, createdFiles.size)
        val decoded = BitmapFactory.decodeFile(createdFiles.first().absolutePath)
        assertNotNull(decoded)
        assertEquals("share-test-payload", independentDecodeBitmap(decoded))
    }
}
