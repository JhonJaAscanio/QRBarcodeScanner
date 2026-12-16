package com.independentapps.qrscanner.domain.parser

import com.independentapps.qrscanner.domain.model.BarcodeFormatType
import com.independentapps.qrscanner.domain.model.ParsedContent
import com.independentapps.qrscanner.domain.model.WifiSecurityType
import com.independentapps.qrscanner.domain.security.UrlSafetyAnalyzer
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

object BarcodeContentParser {

    private val emailRegex = Regex("""^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$""")
    private val phoneRegex = Regex("""^\+?[0-9][0-9\s\-().]{5,18}[0-9]$""")
    private val domainUrlRegex = Regex(
        """^(?:www\.)?[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?(?:\.[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)+(?::\d{1,5})?(?:/[^\s]*)?$"""
    )
    private val dangerousSchemePrefixRegex = Regex("""^(javascript|data|file|intent|vbscript|content):""", RegexOption.IGNORE_CASE)

    fun parse(rawContent: String, format: BarcodeFormatType = BarcodeFormatType.QR_CODE): ParsedContent {
        val trimmed = rawContent.trim()
        if (trimmed.isEmpty()) {
            return ParsedContent.Text(rawContent)
        }

        // 1. Product barcodes take precedence when format is explicitly EAN/UPC
        if (format.isProductFormat && trimmed.all { it.isDigit() }) {
            return ParsedContent.Product(
                code = trimmed,
                format = format,
                isChecksumValid = validateGs1Checksum(trimmed, format)
            )
        }

        // 2. Wi-Fi QR payload
        if (trimmed.startsWith("WIFI:", ignoreCase = true)) {
            parseWifi(trimmed)?.let { return it }
        }

        // 3. Contact vCard or MECARD
        if (trimmed.startsWith("BEGIN:VCARD", ignoreCase = true)) {
            parseVCard(trimmed)?.let { return it }
        }
        if (trimmed.startsWith("MECARD:", ignoreCase = true)) {
            parseMeCard(trimmed)?.let { return it }
        }

        // 4. Geo coordinates
        if (trimmed.startsWith("geo:", ignoreCase = true)) {
            parseGeo(trimmed)?.let { return it }
        }

        // 5. SMS
        if (trimmed.startsWith("smsto:", ignoreCase = true) || trimmed.startsWith("sms:", ignoreCase = true)) {
            parseSms(trimmed)?.let { return it }
        }

        // 6. Email (mailto:, MATMSG:, or plain email)
        if (trimmed.startsWith("mailto:", ignoreCase = true)) {
            parseMailto(trimmed)?.let { return it }
        }
        if (trimmed.startsWith("MATMSG:", ignoreCase = true)) {
            parseMatmsg(trimmed)?.let { return it }
        }
        if (emailRegex.matches(trimmed)) {
            return ParsedContent.Email(address = trimmed)
        }

        // 7. Phone (tel:)
        if (trimmed.startsWith("tel:", ignoreCase = true)) {
            val number = trimmed.substringAfter(':').trim()
            if (isValidPhoneCandidate(number)) {
                return ParsedContent.Phone(number = number)
            }
        }

        // 8. URLs (including dangerous schemes so the user receives explicit warnings)
        if (
            trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            dangerousSchemePrefixRegex.containsMatchIn(trimmed)
        ) {
            return buildUrlResult(trimmed)
        }
        if (!trimmed.contains(' ') && !trimmed.contains('\n') && domainUrlRegex.matches(trimmed)) {
            return buildUrlResult(trimmed)
        }

        // 9. Standalone phone number (for QR codes, avoid pure 1D barcode numbers)
        if (format == BarcodeFormatType.QR_CODE && phoneRegex.matches(trimmed)) {
            val digitsCount = trimmed.count { it.isDigit() }
            if (digitsCount in 7..15) {
                return ParsedContent.Phone(number = trimmed)
            }
        }

        return ParsedContent.Text(text = trimmed)
    }

    private fun isValidPhoneCandidate(number: String): Boolean {
        if (number.isEmpty()) return false
        val digits = number.count { it.isDigit() }
        val allowedCharsOnly = number.all { it.isDigit() || it in setOf('+', '-', ' ', '(', ')', '.', '*', '#') }
        return allowedCharsOnly && digits in 3..20
    }

    private fun buildUrlResult(raw: String): ParsedContent.Url {
        val lower = raw.lowercase()
        val hasScheme = lower.contains("://") || dangerousSchemePrefixRegex.containsMatchIn(lower)
        val normalized = if (hasScheme) raw else "https://$raw"
        val host = runCatching { URI(normalized).host }.getOrNull()
        val safetyReport = UrlSafetyAnalyzer.analyze(raw)
        return ParsedContent.Url(
            rawUrl = raw,
            normalizedUrl = normalized,
            host = host,
            safetyReport = safetyReport
        )
    }

    private fun parseWifi(raw: String): ParsedContent.Wifi? {
        val body = raw.substring(5)
        val fields = splitEscaped(body, ';')
        var ssid = ""
        var password: String? = null
        var security = WifiSecurityType.NOPASS
        var isHidden = false

        for (field in fields) {
            if (field.isEmpty()) continue
            val colonIdx = findUnescapedChar(field, ':')
            if (colonIdx <= 0) continue
            val key = field.substring(0, colonIdx).uppercase()
            val value = unescapeQrValue(field.substring(colonIdx + 1))
            when (key) {
                "S" -> ssid = value
                "P" -> password = value.ifEmpty { null }
                "T" -> security = WifiSecurityType.fromQrValue(value)
                "H" -> isHidden = value.equals("true", ignoreCase = true)
            }
        }
        if (ssid.isBlank() && password == null) return null
        return ParsedContent.Wifi(
            ssid = ssid,
            password = password,
            securityType = security,
            isHidden = isHidden
        )
    }

    private fun parseVCard(raw: String): ParsedContent.Contact? {
        var fullName: String? = null
        var structuredName: String? = null
        var phone: String? = null
        var email: String? = null
        var org: String? = null
        var title: String? = null
        var address: String? = null
        var website: String? = null

        // Unfold RFC 6350 continuation lines (CRLF/LF followed by space or tab)
        val normalized = raw
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .replace(Regex("\n[ \t]"), "")
        val lines = normalized.split("\n")

        for (line in lines) {
            val idx = line.indexOf(':')
            if (idx <= 0) continue
            val keyPart = line.substring(0, idx).uppercase()
            val key = keyPart.substringBefore(';').substringAfter('.')
            val rawValue = line.substring(idx + 1).trim()
            if (rawValue.isEmpty()) continue

            when (key) {
                "FN" -> fullName = unescapeVCardValue(rawValue)
                "N" -> {
                    val parts = rawValue.split(";")
                        .map { unescapeVCardValue(it).trim() }
                        .filter { it.isNotEmpty() }
                    if (parts.isNotEmpty()) {
                        structuredName = if (parts.size >= 2) "${parts[1]} ${parts[0]}" else parts[0]
                    }
                }
                "TEL" -> if (phone == null) {
                    phone = rawValue.removePrefix("tel:").removePrefix("TEL:").trim()
                }
                "EMAIL" -> if (email == null) email = unescapeVCardValue(rawValue)
                "ORG" -> org = splitEscaped(rawValue, ';')
                    .map { unescapeVCardValue(it).trim() }
                    .filter { it.isNotEmpty() }
                    .joinToString(" ")
                "TITLE" -> title = unescapeVCardValue(rawValue)
                "ADR" -> {
                    val cleaned = splitEscaped(rawValue, ';')
                        .map { unescapeVCardValue(it).trim() }
                        .filter { it.isNotEmpty() }
                        .joinToString(", ")
                    if (cleaned.isNotEmpty()) address = cleaned
                }
                "URL" -> website = rawValue
            }
        }

        val resolvedName = fullName ?: structuredName
        if (listOf(resolvedName, phone, email, org).all { it.isNullOrBlank() }) return null

        return ParsedContent.Contact(
            name = resolvedName,
            phone = phone,
            email = email,
            organization = org,
            title = title,
            address = address,
            website = website
        )
    }

    private fun unescapeVCardValue(value: String): String =
        value.replace("\\n", "\n")
            .replace("\\N", "\n")
            .replace("\\,", ",")
            .replace("\\;", ";")
            .replace("\\\\", "\\")

    private fun parseMeCard(raw: String): ParsedContent.Contact? {
        val body = raw.substring(7)
        val fields = splitEscaped(body, ';')
        var name: String? = null
        var phone: String? = null
        var email: String? = null
        var org: String? = null
        var address: String? = null
        var website: String? = null

        for (field in fields) {
            val colonIdx = findUnescapedChar(field, ':')
            if (colonIdx <= 0) continue
            val key = field.substring(0, colonIdx).uppercase()
            val value = unescapeQrValue(field.substring(colonIdx + 1)).trim()
            if (value.isEmpty()) continue
            when (key) {
                "N" -> {
                    val parts = value.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    name = if (parts.size >= 2) "${parts[1]} ${parts[0]}" else value
                }
                "TEL" -> if (phone == null) phone = value
                "EMAIL" -> if (email == null) email = value
                "ORG" -> org = value
                "ADR" -> address = value.replace(",", ", ")
                "URL" -> website = value
            }
        }
        if (listOf(name, phone, email, org).all { it.isNullOrBlank() }) return null
        return ParsedContent.Contact(
            name = name,
            phone = phone,
            email = email,
            organization = org,
            address = address,
            website = website
        )
    }

    private fun parseGeo(raw: String): ParsedContent.Geo? {
        val withoutScheme = raw.substring(4)
        val coordsPart = withoutScheme.substringBefore('?')
        val queryPart = withoutScheme.substringAfter('?', "")
        val parts = coordsPart.split(',')
        if (parts.size < 2) return null
        val lat = parts[0].trim().toDoubleOrNull() ?: return null
        val lng = parts[1].trim().toDoubleOrNull() ?: return null
        if (!lat.isFinite() || !lng.isFinite()) return null
        if (lat !in -90.0..90.0 || lng !in -180.0..180.0) return null

        val query = queryPart
            .split('&')
            .firstOrNull { it.startsWith("q=", ignoreCase = true) }
            ?.substringAfter('=')
            ?.let(::safeUrlDecode)

        return ParsedContent.Geo(latitude = lat, longitude = lng, query = query)
    }

    private fun parseSms(raw: String): ParsedContent.Sms? {
        val lower = raw.lowercase()
        if (lower.startsWith("smsto:")) {
            val rest = raw.substring(6)
            val colonIdx = rest.indexOf(':')
            return if (colonIdx >= 0) {
                val number = rest.substring(0, colonIdx).trim()
                val body = rest.substring(colonIdx + 1).trim().ifEmpty { null }
                if (number.isEmpty() && body == null) null else ParsedContent.Sms(number, body)
            } else {
                val number = rest.trim()
                if (number.isEmpty()) null else ParsedContent.Sms(number, null)
            }
        }
        if (lower.startsWith("sms:")) {
            val rest = raw.substring(4)
            val number = rest.substringBefore('?').trim()
            val query = rest.substringAfter('?', "")
            val body = query.split('&')
                .firstOrNull { it.startsWith("body=", ignoreCase = true) }
                ?.substringAfter('=')
                ?.let(::safeUrlDecode)
                ?.ifBlank { null }
            return if (number.isEmpty() && body == null) null else ParsedContent.Sms(number, body)
        }
        return null
    }

    private fun parseMailto(raw: String): ParsedContent.Email? {
        val rest = raw.substring(7)
        val address = rest.substringBefore('?').trim()
        if (!emailRegex.matches(address)) return null
        val query = rest.substringAfter('?', "")
        val params = query.split('&')
            .filter { it.contains('=') }
            .associate {
                val k = it.substringBefore('=').lowercase()
                val v = safeUrlDecode(it.substringAfter('='))
                k to v
            }
        return ParsedContent.Email(
            address = address,
            subject = params["subject"]?.ifBlank { null },
            body = params["body"]?.ifBlank { null }
        )
    }

    private fun parseMatmsg(raw: String): ParsedContent.Email? {
        val body = raw.substring(7)
        val fields = splitEscaped(body, ';')
        var to = ""
        var subject: String? = null
        var content: String? = null
        for (field in fields) {
            val idx = findUnescapedChar(field, ':')
            if (idx <= 0) continue
            val key = field.substring(0, idx).uppercase()
            val value = unescapeQrValue(field.substring(idx + 1))
            when (key) {
                "TO" -> to = value.trim()
                "SUB" -> subject = value.ifBlank { null }
                "BODY" -> content = value.ifBlank { null }
            }
        }
        if (!emailRegex.matches(to)) return null
        return ParsedContent.Email(address = to, subject = subject, body = content)
    }

    fun validateGs1Checksum(code: String, format: BarcodeFormatType): Boolean? {
        if (!format.isProductFormat) return null
        if (!code.all { it.isDigit() }) return false
        return when (format) {
            BarcodeFormatType.EAN_13 -> code.length == 13 && hasValidGs1CheckDigit(code)
            BarcodeFormatType.EAN_8 -> code.length == 8 && hasValidGs1CheckDigit(code)
            BarcodeFormatType.UPC_A -> code.length == 12 && hasValidGs1CheckDigit(code)
            BarcodeFormatType.UPC_E -> {
                if (code.length != 8) return false
                val expandedUpcA = expandUpcEToUpcA(code) ?: return false
                hasValidGs1CheckDigit(expandedUpcA)
            }
            else -> null
        }
    }

    private fun hasValidGs1CheckDigit(code: String): Boolean {
        val digits = code.map { it - '0' }
        val dataDigits = digits.dropLast(1)
        val checkDigit = digits.last()
        var sum = 0
        for (i in dataDigits.indices.reversed()) {
            val positionFromRight = dataDigits.size - i
            val weight = if (positionFromRight % 2 == 1) 3 else 1
            sum += dataDigits[i] * weight
        }
        val expectedCheck = (10 - (sum % 10)) % 10
        return checkDigit == expectedCheck
    }

    /**
     * Expands an 8-digit UPC-E code (numberSystem + 6 compressed digits + checkDigit) to 12-digit UPC-A.
     */
    internal fun expandUpcEToUpcA(upcE: String): String? {
        if (upcE.length != 8 || !upcE.all { it.isDigit() }) return null
        val ns = upcE[0]
        if (ns != '0' && ns != '1') return null
        val d1 = upcE[1]
        val d2 = upcE[2]
        val d3 = upcE[3]
        val d4 = upcE[4]
        val d5 = upcE[5]
        val d6 = upcE[6]
        val check = upcE[7]
        val body = when (d6) {
            '0', '1', '2' -> "$d1$d2${d6}0000$d3$d4$d5"
            '3' -> "$d1$d2${d3}00000$d4$d5"
            '4' -> "$d1$d2$d3${d4}00000$d5"
            else -> "$d1$d2$d3$d4${d5}0000$d6"
        }
        return "$ns$body$check"
    }

    private fun splitEscaped(input: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var escaped = false
        for (ch in input) {
            if (escaped) {
                current.append('\\').append(ch)
                escaped = false
            } else if (ch == '\\') {
                escaped = true
            } else if (ch == delimiter) {
                result.add(current.toString())
                current.clear()
            } else {
                current.append(ch)
            }
        }
        if (escaped) current.append('\\')
        if (current.isNotEmpty()) result.add(current.toString())
        return result
    }

    private fun findUnescapedChar(input: String, target: Char): Int {
        var escaped = false
        for (i in input.indices) {
            val ch = input[i]
            if (escaped) {
                escaped = false
            } else if (ch == '\\') {
                escaped = true
            } else if (ch == target) {
                return i
            }
        }
        return -1
    }

    private fun unescapeQrValue(value: String): String {
        val out = StringBuilder(value.length)
        var i = 0
        while (i < value.length) {
            if (value[i] == '\\' && i + 1 < value.length) {
                out.append(value[i + 1])
                i += 2
            } else {
                out.append(value[i])
                i++
            }
        }
        return out.toString()
    }

    private fun safeUrlDecode(value: String): String =
        runCatching { URLDecoder.decode(value, StandardCharsets.UTF_8.name()) }.getOrDefault(value)
}
