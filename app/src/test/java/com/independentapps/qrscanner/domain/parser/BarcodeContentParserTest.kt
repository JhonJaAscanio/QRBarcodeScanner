package com.independentapps.qrscanner.domain.parser

import com.independentapps.qrscanner.domain.model.BarcodeFormatType
import com.independentapps.qrscanner.domain.model.ContentType
import com.independentapps.qrscanner.domain.model.ParsedContent
import com.independentapps.qrscanner.domain.model.UrlSafetyLevel
import com.independentapps.qrscanner.domain.model.WifiSecurityType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BarcodeContentParserTest {

    @Test
    fun parsesHttpsUrlAsSafe() {
        val result = BarcodeContentParser.parse("https://developer.android.com/jetpack")
        assertTrue(result is ParsedContent.Url)
        val url = result as ParsedContent.Url
        assertEquals(ContentType.URL, url.contentType)
        assertEquals("developer.android.com", url.host)
        assertEquals(UrlSafetyLevel.SAFE, url.safetyReport.level)
        assertFalse(url.safetyReport.requiresConfirmation)
    }

    @Test
    fun parsesDomainWithoutSchemeAndNormalizesToHttps() {
        val result = BarcodeContentParser.parse("www.example.org/products")
        assertTrue(result is ParsedContent.Url)
        val url = result as ParsedContent.Url
        assertEquals("https://www.example.org/products", url.normalizedUrl)
        assertEquals("www.example.org", url.host)
    }

    @Test
    fun flagsDangerousJavascriptUrlScheme() {
        val result = BarcodeContentParser.parse("javascript:alert(1)")
        assertTrue(result is ParsedContent.Url)
        val url = result as ParsedContent.Url
        assertEquals(UrlSafetyLevel.DANGEROUS, url.safetyReport.level)
        assertTrue(url.safetyReport.warnings.isNotEmpty())
    }

    @Test
    fun parsesWifiWithEscapedCharactersAndHiddenFlag() {
        val raw = """WIFI:T:WPA;S:Mi\;Red\:Casa;P:Pass\\123\;!;H:true;;"""
        val result = BarcodeContentParser.parse(raw)
        assertTrue(result is ParsedContent.Wifi)
        val wifi = result as ParsedContent.Wifi
        assertEquals("Mi;Red:Casa", wifi.ssid)
        assertEquals("Pass\\123;!", wifi.password)
        assertEquals(WifiSecurityType.WPA, wifi.securityType)
        assertTrue(wifi.isHidden)
    }

    @Test
    fun parsesOpenWifiWithoutPassword() {
        val result = BarcodeContentParser.parse("WIFI:T:nopass;S:CafePublico;;")
        assertTrue(result is ParsedContent.Wifi)
        val wifi = result as ParsedContent.Wifi
        assertEquals("CafePublico", wifi.ssid)
        assertNull(wifi.password)
        assertEquals(WifiSecurityType.NOPASS, wifi.securityType)
        assertFalse(wifi.isHidden)
    }

    @Test
    fun parsesVCardContact() {
        val vcard = """
            BEGIN:VCARD
            VERSION:3.0
            FN:Laura Gómez
            ORG:Independent Apps Studio
            TITLE:Product Lead
            TEL;TYPE=CELL:+34600112233
            EMAIL:laura@example.com
            URL:https://example.com
            END:VCARD
        """.trimIndent()

        val result = BarcodeContentParser.parse(vcard)
        assertTrue(result is ParsedContent.Contact)
        val contact = result as ParsedContent.Contact
        assertEquals("Laura Gómez", contact.name)
        assertEquals("Independent Apps Studio", contact.organization)
        assertEquals("Product Lead", contact.title)
        assertEquals("+34600112233", contact.phone)
        assertEquals("laura@example.com", contact.email)
        assertEquals("https://example.com", contact.website)
    }

    @Test
    fun parsesMeCardContact() {
        val mecard = "MECARD:N:Pérez,Carlos;TEL:+525512345678;EMAIL:carlos@example.com;ORG:Studio;;"
        val result = BarcodeContentParser.parse(mecard)
        assertTrue(result is ParsedContent.Contact)
        val contact = result as ParsedContent.Contact
        assertEquals("Carlos Pérez", contact.name)
        assertEquals("+525512345678", contact.phone)
        assertEquals("carlos@example.com", contact.email)
        assertEquals("Studio", contact.organization)
    }

    @Test
    fun parsesMailtoWithEncodedSubjectAndBody() {
        val result = BarcodeContentParser.parse("mailto:soporte@example.com?subject=Hola%20Mundo&body=Consulta%20t%C3%A9cnica")
        assertTrue(result is ParsedContent.Email)
        val email = result as ParsedContent.Email
        assertEquals("soporte@example.com", email.address)
        assertEquals("Hola Mundo", email.subject)
        assertEquals("Consulta técnica", email.body)
    }

    @Test
    fun parsesSmsPayload() {
        val result = BarcodeContentParser.parse("SMSTO:+34612345678:Confirmación de cita")
        assertTrue(result is ParsedContent.Sms)
        val sms = result as ParsedContent.Sms
        assertEquals("+34612345678", sms.number)
        assertEquals("Confirmación de cita", sms.message)
    }

    @Test
    fun parsesPhonePayload() {
        val result = BarcodeContentParser.parse("tel:+1-555-0199")
        assertTrue(result is ParsedContent.Phone)
        assertEquals("+1-555-0199", (result as ParsedContent.Phone).number)
    }

    @Test
    fun parsesGeoLocationWithQuery() {
        val result = BarcodeContentParser.parse("geo:40.416775,-3.703790?q=Puerta%20del%20Sol")
        assertTrue(result is ParsedContent.Geo)
        val geo = result as ParsedContent.Geo
        assertEquals(40.416775, geo.latitude, 0.00001)
        assertEquals(-3.703790, geo.longitude, 0.00001)
        assertEquals("Puerta del Sol", geo.query)
    }

    @Test
    fun parsesEan13ProductBarcodeAndValidatesChecksum() {
        val validEan13 = BarcodeContentParser.parse("4006381333931", BarcodeFormatType.EAN_13)
        assertTrue(validEan13 is ParsedContent.Product)
        val product = validEan13 as ParsedContent.Product
        assertEquals("4006381333931", product.code)
        assertEquals(true, product.isChecksumValid)

        val invalidEan13 = BarcodeContentParser.parse("4006381333939", BarcodeFormatType.EAN_13) as ParsedContent.Product
        assertEquals(false, invalidEan13.isChecksumValid)
    }

    @Test
    fun fallsBackGracefullyToTextOnMalformedInputs() {
        val malformedGeo = BarcodeContentParser.parse("geo:invalid,coords")
        assertTrue(malformedGeo is ParsedContent.Text)

        val emptyWifi = BarcodeContentParser.parse("WIFI:;;;")
        assertTrue(emptyWifi is ParsedContent.Text)

        val plain = BarcodeContentParser.parse("Nota simple de inventario #42")
        assertTrue(plain is ParsedContent.Text)
        assertNotNull(plain.summary)
    }
}
