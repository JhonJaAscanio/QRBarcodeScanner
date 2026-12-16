package com.independentapps.qrscanner.qa

import androidx.test.core.app.ApplicationProvider
import com.independentapps.qrscanner.core.common.IntentActions
import com.independentapps.qrscanner.domain.model.UrlSafetyLevel
import com.independentapps.qrscanner.domain.security.UrlSafetyAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UrlSafetySecurityRegressionTest {

    @Test
    fun flagsAllDangerousSchemesCaseInsensitively() {
        val dangerous = listOf(
            "javascript:alert(1)",
            "JaVaScRiPt:void(0)",
            "file:///sdcard/secret.txt",
            "intent://scan/#Intent;scheme=zxing;end",
            "data:text/html,<script>alert(1)</script>",
            "vbscript:msgbox(1)",
            "content://com.android.contacts/contacts"
        )
        dangerous.forEach { url ->
            val report = UrlSafetyAnalyzer.analyze(url)
            assertEquals("Expected DANGEROUS for $url", UrlSafetyLevel.DANGEROUS, report.level)
            assertTrue(report.requiresConfirmation)
            assertTrue(report.warnings.isNotEmpty())
        }
    }

    @Test
    fun flagsObfuscatedIpsBidiSpoofingCredentialsAndExcessiveSubdomains() {
        assertEquals(UrlSafetyLevel.SUSPICIOUS, UrlSafetyAnalyzer.analyze("https://[::1]/admin").level)
        assertEquals(UrlSafetyLevel.SUSPICIOUS, UrlSafetyAnalyzer.analyze("https://2130706433/login").level)
        assertEquals(UrlSafetyLevel.SUSPICIOUS, UrlSafetyAnalyzer.analyze("https://0x7f000001/").level)
        assertEquals(UrlSafetyLevel.SUSPICIOUS, UrlSafetyAnalyzer.analyze("https://user:pass@evil.example.com").level)
        assertEquals(UrlSafetyLevel.SUSPICIOUS, UrlSafetyAnalyzer.analyze("https://a.b.c.d.evil.com/verify").level)
        assertEquals(UrlSafetyLevel.SUSPICIOUS, UrlSafetyAnalyzer.analyze("https://bank\u202E.example.com").level)
        assertEquals(UrlSafetyLevel.SUSPICIOUS, UrlSafetyAnalyzer.analyze("https://xn--80ak6aa92e.com").level)

        val veryLongHttps = "https://example.com/path?" + "x=1&".repeat(100)
        assertEquals(UrlSafetyLevel.CAUTION, UrlSafetyAnalyzer.analyze(veryLongHttps).level)
    }

    @Test
    fun openWebUrlRefusesNonHttpAndNonHttpsSchemes() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        assertFalse(IntentActions.openWebUrl(context, "javascript:alert(1)"))
        assertFalse(IntentActions.openWebUrl(context, "file:///etc/hosts"))
        assertFalse(IntentActions.openWebUrl(context, "intent://something"))
        assertFalse(IntentActions.openWebUrl(context, "data:text/html,hi"))
        assertFalse(IntentActions.openWebUrl(context, "tel:+34600112233"))
    }
}
