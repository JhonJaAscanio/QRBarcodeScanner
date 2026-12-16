package com.independentapps.qrscanner.feature.generator

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.independentapps.qrscanner.domain.generator.QrErrorCorrection
import com.independentapps.qrscanner.domain.generator.QrGeneratorType
import com.independentapps.qrscanner.domain.model.WifiSecurityType
import com.independentapps.qrscanner.ui.theme.StatusCaution
import com.independentapps.qrscanner.ui.theme.StatusDanger
import com.independentapps.qrscanner.ui.theme.StatusSafe

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeneratorScreen(
    viewModel: GeneratorViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is GeneratorEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                is GeneratorEvent.LaunchShareIntent -> runCatching { context.startActivity(event.intent) }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Crear código QR") })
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
            // Content category chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QrGeneratorType.entries.forEach { type ->
                    FilterChip(
                        selected = uiState.selectedType == type,
                        onClick = { viewModel.selectType(type) },
                        label = { Text(type.displayName) }
                    )
                }
            }

            // Dynamic form fields
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GeneratorFormFields(uiState = uiState, viewModel = viewModel)
                }
            }

            // Live QR Preview Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val bitmap = uiState.previewBitmap
                    if (bitmap != null) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            tonalElevation = 2.dp,
                            modifier = Modifier.size(220.dp)
                        ) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Vista previa del código QR",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (uiState.isPreviewVerifiedReadable) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = if (uiState.isPreviewVerifiedReadable) StatusSafe else StatusDanger,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (uiState.isPreviewVerifiedReadable) {
                                    "Legibilidad verificada · Contraste ${"%.1f".format(uiState.contrastAssessment.contrastRatio)}:1"
                                } else {
                                    "No verificable · Aumenta el contraste"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (uiState.isPreviewVerifiedReadable) StatusSafe else StatusDanger
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(190.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.QrCode2,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = uiState.validationMessage ?: "Vista previa en tiempo real",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Contrast warning banner when low contrast or inverted
                    uiState.contrastAssessment.warningMessage?.let { warning ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = (if (uiState.contrastAssessment.isReadable) StatusCaution else StatusDanger).copy(alpha = 0.12f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = if (uiState.contrastAssessment.isReadable) StatusCaution else StatusDanger,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = warning,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Export & Share buttons
                    Button(
                        onClick = viewModel::saveQrToGallery,
                        enabled = uiState.generatedPayload != null && !uiState.isExporting,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Guardar PNG (${uiState.exportSizePx} px)")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = viewModel::shareQrImage,
                            enabled = uiState.generatedPayload != null && !uiState.isExporting,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Compartir")
                        }
                        OutlinedButton(
                            onClick = viewModel::copyPayload,
                            enabled = uiState.generatedPayload != null,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copiar")
                        }
                    }
                }
            }

            // Customization card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Personalización",
                        style = MaterialTheme.typography.titleMedium
                    )

                    ColorSwatchRow(
                        title = "Color del código",
                        presets = QrColorPresets.foregroundPresets,
                        selectedArgb = uiState.foregroundArgb,
                        onSelect = viewModel::selectForegroundColor
                    )

                    ColorSwatchRow(
                        title = "Color de fondo",
                        presets = QrColorPresets.backgroundPresets,
                        selectedArgb = uiState.backgroundArgb,
                        onSelect = viewModel::selectBackgroundColor
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Tamaño de exportación PNG",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            QrColorPresets.sizeOptions.forEach { size ->
                                FilterChip(
                                    selected = uiState.exportSizePx == size,
                                    onClick = { viewModel.selectExportSize(size) },
                                    label = { Text("${size} px") }
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Corrección de errores",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QrErrorCorrection.entries.forEach { level ->
                                FilterChip(
                                    selected = uiState.errorCorrection == level,
                                    onClick = { viewModel.selectErrorCorrection(level) },
                                    label = { Text(level.displayName) }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun GeneratorFormFields(
    uiState: GeneratorUiState,
    viewModel: GeneratorViewModel
) {
    when (uiState.selectedType) {
        QrGeneratorType.TEXT -> {
            OutlinedTextField(
                value = uiState.textInput,
                onValueChange = viewModel::updateTextInput,
                label = { Text("Texto libre") },
                placeholder = { Text("Escribe el texto para tu QR...") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth()
            )
        }

        QrGeneratorType.URL -> {
            OutlinedTextField(
                value = uiState.urlInput,
                onValueChange = viewModel::updateUrlInput,
                label = { Text("Dirección web (URL)") },
                placeholder = { Text("https://ejemplo.com") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth()
            )
        }

        QrGeneratorType.WIFI -> {
            OutlinedTextField(
                value = uiState.wifiSsid,
                onValueChange = viewModel::updateWifiSsid,
                label = { Text("Nombre de la red (SSID)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WifiSecurityType.entries.forEach { sec ->
                    FilterChip(
                        selected = uiState.wifiSecurity == sec,
                        onClick = { viewModel.updateWifiSecurity(sec) },
                        label = { Text(sec.displayName) }
                    )
                }
            }
            if (uiState.wifiSecurity != WifiSecurityType.NOPASS) {
                OutlinedTextField(
                    value = uiState.wifiPassword,
                    onValueChange = viewModel::updateWifiPassword,
                    label = { Text("Contraseña") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.updateWifiHidden(!uiState.wifiHidden) }
            ) {
                Checkbox(
                    checked = uiState.wifiHidden,
                    onCheckedChange = viewModel::updateWifiHidden
                )
                Text("Red oculta", style = MaterialTheme.typography.bodyMedium)
            }
        }

        QrGeneratorType.CONTACT -> {
            OutlinedTextField(
                value = uiState.contactName,
                onValueChange = viewModel::updateContactName,
                label = { Text("Nombre completo *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = uiState.contactPhone,
                onValueChange = viewModel::updateContactPhone,
                label = { Text("Teléfono") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = uiState.contactEmail,
                onValueChange = viewModel::updateContactEmail,
                label = { Text("Correo electrónico") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = uiState.contactOrg,
                onValueChange = viewModel::updateContactOrg,
                label = { Text("Empresa u organización") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        QrGeneratorType.PHONE -> {
            OutlinedTextField(
                value = uiState.phoneInput,
                onValueChange = viewModel::updatePhoneInput,
                label = { Text("Número de teléfono") },
                placeholder = { Text("+34 600 123 456") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )
        }

        QrGeneratorType.EMAIL -> {
            OutlinedTextField(
                value = uiState.emailAddress,
                onValueChange = viewModel::updateEmailAddress,
                label = { Text("Correo destinatario *") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = uiState.emailSubject,
                onValueChange = viewModel::updateEmailSubject,
                label = { Text("Asunto") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = uiState.emailBody,
                onValueChange = viewModel::updateEmailBody,
                label = { Text("Mensaje") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
        }

        QrGeneratorType.SMS -> {
            OutlinedTextField(
                value = uiState.smsNumber,
                onValueChange = viewModel::updateSmsNumber,
                label = { Text("Número destinatario *") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = uiState.smsMessage,
                onValueChange = viewModel::updateSmsMessage,
                label = { Text("Mensaje SMS") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ColorSwatchRow(
    title: String,
    presets: List<ColorPreset>,
    selectedArgb: Int,
    onSelect: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = title, style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            presets.forEach { preset ->
                val isSelected = preset.argb == selectedArgb
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(preset.argb))
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = CircleShape
                        )
                        .clickable { onSelect(preset.argb) }
                )
            }
        }
    }
}
