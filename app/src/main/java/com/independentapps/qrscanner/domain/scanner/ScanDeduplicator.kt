package com.independentapps.qrscanner.domain.scanner

import com.independentapps.qrscanner.domain.model.BarcodeFormatType

/**
 * Prevents repeated emissions of the same barcode while the camera stays aimed at it.
 */
class ScanDeduplicator(
    private val cooldownMillis: Long = 2_500L,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    private var lastContent: String? = null
    private var lastFormat: BarcodeFormatType? = null
    private var lastTimestamp: Long = 0L

    @Synchronized
    fun shouldAccept(content: String, format: BarcodeFormatType): Boolean {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return false
        val now = clock()
        val isDuplicate = trimmed == lastContent &&
            format == lastFormat &&
            (now - lastTimestamp) < cooldownMillis

        if (isDuplicate) return false

        lastContent = trimmed
        lastFormat = format
        lastTimestamp = now
        return true
    }

    @Synchronized
    fun reset() {
        lastContent = null
        lastFormat = null
        lastTimestamp = 0L
    }
}
