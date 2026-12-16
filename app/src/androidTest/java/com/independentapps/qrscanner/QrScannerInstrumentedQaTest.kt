package com.independentapps.qrscanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.independentapps.qrscanner.core.common.QrImageExporter
import com.independentapps.qrscanner.data.local.QrScannerDatabase
import com.independentapps.qrscanner.data.local.ScanRecordEntity
import com.independentapps.qrscanner.domain.generator.QrCodeGenerator
import com.independentapps.qrscanner.domain.generator.QrErrorCorrection
import com.independentapps.qrscanner.domain.model.BarcodeFormatType
import com.independentapps.qrscanner.domain.model.ParsedContent
import com.independentapps.qrscanner.domain.parser.BarcodeContentParser
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream

@RunWith(AndroidJUnit4::class)
class QrScannerInstrumentedQaTest {

    @Test
    fun diskBackedRoomDatabasePersistsAcrossReopen() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "instrumented_qa_${System.currentTimeMillis()}.db"

        val db1 = Room.databaseBuilder(context, QrScannerDatabase::class.java, dbName).build()
        val insertedId = db1.scanRecordDao().insert(
            ScanRecordEntity(
                content = "WIFI:T:WPA;S:LabNet;P:Pass1234;;",
                barcodeFormat = BarcodeFormatType.QR_CODE.name,
                contentType = "WIFI",
                timestampMillis = 1_700_000_000L,
                origin = "SCANNED",
                isFavorite = true
            )
        )
        db1.close()

        val db2 = Room.databaseBuilder(context, QrScannerDatabase::class.java, dbName).build()
        val loaded = db2.scanRecordDao().getById(insertedId)
        assertNotNull(loaded)
        assertEquals("WIFI:T:WPA;S:LabNet;P:Pass1234;;", loaded?.content)
        assertEquals(1, db2.scanRecordDao().observeFavorites("").first().size)
        db2.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun generatesCompressesAndDecodesQrOnAndroidRuntime() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val exporter = QrImageExporter(context)
        val payload = "https://independentapps.example.com/rc-1.0.0"

        val matrix = QrCodeGenerator.generateMatrix(
            content = payload,
            sizePx = 512,
            errorCorrection = QrErrorCorrection.HIGH
        ).getOrThrow()

        val bitmap = exporter.toBitmap(matrix)
        val out = ByteArrayOutputStream()
        assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
        val restored = BitmapFactory.decodeByteArray(out.toByteArray(), 0, out.size())
        assertNotNull(restored)
        assertTrue(QrCodeGenerator.verifyReadable(matrix, payload))

        val parsed = BarcodeContentParser.parse(payload, BarcodeFormatType.QR_CODE)
        assertTrue(parsed is ParsedContent.Url)

        val shareIntent = runBlocking { exporter.createShareImageIntent(bitmap) }
        assertTrue("FileProvider share intent should succeed on Android runtime", shareIntent.isSuccess)
    }
}
