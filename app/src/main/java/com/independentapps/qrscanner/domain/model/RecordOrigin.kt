package com.independentapps.qrscanner.domain.model

enum class RecordOrigin(val displayName: String) {
    SCANNED("Escaneado"),
    GENERATED("Generado");

    companion object {
        fun fromStorageName(name: String): RecordOrigin =
            entries.firstOrNull { it.name == name } ?: SCANNED
    }
}
