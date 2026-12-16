package com.independentapps.qrscanner.domain.model

enum class AppThemeMode(val displayName: String) {
    SYSTEM("Automático (sistema)"),
    LIGHT("Claro"),
    DARK("Oscuro");

    companion object {
        fun fromStorageName(name: String?): AppThemeMode =
            entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

data class UserPreferences(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val saveHistory: Boolean = true,
    val autoCopy: Boolean = false,
    val vibrateOnScan: Boolean = true,
    val beepOnScan: Boolean = false
)
