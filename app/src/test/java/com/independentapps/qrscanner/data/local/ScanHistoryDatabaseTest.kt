package com.independentapps.qrscanner.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.independentapps.qrscanner.data.repository.ScanHistoryRepositoryImpl
import com.independentapps.qrscanner.domain.model.BarcodeFormatType
import com.independentapps.qrscanner.domain.model.ContentType
import com.independentapps.qrscanner.domain.model.RecordOrigin
import com.independentapps.qrscanner.domain.model.ScanRecord
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ScanHistoryDatabaseTest {

    private lateinit var database: QrScannerDatabase
    private lateinit var repository: ScanHistoryRepositoryImpl

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            QrScannerDatabase::class.java
        )
            .allowMainThreadQueries()
            .build()
        repository = ScanHistoryRepositoryImpl(database.scanRecordDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertQuerySearchFilterFavoritesDeleteAndClearWorkEndToEnd() = runTest {
        val id1 = repository.insertRecord(
            ScanRecord(
                content = "https://android.com",
                barcodeFormat = BarcodeFormatType.QR_CODE,
                contentType = ContentType.URL,
                timestampMillis = 1_000L,
                origin = RecordOrigin.SCANNED
            )
        )
        val id2 = repository.insertRecord(
            ScanRecord(
                content = "4006381333931",
                barcodeFormat = BarcodeFormatType.EAN_13,
                contentType = ContentType.PRODUCT,
                timestampMillis = 2_000L,
                origin = RecordOrigin.SCANNED
            )
        )
        val id3 = repository.insertRecord(
            ScanRecord(
                content = "WIFI:T:WPA;S:MiCasa;P:12345678;;",
                barcodeFormat = BarcodeFormatType.QR_CODE,
                contentType = ContentType.WIFI,
                timestampMillis = 3_000L,
                origin = RecordOrigin.GENERATED
            )
        )

        // Ordering newest first
        val all = repository.observeHistory().first()
        assertEquals(listOf(id3, id2, id1), all.map { it.id })

        // Search by content
        val searchAndroid = repository.observeHistory(query = "android").first()
        assertEquals(1, searchAndroid.size)
        assertEquals(id1, searchAndroid.first().id)

        // Filter by ContentType
        val onlyProducts = repository.observeHistory(contentType = ContentType.PRODUCT).first()
        assertEquals(1, onlyProducts.size)
        assertEquals(id2, onlyProducts.first().id)

        // Filter by Origin
        val onlyGenerated = repository.observeHistory(origin = RecordOrigin.GENERATED).first()
        assertEquals(1, onlyGenerated.size)
        assertEquals(id3, onlyGenerated.first().id)

        // Favorites toggle & query
        repository.setFavorite(id1, true)
        repository.setFavorite(id3, true)
        val favs = repository.observeFavorites().first()
        assertEquals(listOf(id3, id1), favs.map { it.id })
        assertTrue(repository.getRecordById(id1)!!.isFavorite)

        repository.setFavorite(id3, false)
        assertEquals(listOf(id1), repository.observeFavorites().first().map { it.id })
        assertFalse(repository.getRecordById(id3)!!.isFavorite)

        // Single delete
        repository.deleteRecord(id2)
        assertNull(repository.getRecordById(id2))
        assertNotNull(repository.getRecordById(id1))
        assertEquals(2, repository.observeHistory().first().size)

        // Clear all
        repository.clearHistory()
        assertTrue(repository.observeHistory().first().isEmpty())
        assertTrue(repository.observeFavorites().first().isEmpty())
    }
}
