package com.independentapps.qrscanner.domain.model

enum class ContentType(val displayName: String) {
    URL("Enlace web"),
    WIFI("Red Wi-Fi"),
    CONTACT("Contacto"),
    PHONE("Teléfono"),
    EMAIL("Correo electrónico"),
    SMS("Mensaje SMS"),
    GEO("Ubicación"),
    PRODUCT("Producto"),
    TEXT("Texto"),
    OTHER("Otro");

    companion object {
        fun fromStorageName(name: String): ContentType =
            entries.firstOrNull { it.name == name } ?: OTHER
    }
}
