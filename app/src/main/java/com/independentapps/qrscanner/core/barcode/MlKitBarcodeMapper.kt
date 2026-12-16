package com.independentapps.qrscanner.core.barcode

import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.common.Barcode
import com.independentapps.qrscanner.domain.model.BarcodeFormatType

object MlKitBarcodeMapper {

    fun createScannerOptions(): BarcodeScannerOptions =
        BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_QR_CODE,
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E,
                Barcode.FORMAT_CODE_128,
                Barcode.FORMAT_CODE_39,
                Barcode.FORMAT_CODE_93,
                Barcode.FORMAT_ITF,
                Barcode.FORMAT_CODABAR,
                Barcode.FORMAT_DATA_MATRIX,
                Barcode.FORMAT_PDF417,
                Barcode.FORMAT_AZTEC
            )
            .build()

    fun mapFormat(mlKitFormat: Int): BarcodeFormatType = when (mlKitFormat) {
        Barcode.FORMAT_QR_CODE -> BarcodeFormatType.QR_CODE
        Barcode.FORMAT_EAN_13 -> BarcodeFormatType.EAN_13
        Barcode.FORMAT_EAN_8 -> BarcodeFormatType.EAN_8
        Barcode.FORMAT_UPC_A -> BarcodeFormatType.UPC_A
        Barcode.FORMAT_UPC_E -> BarcodeFormatType.UPC_E
        Barcode.FORMAT_CODE_128 -> BarcodeFormatType.CODE_128
        Barcode.FORMAT_CODE_39 -> BarcodeFormatType.CODE_39
        Barcode.FORMAT_CODE_93 -> BarcodeFormatType.CODE_93
        Barcode.FORMAT_ITF -> BarcodeFormatType.ITF
        Barcode.FORMAT_CODABAR -> BarcodeFormatType.CODABAR
        Barcode.FORMAT_DATA_MATRIX -> BarcodeFormatType.DATA_MATRIX
        Barcode.FORMAT_PDF417 -> BarcodeFormatType.PDF_417
        Barcode.FORMAT_AZTEC -> BarcodeFormatType.AZTEC
        else -> BarcodeFormatType.UNKNOWN
    }
}
