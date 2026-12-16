package com.independentapps.qrscanner.domain.model

data class ScanRecord(
    val id: Long = 0L,
    val content: String,
    val barcodeFormat: BarcodeFormatType,
    val contentType: ContentType,
    val timestampMillis: Long,
    val origin: RecordOrigin,
    val isFavorite: Boolean = false
)
