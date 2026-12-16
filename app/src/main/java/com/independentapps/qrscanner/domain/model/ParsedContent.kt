package com.independentapps.qrscanner.domain.model

enum class WifiSecurityType(val qrCodeValue: String, val displayName: String) {
    WPA("WPA", "WPA/WPA2/WPA3"),
    WEP("WEP", "WEP"),
    NOPASS("nopass", "Abierta (sin contraseña)");

    companion object {
        fun fromQrValue(raw: String?): WifiSecurityType {
            return when (raw?.trim()?.uppercase()) {
                "WPA", "WPA2", "WPA3", "SAE", "WPA2-EAP" -> WPA
                "WEP" -> WEP
                "NOPASS", "NONE", "", null -> NOPASS
                else -> WPA
            }
        }
    }
}

enum class UrlSafetyLevel {
    SAFE,
    CAUTION,
    SUSPICIOUS,
    DANGEROUS
}

data class UrlSafetyReport(
    val level: UrlSafetyLevel,
    val warnings: List<String> = emptyList()
) {
    val requiresConfirmation: Boolean
        get() = level != UrlSafetyLevel.SAFE
}

sealed interface ParsedContent {
    val contentType: ContentType
    val summary: String

    data class Url(
        val rawUrl: String,
        val normalizedUrl: String,
        val host: String?,
        val safetyReport: UrlSafetyReport
    ) : ParsedContent {
        override val contentType: ContentType = ContentType.URL
        override val summary: String = host?.ifBlank { normalizedUrl } ?: rawUrl
    }

    data class Wifi(
        val ssid: String,
        val password: String?,
        val securityType: WifiSecurityType,
        val isHidden: Boolean
    ) : ParsedContent {
        override val contentType: ContentType = ContentType.WIFI
        override val summary: String = ssid.ifBlank { "Red Wi-Fi" }
    }

    data class Phone(
        val number: String
    ) : ParsedContent {
        override val contentType: ContentType = ContentType.PHONE
        override val summary: String = number
    }

    data class Email(
        val address: String,
        val subject: String? = null,
        val body: String? = null
    ) : ParsedContent {
        override val contentType: ContentType = ContentType.EMAIL
        override val summary: String = address
    }

    data class Sms(
        val number: String,
        val message: String? = null
    ) : ParsedContent {
        override val contentType: ContentType = ContentType.SMS
        override val summary: String = if (!message.isNullOrBlank()) "$number — $message" else number
    }

    data class Contact(
        val name: String? = null,
        val phone: String? = null,
        val email: String? = null,
        val organization: String? = null,
        val title: String? = null,
        val address: String? = null,
        val website: String? = null
    ) : ParsedContent {
        override val contentType: ContentType = ContentType.CONTACT
        override val summary: String = listOfNotNull(name, organization, phone, email)
            .firstOrNull { it.isNotBlank() } ?: "Contacto"
    }

    data class Geo(
        val latitude: Double,
        val longitude: Double,
        val query: String? = null
    ) : ParsedContent {
        override val contentType: ContentType = ContentType.GEO
        override val summary: String = query?.takeIf { it.isNotBlank() }
            ?: "%.6f, %.6f".format(latitude, longitude)
    }

    data class Product(
        val code: String,
        val format: BarcodeFormatType,
        val isChecksumValid: Boolean?
    ) : ParsedContent {
        override val contentType: ContentType = ContentType.PRODUCT
        override val summary: String = "${format.displayName}: $code"
    }

    data class Text(
        val text: String
    ) : ParsedContent {
        override val contentType: ContentType = ContentType.TEXT
        override val summary: String = text.lineSequence()
            .firstOrNull { it.isNotBlank() }
            ?.trim()
            ?.take(80)
            ?: text.take(80)
    }
}
