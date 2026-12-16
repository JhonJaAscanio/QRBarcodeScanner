package com.independentapps.qrscanner.domain.security

import com.independentapps.qrscanner.domain.model.UrlSafetyLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlSafetyAnalyzerTest {

    @Test
    fun marksStandardHttpsDomainSafe() {
        val report = UrlSafetyAnalyzer.analyze("https://www.wikipedia.org/wiki/QR_code")
        assertEquals(UrlSafetyLevel.SAFE, report.level)
        assertTrue(report.warnings.isEmpty())
        assertFalse(report.requiresConfirmation)
    }

    @Test
    fun warnsOnUnencryptedHttp() {
        val report = UrlSafetyAnalyzer.analyze("http://example.com/login")
        assertEquals(UrlSafetyLevel.CAUTION, report.level)
        assertTrue(report.requiresConfirmation)
        assertTrue(report.warnings.any { it.contains("HTTP") })
    }

    @Test
    fun flagsIpAddressUrlAsSuspicious() {
        val report = UrlSafetyAnalyzer.analyze("https://192.168.1.50/admin")
        assertEquals(UrlSafetyLevel.SUSPICIOUS, report.level)
        assertTrue(report.warnings.any { it.contains("IP") })
    }

    @Test
    fun flagsPunycodeDomainAsSuspicious() {
        val report = UrlSafetyAnalyzer.analyze("https://xn--pple-43d.com/verify")
        assertEquals(UrlSafetyLevel.SUSPICIOUS, report.level)
        assertTrue(report.warnings.any { it.contains("Punycode") })
    }

    @Test
    fun flagsEmbeddedCredentialsAsSuspicious() {
        val report = UrlSafetyAnalyzer.analyze("https://bank.com@evil.example.net/auth")
        assertEquals(UrlSafetyLevel.SUSPICIOUS, report.level)
        assertTrue(report.warnings.any { it.contains("phishing") })
    }

    @Test
    fun warnsOnKnownUrlShorteners() {
        val report = UrlSafetyAnalyzer.analyze("https://bit.ly/3abcXYZ")
        assertEquals(UrlSafetyLevel.CAUTION, report.level)
        assertTrue(report.warnings.any { it.contains("acortado") })
    }

    @Test
    fun flagsIntentAndFileSchemesAsDangerous() {
        assertEquals(
            UrlSafetyLevel.DANGEROUS,
            UrlSafetyAnalyzer.analyze("intent://scan/#Intent;scheme=zxing;end").level
        )
        assertEquals(
            UrlSafetyLevel.DANGEROUS,
            UrlSafetyAnalyzer.analyze("file:///etc/passwd").level
        )
    }
}
