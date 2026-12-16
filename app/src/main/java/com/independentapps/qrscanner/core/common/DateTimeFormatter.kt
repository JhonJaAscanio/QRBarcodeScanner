package com.independentapps.qrscanner.core.common

import java.text.DateFormat
import java.util.Date
import java.util.Locale

object DateTimeFormatter {

    private val formatterThreadLocal = object : ThreadLocal<Pair<Locale, DateFormat>>() {
        override fun initialValue(): Pair<Locale, DateFormat> {
            val locale = Locale.getDefault()
            return locale to DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale)
        }
    }

    fun formatTimestamp(timestampMillis: Long): String {
        val currentLocale = Locale.getDefault()
        val cached = formatterThreadLocal.get()
        val formatter = if (cached != null && cached.first == currentLocale) {
            cached.second
        } else {
            DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, currentLocale).also {
                formatterThreadLocal.set(currentLocale to it)
            }
        }
        return formatter.format(Date(timestampMillis))
    }
}
