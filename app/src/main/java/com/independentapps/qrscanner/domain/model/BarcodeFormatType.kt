package com.independentapps.qrscanner.domain.model

enum class BarcodeFormatType(
    val displayName: String,
    val isProductFormat: Boolean = false,
    val is2D: Boolean = false
) {
    QR_CODE("QR Code", is2D = true),
    EAN_13("EAN-13", isProductFormat = true),
    EAN_8("EAN-8", isProductFormat = true),
    UPC_A("UPC-A", isProductFormat = true),
    UPC_E("UPC-E", isProductFormat = true),
    CODE_128("Code 128"),
    CODE_39("Code 39"),
    CODE_93("Code 93"),
    ITF("ITF"),
    CODABAR("Codabar"),
    DATA_MATRIX("Data Matrix", is2D = true),
    PDF_417("PDF417", is2D = true),
    AZTEC("Aztec", is2D = true),
    UNKNOWN("Desconocido");

    companion object {
        val supportedFormats: List<BarcodeFormatType> = entries.filter { it != UNKNOWN }

        fun fromStorageName(name: String): BarcodeFormatType =
            entries.firstOrNull { it.name == name } ?: UNKNOWN
    }
}
