package com.independentapps.qrscanner.domain.generator

import com.independentapps.qrscanner.domain.model.WifiSecurityType
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

enum class QrGeneratorType(val displayName: String) {
    TEXT("Texto"),
    URL("Enlace web"),
    WIFI("Red Wi-Fi"),
    CONTACT("Contacto"),
    PHONE("Teléfono"),
    EMAIL("Correo"),
    SMS("SMS")
}

sealed interface QrPayloadInput {
    data class Text(val text: String) : QrPayloadInput
    data class Url(val url: String) : QrPayloadInput
    data class Wifi(
        val ssid: String,
        val password: String,
        val security: WifiSecurityType,
        val isHidden: Boolean = false
    ) : QrPayloadInput
    data class Contact(
        val fullName: String,
        val phone: String = "",
        val email: String = "",
        val organization: String = ""
    ) : QrPayloadInput
    data class Phone(val number: String) : QrPayloadInput
    data class Email(
        val address: String,
        val subject: String = "",
        val body: String = ""
    ) : QrPayloadInput
    data class Sms(
        val number: String,
        val message: String = ""
    ) : QrPayloadInput
}

sealed interface QrPayloadBuildResult {
    data class Success(val payload: String) : QrPayloadBuildResult
    data class Invalid(val reason: String) : QrPayloadBuildResult
}

object QrPayloadBuilder {

    private val emailRegex = Regex("""^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$""")
    private const val MAX_QR_CHARS = 2900

    fun build(input: QrPayloadInput): QrPayloadBuildResult {
        val payload = when (input) {
            is QrPayloadInput.Text -> {
                val trimmed = input.text.trim()
                if (trimmed.isEmpty()) return QrPayloadBuildResult.Invalid("Introduce un texto para generar el código QR.")
                trimmed
            }

            is QrPayloadInput.Url -> {
                val trimmed = input.url.trim()
                if (trimmed.isEmpty()) return QrPayloadBuildResult.Invalid("Introduce una dirección web válida.")
                if (trimmed.contains(' ')) return QrPayloadBuildResult.Invalid("La URL no puede contener espacios.")
                val lower = trimmed.lowercase()
                if (lower.startsWith("javascript:") || lower.startsWith("data:") || lower.startsWith("file:")) {
                    return QrPayloadBuildResult.Invalid("Esquema de URL no permitido por seguridad.")
                }
                val normalized = if (lower.startsWith("http://") || lower.startsWith("https://")) {
                    trimmed
                } else {
                    "https://$trimmed"
                }
                if (!normalized.substringAfter("://").contains('.')) {
                    return QrPayloadBuildResult.Invalid("Introduce un dominio válido (ej. ejemplo.com).")
                }
                normalized
            }

            is QrPayloadInput.Wifi -> {
                val ssid = input.ssid.trim()
                if (ssid.isEmpty()) return QrPayloadBuildResult.Invalid("Introduce el nombre de la red Wi-Fi (SSID).")
                if (input.security != WifiSecurityType.NOPASS && input.password.isEmpty()) {
                    return QrPayloadBuildResult.Invalid("Introduce la contraseña para una red protegida.")
                }
                val escapedSsid = escapeWifiField(ssid)
                val escapedPassword = escapeWifiField(input.password)
                val hiddenFlag = if (input.isHidden) "H:true;" else ""
                if (input.security == WifiSecurityType.NOPASS) {
                    "WIFI:T:nopass;S:$escapedSsid;${hiddenFlag};"
                } else {
                    "WIFI:T:${input.security.qrCodeValue};S:$escapedSsid;P:$escapedPassword;${hiddenFlag};"
                }
            }

            is QrPayloadInput.Contact -> {
                val name = input.fullName.trim()
                if (name.isEmpty()) return QrPayloadBuildResult.Invalid("Introduce el nombre del contacto.")
                val phone = input.phone.trim()
                val email = input.email.trim()
                val org = input.organization.trim()
                if (email.isNotEmpty() && !emailRegex.matches(email)) {
                    return QrPayloadBuildResult.Invalid("El formato del correo electrónico no es válido.")
                }
                buildString {
                    appendLine("BEGIN:VCARD")
                    appendLine("VERSION:3.0")
                    appendLine("FN:${sanitizeVCardValue(name)}")
                    if (org.isNotEmpty()) appendLine("ORG:${sanitizeVCardValue(org)}")
                    if (phone.isNotEmpty()) appendLine("TEL:${sanitizeVCardValue(phone)}")
                    if (email.isNotEmpty()) appendLine("EMAIL:${sanitizeVCardValue(email)}")
                    append("END:VCARD")
                }
            }

            is QrPayloadInput.Phone -> {
                val number = input.number.trim()
                if (number.isEmpty() || number.count { it.isDigit() } < 3) {
                    return QrPayloadBuildResult.Invalid("Introduce un número de teléfono válido.")
                }
                "tel:$number"
            }

            is QrPayloadInput.Email -> {
                val address = input.address.trim()
                if (!emailRegex.matches(address)) {
                    return QrPayloadBuildResult.Invalid("Introduce una dirección de correo válida.")
                }
                val params = buildList {
                    if (input.subject.isNotBlank()) add("subject=${urlEncode(input.subject.trim())}")
                    if (input.body.isNotBlank()) add("body=${urlEncode(input.body.trim())}")
                }
                if (params.isEmpty()) "mailto:$address" else "mailto:$address?${params.joinToString("&")}"
            }

            is QrPayloadInput.Sms -> {
                val number = input.number.trim()
                if (number.isEmpty() || number.count { it.isDigit() } < 3) {
                    return QrPayloadBuildResult.Invalid("Introduce un número de teléfono destinatario.")
                }
                val msg = input.message.trim()
                if (msg.isEmpty()) "SMSTO:$number" else "SMSTO:$number:$msg"
            }
        }

        if (payload.length > MAX_QR_CHARS) {
            return QrPayloadBuildResult.Invalid("El contenido es demasiado largo para un código QR estándar (máx. $MAX_QR_CHARS caracteres).")
        }
        return QrPayloadBuildResult.Success(payload)
    }

    private fun escapeWifiField(raw: String): String =
        raw.replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace(":", "\\:")
            .replace("\"", "\\\"")

    private fun sanitizeVCardValue(raw: String): String =
        raw.replace("\r", " ").replace("\n", " ")

    private fun urlEncode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")
}
