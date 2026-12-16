package com.independentapps.qrscanner.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.independentapps.qrscanner.domain.model.BarcodeFormatType
import com.independentapps.qrscanner.domain.model.ContentType
import com.independentapps.qrscanner.domain.model.RecordOrigin
import com.independentapps.qrscanner.domain.model.ScanRecord

@Entity(
    tableName = "scan_records",
    indices = [
        Index(value = ["timestamp_millis"]),
        Index(value = ["is_favorite"]),
        Index(value = ["content_type"]),
        Index(value = ["origin"])
    ]
)
data class ScanRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "content")
    val content: String,
    @ColumnInfo(name = "barcode_format")
    val barcodeFormat: String,
    @ColumnInfo(name = "content_type")
    val contentType: String,
    @ColumnInfo(name = "timestamp_millis")
    val timestampMillis: Long,
    @ColumnInfo(name = "origin")
    val origin: String,
    @ColumnInfo(name = "is_favorite")
    val isFavorite: Boolean = false
)

fun ScanRecordEntity.toDomain(): ScanRecord = ScanRecord(
    id = id,
    content = content,
    barcodeFormat = BarcodeFormatType.fromStorageName(barcodeFormat),
    contentType = ContentType.fromStorageName(contentType),
    timestampMillis = timestampMillis,
    origin = RecordOrigin.fromStorageName(origin),
    isFavorite = isFavorite
)

fun ScanRecord.toEntity(): ScanRecordEntity = ScanRecordEntity(
    id = id,
    content = content,
    barcodeFormat = barcodeFormat.name,
    contentType = contentType.name,
    timestampMillis = timestampMillis,
    origin = origin.name,
    isFavorite = isFavorite
)
