package com.independentapps.qrscanner.core.navigation

import com.independentapps.qrscanner.domain.model.ScanRecord
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Holds the most recent transient scan record in memory so users who disable
 * persistent history can still inspect full scan results without putting raw
 * sensitive payloads (e.g. Wi-Fi passwords) into navigation route arguments.
 */
@Singleton
class ResultSessionStore @Inject constructor() {
    @Volatile
    private var transientRecord: ScanRecord? = null

    fun putTransient(record: ScanRecord) {
        transientRecord = record
    }

    fun getTransient(): ScanRecord? = transientRecord

    fun clear() {
        transientRecord = null
    }
}
