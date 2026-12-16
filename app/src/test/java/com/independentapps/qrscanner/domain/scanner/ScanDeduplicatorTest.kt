package com.independentapps.qrscanner.domain.scanner

import com.independentapps.qrscanner.domain.model.BarcodeFormatType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanDeduplicatorTest {

    @Test
    fun suppressesImmediateDuplicateAndAllowsAfterCooldownOrReset() {
        var now = 1_000L
        val deduplicator = ScanDeduplicator(cooldownMillis = 2_000L, clock = { now })

        assertTrue(deduplicator.shouldAccept("https://example.com", BarcodeFormatType.QR_CODE))
        // Immediate duplicate rejected
        now = 1_500L
        assertFalse(deduplicator.shouldAccept("https://example.com", BarcodeFormatType.QR_CODE))
        // Different content accepted immediately
        assertTrue(deduplicator.shouldAccept("https://other.example.com", BarcodeFormatType.QR_CODE))
        // Same content after cooldown accepted
        now = 4_000L
        assertTrue(deduplicator.shouldAccept("https://other.example.com", BarcodeFormatType.QR_CODE))
        // Reset allows immediate re-read
        deduplicator.reset()
        assertTrue(deduplicator.shouldAccept("https://other.example.com", BarcodeFormatType.QR_CODE))
    }

    @Test
    fun rejectsBlankValues() {
        val deduplicator = ScanDeduplicator()
        assertFalse(deduplicator.shouldAccept("   ", BarcodeFormatType.QR_CODE))
    }
}
