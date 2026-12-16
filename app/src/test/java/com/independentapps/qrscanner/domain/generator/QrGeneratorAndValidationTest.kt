package com.independentapps.qrscanner.domain.generator

import com.independentapps.qrscanner.domain.model.ParsedContent
import com.independentapps.qrscanner.domain.model.WifiSecurityType
import com.independentapps.qrscanner.domain.parser.BarcodeContentParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QrGeneratorAndValidationTest {

    @Test
    fun buildsValidPayloadsAndRoundTripsThroughParser() {
        // Wi-Fi
        val wifiBuild = QrPayloadBuilder.build(
            QrPayloadInput.Wifi("Oficina;Central", "Sec:ret\\1", WifiSecurityType.WPA, isHidden = true)
        )
        assertTrue(wifiBuild is QrPayloadBuildResult.Success)
        val parsedWifi = BarcodeContentParser.parse((wifiBuild as QrPayloadBuildResult.Success).payload) as ParsedContent.Wifi
        assertEquals("Oficina;Central", parsedWifi.ssid)
        assertEquals("Sec:ret\\1", parsedWifi.password)
        assertEquals(WifiSecurityType.WPA, parsedWifi.securityType)
        assertTrue(parsedWifi.isHidden)

        // Contact
        val contactBuild = QrPayloadBuilder.build(
            QrPayloadInput.Contact("Ana Torres", "+34600000111", "ana@studio.io", "Studio")
        )
        assertTrue(contactBuild is QrPayloadBuildResult.Success)
        val parsedContact = BarcodeContentParser.parse((contactBuild as QrPayloadBuildResult.Success).payload) as ParsedContent.Contact
        assertEquals("Ana Torres", parsedContact.name)
        assertEquals("+34600000111", parsedContact.phone)
        assertEquals("ana@studio.io", parsedContact.email)
        assertEquals("Studio", parsedContact.organization)

        // Email
        val emailBuild = QrPayloadBuilder.build(
            QrPayloadInput.Email("hola@studio.io", "Asunto prueba", "Cuerpo del mensaje")
        )
        assertTrue(emailBuild is QrPayloadBuildResult.Success)
        val parsedEmail = BarcodeContentParser.parse((emailBuild as QrPayloadBuildResult.Success).payload) as ParsedContent.Email
        assertEquals("hola@studio.io", parsedEmail.address)
        assertEquals("Asunto prueba", parsedEmail.subject)
        assertEquals("Cuerpo del mensaje", parsedEmail.body)

        // SMS
        val smsBuild = QrPayloadBuilder.build(QrPayloadInput.Sms("+34699887766", "Hola!"))
        assertTrue(smsBuild is QrPayloadBuildResult.Success)
        val parsedSms = BarcodeContentParser.parse((smsBuild as QrPayloadBuildResult.Success).payload) as ParsedContent.Sms
        assertEquals("+34699887766", parsedSms.number)
        assertEquals("Hola!", parsedSms.message)
    }

    @Test
    fun rejectsInvalidInputsWithHelpfulErrors() {
        assertTrue(QrPayloadBuilder.build(QrPayloadInput.Text("   ")) is QrPayloadBuildResult.Invalid)
        assertTrue(QrPayloadBuilder.build(QrPayloadInput.Url("javascript:evil()")) is QrPayloadBuildResult.Invalid)
        assertTrue(QrPayloadBuilder.build(QrPayloadInput.Url("sin dominio")) is QrPayloadBuildResult.Invalid)
        assertTrue(QrPayloadBuilder.build(QrPayloadInput.Wifi("", "pass", WifiSecurityType.WPA)) is QrPayloadBuildResult.Invalid)
        assertTrue(QrPayloadBuilder.build(QrPayloadInput.Wifi("Net", "", WifiSecurityType.WPA)) is QrPayloadBuildResult.Invalid)
        assertTrue(QrPayloadBuilder.build(QrPayloadInput.Email("not-an-email")) is QrPayloadBuildResult.Invalid)
        assertTrue(QrPayloadBuilder.build(QrPayloadInput.Phone("12")) is QrPayloadBuildResult.Invalid)
    }

    @Test
    fun contrastValidatorDetectsHighLowAndInvertedContrast() {
        val high = QrContrastValidator.evaluate(0xFF0F172A.toInt(), 0xFFFFFFFF.toInt())
        assertTrue(high.isReadable)
        assertFalse(high.isInverted)
        assertNull(high.warningMessage)

        val low = QrContrastValidator.evaluate(0xFFCCCCCC.toInt(), 0xFFFFFFFF.toInt())
        assertFalse(low.isReadable)
        assertNotNull(low.warningMessage)

        val inverted = QrContrastValidator.evaluate(0xFFFFFFFF.toInt(), 0xFF0F172A.toInt())
        assertTrue(inverted.isReadable)
        assertTrue(inverted.isInverted)
        assertNotNull(inverted.warningMessage)
    }

    @Test
    fun generatedQrCodesCanBeDecodedBackAcrossAllErrorCorrectionLevels() {
        val samplePayloads = listOf(
            "https://independentapps.example.com/product/qr-scanner",
            "WIFI:T:WPA;S:MiRedLocal;P:ClaveSegura2026;;",
            "Texto con acentos: áéíóú ñ €"
        )

        for (payload in samplePayloads) {
            for (level in QrErrorCorrection.entries) {
                val matrix = QrCodeGenerator.generateMatrix(
                    content = payload,
                    sizePx = 400,
                    foregroundArgb = 0xFF0F172A.toInt(),
                    backgroundArgb = 0xFFFFFFFF.toInt(),
                    errorCorrection = level
                ).getOrThrow()

                assertEquals(400, matrix.width)
                assertEquals(400, matrix.height)
                assertTrue(
                    "Generated QR should decode back for level=$level payload=$payload",
                    QrCodeGenerator.verifyReadable(matrix, payload)
                )
            }
        }
    }

    @Test
    fun failsGracefullyOnBlankContentOrInvalidDimensions() {
        assertTrue(QrCodeGenerator.generateMatrix("", sizePx = 512).isFailure)
        assertTrue(QrCodeGenerator.generateMatrix("hello", sizePx = 32).isFailure)
    }
}
