package com.independentapps.qrscanner.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.independentapps.qrscanner.BuildConfig
import com.independentapps.qrscanner.domain.model.AppThemeMode
import com.independentapps.qrscanner.domain.model.BarcodeFormatType
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showClearDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Ajustes") })
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Appearance
            SettingsSectionCard(title = "Apariencia") {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Tema de la aplicación",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = prefs.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                label = {
                                    Text(
                                        when (mode) {
                                            AppThemeMode.SYSTEM -> "Sistema"
                                            AppThemeMode.LIGHT -> "Claro"
                                            AppThemeMode.DARK -> "Oscuro"
                                        }
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Scanning behavior
            SettingsSectionCard(title = "Escaneo y respuesta") {
                SettingsToggleRow(
                    title = "Vibración al detectar",
                    subtitle = "Confirmación háptica discreta al leer un código",
                    checked = prefs.vibrateOnScan,
                    onCheckedChange = viewModel::setVibrateOnScan
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                SettingsToggleRow(
                    title = "Sonido al detectar",
                    subtitle = "Emitir un tono corto al completar la lectura",
                    checked = prefs.beepOnScan,
                    onCheckedChange = viewModel::setBeepOnScan
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                SettingsToggleRow(
                    title = "Copiar automáticamente",
                    subtitle = "Copia el resultado al portapapeles tras cada escaneo",
                    checked = prefs.autoCopy,
                    onCheckedChange = viewModel::setAutoCopy
                )
            }

            // Privacy & History
            SettingsSectionCard(title = "Privacidad e historial") {
                SettingsToggleRow(
                    title = "Guardar historial local",
                    subtitle = "Almacena escaneos y QR creados solo en este dispositivo",
                    checked = prefs.saveHistory,
                    onCheckedChange = viewModel::setSaveHistory
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                ListItem(
                    headlineContent = { Text("Eliminar todo el historial") },
                    supportingContent = { Text("Borra permanentemente todos los registros locales") },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Outlined.DeleteForever,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { showClearDialog = true }
                )
            }

            // Help & Info
            SettingsSectionCard(title = "Información y ayuda") {
                ListItem(
                    headlineContent = { Text("Guía de uso y formatos soportados") },
                    supportingContent = { Text("13 formatos QR y códigos de barras compatibles") },
                    leadingContent = { Icon(Icons.AutoMirrored.Outlined.HelpOutline, contentDescription = null) },
                    trailingContent = { Icon(Icons.Outlined.ChevronRight, contentDescription = null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { showHelpDialog = true }
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                ListItem(
                    headlineContent = { Text("Privacidad y tratamiento de datos") },
                    supportingContent = { Text("Procesamiento 100% local, sin cuentas ni servidores") },
                    leadingContent = { Icon(Icons.Outlined.Shield, contentDescription = null) },
                    trailingContent = { Icon(Icons.Outlined.ChevronRight, contentDescription = null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { showPrivacyDialog = true }
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                ListItem(
                    headlineContent = { Text("Versión") },
                    supportingContent = {
                        Text("${BuildConfig.VERSION_NAME} (compilación ${BuildConfig.VERSION_CODE})")
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("¿Limpiar historial completo?") },
            text = { Text("Esta acción eliminará todos los códigos escaneados, generados y favoritos almacenados en el dispositivo.") },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDialog = false
                        viewModel.clearAllHistory()
                        scope.launch { snackbarHostState.showSnackbar("Historial borrado correctamente") }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Borrar todo")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("Cancelar") }
            }
        )
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text("Ayuda y formatos compatibles") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Consejos de escaneo",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "• Mantén el código centrado dentro del marco a una distancia de 15–25 cm.\n• Toca la pantalla para enfocar manualmente si hay poca luz.\n• Activa la linterna en entornos oscuros o usa el botón Galería para leer imágenes guardadas.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Formatos soportados (ML Kit local)",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = BarcodeFormatType.supportedFormats.joinToString(" · ") { it.displayName },
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Seguridad",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Nunca abrimos enlaces ni ejecutamos acciones automáticamente. Revisa siempre el dominio antes de visitar un sitio externo.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) { Text("Cerrar") }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacidad local") },
            text = {
                Text(
                    text = "QR & Barcode Scanner procesa los códigos localmente en tu dispositivo sin necesidad de iniciar sesión.\n\n" +
                        "• El análisis de cámara e imágenes y la generación de QR se ejecutan localmente en el dispositivo.\n" +
                        "• Nuestra aplicación nunca envía el contenido de tus códigos, historial, imágenes ni contraseñas Wi-Fi a servidores externos.\n" +
                        "• La biblioteca Google ML Kit Barcode Scanning (modelo integrado en el dispositivo) puede enviar métricas técnicas anónimas de rendimiento y errores a Google Play Services; nunca transmite el contenido de los códigos.\n" +
                        "• Puedes desactivar el historial o borrar todos tus datos en cualquier momento desde Ajustes.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Entendido") }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle) },
        trailingContent = {
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable { onCheckedChange(!checked) }
    )
}
