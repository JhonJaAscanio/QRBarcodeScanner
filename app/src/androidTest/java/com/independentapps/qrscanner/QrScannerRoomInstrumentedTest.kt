package com.independentapps.qrscanner

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.independentapps.qrscanner.data.local.QrScannerDatabase
import com.independentapps.qrscanner.data.local.ScanRecordEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class QrScannerRoomInstrumentedTest {

    private lateinit var db: QrScannerDatabase

    @Before
    fun createDb() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            QrScannerDatabase::class.java
        ).build()
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun persistsAndReadsScanRecordOnDevice() = runBlocking {
        val dao = db.scanRecordDao()
        val id = dao.insert(
            ScanRecordEntity(
                content = "https://example.com",
                barcodeFormat = "QR_CODE",
                contentType = "URL",
                timestampMillis = 123456789L,
                origin = "SCANNED",
                isFavorite = true
            )
        )
        val loaded = dao.getById(id)
        assertEquals("https://example.com", loaded?.content)
        assertEquals(1, dao.observeFavorites("").first().size)
    }
}
