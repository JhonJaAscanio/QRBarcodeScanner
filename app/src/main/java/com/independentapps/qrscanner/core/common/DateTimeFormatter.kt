package com.independentapps.qrscanner.core.common

import java.text.DateFormat
import java.util.Date
import java.util.Locale

object DateTimeFormatter {

    fun formatTimestamp(timestampMillis: Long): String {
        val formatter = DateFormat.getDateTimeInstance(
            DateFormat.MEDIUM,
            DateFormat.SHORT,
            Locale.getDefault()
        )
        return formatter.format(Date(timestampMillis))
    }
}
