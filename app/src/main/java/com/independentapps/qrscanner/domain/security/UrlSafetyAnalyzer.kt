package com.independentapps.qrscanner.domain.security

import com.independentapps.qrscanner.domain.model.UrlSafetyLevel
import com.independentapps.qrscanner.domain.model.UrlSafetyReport
import java.net.URI

object UrlSafetyAnalyzer {

    private val dangerousSchemes = setOf("javascript", "data", "file", "intent", "vbscript", "content")

    private val knownShorteners = setOf(
        "bit.ly", "tinyurl.com", "t.co", "goo.gl", "ow.ly", "is.gd", "buff.ly",
        "rb.gy", "cutt.ly", "shorturl.at", "rebrand.ly", "tiny.cc", "lnkd.in", "soo.gd"
    )

    private val ipv4Regex = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")
    private val numericIpRegex = Regex("""^(0x[0-9a-f]+|\d{7,10})$""", RegexOption.IGNORE_CASE)
    private val invisibleOrControlRegex = Regex("""[\u0000-\u001F\u007F\u200B-\u200F\u202A-\u202E\uFEFF]""")

    fun analyze(rawUrl: String): UrlSafetyReport {
        val trimmed = rawUrl.trim()
        val hasControlOrBidiChars = invisibleOrControlRegex.containsMatchIn(trimmed)
        val sanitizedForScheme = trimmed.replace(invisibleOrControlRegex, "")
        val lower = sanitizedForScheme.lowercase()
        val warnings = mutableListOf<String>()
        var level = UrlSafetyLevel.SAFE

        val schemeSeparator = lower.indexOf(':')
        if (schemeSeparator > 0) {
            val scheme = lower.substring(0, schemeSeparator)
            if (scheme in dangerousSchemes) {
                return UrlSafetyReport(
                    level = UrlSafetyLevel.DANGEROUS,
                    warnings = listOf("Esquema potencialmente peligroso ($scheme:). No abras este enlace salvo que confíes completamente en su origen.")
                )
            }
        }

        if (hasControlOrBidiChars) {
            warnings += "El enlace contiene caracteres ocultos o de control que pueden usarse para suplantar dominios."
            level = maxLevel(level, UrlSafetyLevel.SUSPICIOUS)
        }

        val normalized = if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
            "https://$sanitizedForScheme"
        } else {
            sanitizedForScheme
        }

        val uri = runCatching { URI(normalized) }.getOrNull()
        val scheme = uri?.scheme?.lowercase()
        val host = uri?.host?.lowercase()
        val rawAuthority = uri?.rawAuthority.orEmpty()

        if (scheme == "http") {
            warnings += "Conexión sin cifrar (HTTP). Los datos enviados pueden ser interceptados."
            level = maxLevel(level, UrlSafetyLevel.CAUTION)
        }

        if (rawAuthority.contains("@") || uri?.userInfo != null) {
            warnings += "El enlace incluye credenciales o redirección con '@' en el dominio, técnica usada en phishing."
            level = maxLevel(level, UrlSafetyLevel.SUSPICIOUS)
        }

        if (host.isNullOrBlank()) {
            warnings += "No se pudo verificar el dominio de destino."
            level = maxLevel(level, UrlSafetyLevel.SUSPICIOUS)
        } else {
            if (
                ipv4Regex.matches(host) ||
                numericIpRegex.matches(host) ||
                (host.startsWith("[") && host.endsWith("]"))
            ) {
                warnings += "El enlace apunta directamente a una dirección IP en lugar de un dominio verificado."
                level = maxLevel(level, UrlSafetyLevel.SUSPICIOUS)
            }

            if (host.contains("xn--")) {
                warnings += "El dominio utiliza codificación Punycode (IDN), que puede imitar dominios legítimos."
                level = maxLevel(level, UrlSafetyLevel.SUSPICIOUS)
            }

            if (knownShorteners.any { host == it || host.endsWith(".$it") }) {
                warnings += "Enlace acortado: el destino final está oculto hasta abrirlo."
                level = maxLevel(level, UrlSafetyLevel.CAUTION)
            }

            val dotCount = host.count { it == '.' }
            if (dotCount >= 4) {
                warnings += "El dominio contiene un número inusual de subdominios."
                level = maxLevel(level, UrlSafetyLevel.SUSPICIOUS)
            }
        }

        if (trimmed.length > 350) {
            warnings += "La URL es inusualmente larga y puede ocultar parámetros de rastreo o redirección."
            level = maxLevel(level, UrlSafetyLevel.CAUTION)
        }

        return UrlSafetyReport(level = level, warnings = warnings)
    }

    private fun maxLevel(a: UrlSafetyLevel, b: UrlSafetyLevel): UrlSafetyLevel =
        if (a.ordinal >= b.ordinal) a else b
}
