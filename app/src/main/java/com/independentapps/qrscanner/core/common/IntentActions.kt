package com.independentapps.qrscanner.core.common

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PersistableBundle
import android.provider.ContactsContract
import android.provider.Settings
import androidx.core.net.toUri
import com.independentapps.qrscanner.domain.model.ParsedContent
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object IntentActions {

    fun copyToClipboard(
        context: Context,
        label: String,
        text: String,
        isSensitive: Boolean = false
    ) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val clip = ClipData.newPlainText(label, text)
        if (isSensitive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clip.description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }
        clipboard.setPrimaryClip(clip)
    }

    fun shareText(context: Context, text: String, chooserTitle: String = "Compartir"): Boolean {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        return startSafely(context, Intent.createChooser(intent, chooserTitle))
    }

    /**
     * Opens ONLY http/https URLs via an explicit user tap. Never called automatically.
     */
    fun openWebUrl(context: Context, url: String): Boolean {
        val trimmed = url.trim()
        val lower = trimmed.lowercase()
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
            return false
        }
        val intent = Intent(Intent.ACTION_VIEW, trimmed.toUri()).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
        }
        return startSafely(context, intent)
    }

    fun dialPhone(context: Context, number: String): Boolean {
        val intent = Intent(Intent.ACTION_DIAL, "tel:${Uri.encode(number.trim())}".toUri())
        return startSafely(context, intent)
    }

    fun sendEmail(context: Context, email: ParsedContent.Email): Boolean {
        val uriBuilder = StringBuilder("mailto:${Uri.encode(email.address.trim())}")
        val params = buildList {
            if (!email.subject.isNullOrBlank()) add("subject=${Uri.encode(email.subject)}")
            if (!email.body.isNullOrBlank()) add("body=${Uri.encode(email.body)}")
        }
        if (params.isNotEmpty()) {
            uriBuilder.append("?").append(params.joinToString("&"))
        }
        val intent = Intent(Intent.ACTION_SENDTO, uriBuilder.toString().toUri())
        return startSafely(context, intent)
    }

    fun sendSms(context: Context, sms: ParsedContent.Sms): Boolean {
        val intent = Intent(Intent.ACTION_SENDTO, "smsto:${Uri.encode(sms.number.trim())}".toUri()).apply {
            if (!sms.message.isNullOrBlank()) {
                putExtra("sms_body", sms.message)
            }
        }
        return startSafely(context, intent)
    }

    fun insertContact(context: Context, contact: ParsedContent.Contact): Boolean {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            type = ContactsContract.Contacts.CONTENT_TYPE
            contact.name?.let { putExtra(ContactsContract.Intents.Insert.NAME, it) }
            contact.phone?.let { putExtra(ContactsContract.Intents.Insert.PHONE, it) }
            contact.email?.let { putExtra(ContactsContract.Intents.Insert.EMAIL, it) }
            contact.organization?.let { putExtra(ContactsContract.Intents.Insert.COMPANY, it) }
            contact.title?.let { putExtra(ContactsContract.Intents.Insert.JOB_TITLE, it) }
            contact.address?.let { putExtra(ContactsContract.Intents.Insert.POSTAL, it) }
        }
        return startSafely(context, intent)
    }

    fun insertPhoneContact(context: Context, number: String): Boolean {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            type = ContactsContract.Contacts.CONTENT_TYPE
            putExtra(ContactsContract.Intents.Insert.PHONE, number.trim())
        }
        return startSafely(context, intent)
    }

    fun openGeoLocation(context: Context, geo: ParsedContent.Geo): Boolean {
        val label = geo.query?.takeIf { it.isNotBlank() }
        val geoUri = if (label != null) {
            "geo:${geo.latitude},${geo.longitude}?q=${geo.latitude},${geo.longitude}(${Uri.encode(label)})"
        } else {
            "geo:${geo.latitude},${geo.longitude}?q=${geo.latitude},${geo.longitude}"
        }
        return startSafely(context, Intent(Intent.ACTION_VIEW, geoUri.toUri()))
    }

    fun searchProductOnline(context: Context, code: String): Boolean {
        val encoded = URLEncoder.encode(code.trim(), StandardCharsets.UTF_8.name())
        return openWebUrl(context, "https://www.google.com/search?q=$encoded")
    }

    fun searchTextOnline(context: Context, query: String): Boolean {
        val encoded = URLEncoder.encode(query.trim().take(200), StandardCharsets.UTF_8.name())
        return openWebUrl(context, "https://www.google.com/search?q=$encoded")
    }

    fun openWifiSettings(context: Context): Boolean =
        startSafely(context, Intent(Settings.ACTION_WIFI_SETTINGS))

    fun openAppSettings(context: Context): Boolean {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        )
        return startSafely(context, intent)
    }

    private fun startSafely(context: Context, intent: Intent): Boolean =
        runCatching {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
}
