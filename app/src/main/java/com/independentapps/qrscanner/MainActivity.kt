package com.independentapps.qrscanner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.independentapps.qrscanner.core.navigation.QrScannerAppRoot
import com.independentapps.qrscanner.domain.model.UserPreferences
import com.independentapps.qrscanner.domain.repository.UserPreferencesRepository
import com.independentapps.qrscanner.ui.theme.QrScannerTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var preferencesRepository: UserPreferencesRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs by preferencesRepository.preferences.collectAsStateWithLifecycle(
                initialValue = UserPreferences()
            )
            QrScannerTheme(themeMode = prefs.themeMode) {
                QrScannerAppRoot()
            }
        }
    }
}
