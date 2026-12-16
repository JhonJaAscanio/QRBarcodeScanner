package com.independentapps.qrscanner.qa

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.independentapps.qrscanner.core.navigation.ResultSessionStore
import com.independentapps.qrscanner.data.local.QrScannerDatabase
import com.independentapps.qrscanner.data.repository.ScanHistoryRepositoryImpl
import com.independentapps.qrscanner.data.repository.UserPreferencesRepositoryImpl
import com.independentapps.qrscanner.domain.model.AppThemeMode
import com.independentapps.qrscanner.domain.model.BarcodeFormatType
import com.independentapps.qrscanner.domain.model.ContentType
import com.independentapps.qrscanner.domain.model.RecordOrigin
import com.independentapps.qrscanner.domain.model.ScanRecord
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HistoryPersistenceAndPreferencesTest {

    @Test
    fun roomDatabasePersistsAcrossCloseAndReopenAndHandlesDuplicates() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "qa_persistence_${System.nanoTime()}.db"

        // First session: insert records (including duplicate payload scanned twice)
        val db1 = Room.databaseBuilder(context, QrScannerDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        val repo1 = ScanHistoryRepositoryImpl(db1.scanRecordDao())

        val firstId = repo1.insertRecord(
            ScanRecord(
                content = "https://example.com/dup",
                barcodeFormat = BarcodeFormatType.QR_CODE,
                contentType = ContentType.URL,
                timestampMillis = 10_000L,
                origin = RecordOrigin.SCANNED,
                isFavorite = true
            )
        )
        val secondId = repo1.insertRecord(
            ScanRecord(
                content = "https://example.com/dup",
                barcodeFormat = BarcodeFormatType.QR_CODE,
                contentType = ContentType.URL,
                timestampMillis = 20_000L,
                origin = RecordOrigin.SCANNED,
                isFavorite = false
            )
        )
        db1.close()

        // Second session (simulates app restart / reboot)
        val db2 = Room.databaseBuilder(context, QrScannerDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        val repo2 = ScanHistoryRepositoryImpl(db2.scanRecordDao())

        val loadedAll = repo2.observeHistory().first()
        assertEquals(2, loadedAll.size)
        assertEquals(listOf(secondId, firstId), loadedAll.map { it.id })

        val loadedFavs = repo2.observeFavorites().first()
        assertEquals(1, loadedFavs.size)
        assertEquals(firstId, loadedFavs.first().id)

        // Combined filters: query + contentType + origin
        val filtered = repo2.observeHistory(
            query = "dup",
            contentType = ContentType.URL,
            origin = RecordOrigin.SCANNED
        ).first()
        assertEquals(2, filtered.size)

        val noneGenerated = repo2.observeHistory(origin = RecordOrigin.GENERATED).first()
        assertTrue(noneGenerated.isEmpty())

        db2.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun dataStorePreferencesSaveAndRestoreAllUserSettings() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsRepo = UserPreferencesRepositoryImpl(context)

        // Default verification
        val defaults = prefsRepo.preferences.first()
        assertEquals(AppThemeMode.SYSTEM, defaults.themeMode)
        assertTrue(defaults.saveHistory)
        assertFalse(defaults.autoCopy)
        assertTrue(defaults.vibrateOnScan)
        assertFalse(defaults.beepOnScan)

        // Mutate all settings
        prefsRepo.setThemeMode(AppThemeMode.DARK)
        prefsRepo.setSaveHistory(false)
        prefsRepo.setAutoCopy(true)
        prefsRepo.setVibrateOnScan(false)
        prefsRepo.setBeepOnScan(true)

        val updated = prefsRepo.preferences.first()
        assertEquals(AppThemeMode.DARK, updated.themeMode)
        assertFalse(updated.saveHistory)
        assertTrue(updated.autoCopy)
        assertFalse(updated.vibrateOnScan)
        assertTrue(updated.beepOnScan)
    }

    @Test
    fun transientSessionStoreSupportsDisabledHistoryMode() {
        val store = ResultSessionStore()
        assertNull(store.getTransient())

        val rec = ScanRecord(
            content = "WIFI:T:WPA;S:PrivateNet;P:Secret;;",
            barcodeFormat = BarcodeFormatType.QR_CODE,
            contentType = ContentType.WIFI,
            timestampMillis = 55_000L,
            origin = RecordOrigin.SCANNED
        )
        store.putTransient(rec)
        assertEquals(rec, store.getTransient())

        store.clear()
        assertNull(store.getTransient())
    }
}
