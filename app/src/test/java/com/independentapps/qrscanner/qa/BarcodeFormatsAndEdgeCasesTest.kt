package com.independentapps.qrscanner.qa

import com.google.mlkit.vision.barcode.common.Barcode
import com.independentapps.qrscanner.core.barcode.MlKitBarcodeMapper
import com.independentapps.qrscanner.domain.model.BarcodeFormatType
import com.independentapps.qrscanner.domain.model.ParsedContent
import com.independentapps.qrscanner.domain.model.WifiSecurityType
import com.independentapps.qrscanner.domain.parser.BarcodeContentParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BarcodeFormatsAndEdgeCasesTest {

    @Test
    fun mapsAll13MlKitFormatsAndUnknownFallback() {
        val mapping = mapOf(
            Barcode.FORMAT_QR_CODE to BarcodeFormatType.QR_CODE,
            Barcode.FORMAT_EAN_13 to BarcodeFormatType.EAN_13,
            Barcode.FORMAT_EAN_8 to BarcodeFormatType.EAN_8,
            Barcode.FORMAT_UPC_A to BarcodeFormatType.UPC_A,
            Barcode.FORMAT_UPC_E to BarcodeFormatType.UPC_E,
            Barcode.FORMAT_CODE_128 to BarcodeFormatType.CODE_128,
            Barcode.FORMAT_CODE_39 to BarcodeFormatType.CODE_39,
            Barcode.FORMAT_CODE_93 to BarcodeFormatType.CODE_93,
            Barcode.FORMAT_ITF to BarcodeFormatType.ITF,
            Barcode.FORMAT_CODABAR to BarcodeFormatType.CODABAR,
            Barcode.FORMAT_DATA_MATRIX to BarcodeFormatType.DATA_MATRIX,
            Barcode.FORMAT_PDF417 to BarcodeFormatType.PDF_417,
            Barcode.FORMAT_AZTEC to BarcodeFormatType.AZTEC,
            Barcode.FORMAT_UNKNOWN to BarcodeFormatType.UNKNOWN
        )
        mapping.forEach { (mlKitConst, expected) ->
            assertEquals(expected, MlKitBarcodeMapper.mapFormat(mlKitConst))
        }
        assertEquals(13, BarcodeFormatType.supportedFormats.size)
    }

    @Test
    fun validatesGs1CheckDigitsForEan13Ean8UpcAAndUpcE() {
        // EAN-13 valid & invalid
        assertEquals(true, BarcodeContentParser.validateGs1Checksum("4006381333931", BarcodeFormatType.EAN_13))
        assertEquals(false, BarcodeContentParser.validateGs1Checksum("4006381333932", BarcodeFormatType.EAN_13))
        assertEquals(false, BarcodeContentParser.validateGs1Checksum("12345", BarcodeFormatType.EAN_13))

        // EAN-8 valid & invalid
        assertEquals(true, BarcodeContentParser.validateGs1Checksum("96385074", BarcodeFormatType.EAN_8))
        assertEquals(false, BarcodeContentParser.validateGs1Checksum("96385075", BarcodeFormatType.EAN_8))

        // UPC-A valid & invalid
        assertEquals(true, BarcodeContentParser.validateGs1Checksum("036000291452", BarcodeFormatType.UPC_A))
        assertEquals(false, BarcodeContentParser.validateGs1Checksum("036000291459", BarcodeFormatType.UPC_A))

        // UPC-E expansion & real GS1 check digit validation
        // 04210005 -> expands to 042100000005 -> check digit 5? Let's verify known valid UPC-E 01234565 -> 012345000065
        val expanded = BarcodeContentParser.expandUpcEToUpcA("01234565")
        assertEquals("012345000065", expanded)
        assertEquals(true, BarcodeContentParser.validateGs1Checksum("01234565", BarcodeFormatType.UPC_E))
        assertEquals(false, BarcodeContentParser.validateGs1Checksum("01234560", BarcodeFormatType.UPC_E))
        assertEquals(false, BarcodeContentParser.validateGs1Checksum("123456", BarcodeFormatType.UPC_E))
    }

    @Test
    fun parsesNonProduct1DAnd2DFormatsSafely() {
        val formats = listOf(
            BarcodeFormatType.CODE_128 to "INV-2026-00981",
            BarcodeFormatType.CODE_39 to "ABC-1234",
            BarcodeFormatType.CODE_93 to "BOX93-77",
            BarcodeFormatType.ITF to "00012345678905",
            BarcodeFormatType.CODABAR to "A123456B",
            BarcodeFormatType.DATA_MATRIX to "DM-LOT-4421",
            BarcodeFormatType.PDF_417 to "BOARDING PASS M1DOE/JANE",
            BarcodeFormatType.AZTEC to "TICKET-AZTEC-991"
        )
        formats.forEach { (format, payload) ->
            val parsed = BarcodeContentParser.parse(payload, format)
            assertTrue("Expected Text for $format", parsed is ParsedContent.Text)
            assertEquals(payload, (parsed as ParsedContent.Text).text)
            assertNull(BarcodeContentParser.validateGs1Checksum(payload, format))
        }
    }

    @Test
    fun handlesEmptyUnicodeEmojiMultilineAndSpecialCharacters() {
        // Empty / whitespace
        val empty = BarcodeContentParser.parse("   ")
        assertTrue(empty is ParsedContent.Text)

        // Unicode & Emoji
        val unicode = "🚀 Café Español · 日本語 · العربية · €100"
        val parsedUnicode = BarcodeContentParser.parse(unicode) as ParsedContent.Text
        assertEquals(unicode, parsedUnicode.text)

        // Multi-line with leading blank lines
        val multiline = "\n\nPrimera línea visible\nSegunda línea\nTercera línea"
        val parsedMulti = BarcodeContentParser.parse(multiline) as ParsedContent.Text
        assertEquals("Primera línea visible", parsedMulti.summary)

        // Special injection-like text remains harmless plain text
        val special = "<script>alert('xss')</script>; DROP TABLE scan_records;--"
        val parsedSpecial = BarcodeContentParser.parse(special)
        assertTrue(parsedSpecial is ParsedContent.Text)
    }

    @Test
    fun parsesFoldedVCardAndRejectsMalformedContactsPhoneEmailGeo() {
        val foldedVCard = """
            BEGIN:VCARD
            VERSION:3.0
            FN:María\, Elena
            ORG:Studio\;Pro;Division
            TEL;VALUE=URI:tel:+34600999888
            ADR:;;Calle Mayor 1
             Piso 3;Madrid;;28001;España
            END:VCARD
        """.trimIndent()
        val contact = BarcodeContentParser.parse(foldedVCard) as ParsedContent.Contact
        assertEquals("María, Elena", contact.name)
        assertEquals("Studio;Pro Division", contact.organization)
        assertEquals("+34600999888", contact.phone)
        assertTrue(contact.address!!.contains("Calle Mayor 1Piso 3"))

        // Malformed payloads degrade safely to Text
        assertTrue(BarcodeContentParser.parse("tel:not-a-phone") is ParsedContent.Text)
        assertTrue(BarcodeContentParser.parse("tel:12") is ParsedContent.Text)
        assertTrue(BarcodeContentParser.parse("mailto:invalid-email") is ParsedContent.Text)
        assertTrue(BarcodeContentParser.parse("MATMSG:TO:bad;SUB:x;;") is ParsedContent.Text)
        assertTrue(BarcodeContentParser.parse("geo:95.0,10.0") is ParsedContent.Text)
        assertTrue(BarcodeContentParser.parse("geo:NaN,10.0") is ParsedContent.Text)
        assertTrue(BarcodeContentParser.parse("BEGIN:VCARD\nEND:VCARD") is ParsedContent.Text)
        assertTrue(BarcodeContentParser.parse("MECARD:;;;") is ParsedContent.Text)

        // Wi-Fi WPA3 SAE & special characters
        val wpa3 = BarcodeContentParser.parse("WIFI:T:SAE;S:Café \"Pro\"\\;5G;P:p@ss\\:word;;") as ParsedContent.Wifi
        assertEquals(WifiSecurityType.WPA, wpa3.securityType)
        assertEquals("Café \"Pro\";5G", wpa3.ssid)
        assertEquals("p@ss:word", wpa3.password)
        assertFalse(wpa3.isHidden)
    }
}
