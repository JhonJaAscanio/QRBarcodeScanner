package com.independentapps.qrscanner.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [ScanRecordEntity::class],
    version = 1,
    exportSchema = true
)
abstract class QrScannerDatabase : RoomDatabase() {
    abstract fun scanRecordDao(): ScanRecordDao

    companion object {
        const val DATABASE_NAME = "qr_barcode_scanner.db"
    }
}
