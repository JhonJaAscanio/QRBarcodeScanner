package com.independentapps.qrscanner.feature.result

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.independentapps.qrscanner.core.common.DateTimeFormatter
import com.independentapps.qrscanner.core.common.IntentActions
import com.independentapps.qrscanner.domain.model.ParsedContent
import com.independentapps.qrscanner.domain.model.UrlSafetyLevel
import com.independentapps.qrscanner.ui.components.EmptyStateView
import com.independentapps.qrscanner.ui.components.iconVector
import com.independentapps.qrscanner.ui.theme.StatusCaution
import com.independentapps.qrscanner.ui.theme.StatusDanger
import com.independentapps.qrscanner.ui.theme.StatusSafe
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ResultScreen(
    onBack: () -> Unit,
    viewModel: ResultViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var pendingUrlConfirmation by remember { mutableStateOf<ParsedContent.Url?>(null) }
    var showWifiShareDialog by remember { mutableStateOf<ParsedContent.Wifi?>(null) }
    var showWifiPassword by remember { mutableStateOf(false) }

    fun notify(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalle del código") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                },
                actions = {
                    val rec = uiState.record
                    if (rec != null) {
                        IconButton(onClick = viewModel::toggleFavorite) {
                            Icon(
                                imageVector = if (rec.isFavorite) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                                contentDescription = if (rec.isFavorite) "Quitar de favoritos" else "Guardar en favoritos",
                                tint = if (rec.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (uiState.isPersisted) {
                            IconButton(onClick = { viewModel.deleteRecord(onBack) }) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Eliminar del historial"
                                )
                            }
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            uiState.notFound || uiState.record == null || uiState.parsedContent == null -> {
                EmptyStateView(
                    icon = Icons.Outlined.WarningAmber,
                    title = "Registro no disponible",
                    subtitle = "El código ya no existe en el historial.",
                    modifier = Modifier.padding(innerPadding)
                )
            }

            else -> {
                val record = uiState.record!!
                val parsed = uiState.parsedContent!!

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Header card with type, format, timestamp
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = parsed.contentType.iconVector(),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = parsed.contentType.displayName,
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Text(
                                        text = DateTimeFormatter.formatTimestamp(record.timestampMillis),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AssistChip(
                                    onClick = {},
                                    label = { Text(record.barcodeFormat.displayName) }
                                )
                                AssistChip(
                                    onClick = {},
                                    label = { Text(record.origin.displayName) }
                                )
                                if (!uiState.isPersisted) {
                                    AssistChip(
                                        onClick = {},
                                        label = { Text("No guardado en historial") }
                                    )
                                }
                            }
                        }
                    }

                    // URL Safety banner if applicable
                    if (parsed is ParsedContent.Url) {
                        UrlSafetyBanner(parsed)
                    }

                    // Structured parsed details card
                    StructuredContentCard(
                        parsed = parsed,
                        showWifiPassword = showWifiPassword,
                        onToggleWifiPassword = { showWifiPassword = !showWifiPassword },
                        onCopyField = { label, value, sensitive ->
                            IntentActions.copyToClipboard(context, label, value, isSensitive = sensitive)
                            notify("$label copiado")
                        }
                    )

                    // Contextual actions
                    Text(
                        text = "Acciones",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    ContextualActionsSection(
                        parsed = parsed,
                        rawContent = record.content,
                        onOpenUrl = { url ->
                            if (url.safetyReport.level == UrlSafetyLevel.DANGEROUS ||
                                url.safetyReport.requiresConfirmation
                            ) {
                                pendingUrlConfirmation = url
                            } else {
                                if (!IntentActions.openWebUrl(context, url.normalizedUrl)) {
                                    notify("No se encontró un navegador compatible.")
                                }
                            }
                        },
                        onCopy = { label, value, sensitive ->
                            IntentActions.copyToClipboard(context, label, value, isSensitive = sensitive)
                            notify("Copiado al portapapeles")
                        },
                        onShareText = { text ->
                            if (!IntentActions.shareText(context, text)) {
                                notify("No se pudo abrir el menú de compartir.")
                            }
                        },
                        onRequestWifiShare = { wifi -> showWifiShareDialog = wifi },
                        onActionFeedback = ::notify
                    )

                    // Raw payload transparency section (masked for Wi-Fi unless revealed)
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Contenido sin procesar",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val displayRaw = if (parsed is ParsedContent.Wifi && !showWifiPassword && !parsed.password.isNullOrEmpty()) {
                                record.content.replace(parsed.password, "••••••••")
                            } else {
                                record.content
                            }
                            SelectionContainer {
                                Text(
                                    text = displayRaw,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = FontFamily.Monospace
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }

    // Security confirmation dialog for suspicious/HTTP/shortened URLs
    pendingUrlConfirmation?.let { url ->
        val isDangerous = url.safetyReport.level == UrlSafetyLevel.DANGEROUS
        AlertDialog(
            onDismissRequest = { pendingUrlConfirmation = null },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = if (isDangerous) StatusDanger else StatusCaution
                )
            },
            title = {
                Text(if (isDangerous) "Enlace bloqueado por seguridad" else "Revisa este enlace antes de abrirlo")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = url.rawUrl,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                    )
                    url.safetyReport.warnings.forEach { warning ->
                        Text(text = "• $warning", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                if (!isDangerous) {
                    Button(
                        onClick = {
                            pendingUrlConfirmation = null
                            if (!IntentActions.openWebUrl(context, url.normalizedUrl)) {
                                notify("No se encontró un navegador compatible.")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = StatusCaution)
                    ) {
                        Text("Abrir de todas formas")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingUrlConfirmation = null }) {
                    Text(if (isDangerous) "Entendido" else "Cancelar")
                }
            }
        )
    }

    // Safe Wi-Fi sharing dialog so user never accidentally leaks Wi-Fi password
    showWifiShareDialog?.let { wifi ->
        AlertDialog(
            onDismissRequest = { showWifiShareDialog = null },
            icon = { Icon(Icons.Outlined.Wifi, contentDescription = null) },
            title = { Text("Compartir red Wi-Fi de forma segura") },
            text = {
                Text("Elige si deseas compartir únicamente el nombre de la red (SSID) o incluir también la contraseña.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showWifiShareDialog = null
                        val safeText = "Red Wi-Fi: ${wifi.ssid}\nSeguridad: ${wifi.securityType.displayName}"
                        IntentActions.shareText(context, safeText, "Compartir nombre de red")
                    }
                ) {
                    Text("Solo nombre (SSID)")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showWifiShareDialog = null
                        val fullText = buildString {
                            appendLine("Red Wi-Fi: ${wifi.ssid}")
                            appendLine("Seguridad: ${wifi.securityType.displayName}")
                            if (!wifi.password.isNullOrBlank()) {
                                append("Contraseña: ${wifi.password}")
                            }
                        }
                        IntentActions.shareText(context, fullText, "Compartir acceso Wi-Fi")
                    }
                ) {
                    Text("Incluir contraseña")
                }
            }
        )
    }
}

@Composable
private fun UrlSafetyBanner(url: ParsedContent.Url) {
    val report = url.safetyReport
    val (accent, title) = when (report.level) {
        UrlSafetyLevel.SAFE -> StatusSafe to "Enlace HTTPS verificado localmente"
        UrlSafetyLevel.CAUTION -> StatusCaution to "Precaución al abrir este enlace"
        UrlSafetyLevel.SUSPICIOUS -> StatusDanger to "Enlace sospechoso detectado"
        UrlSafetyLevel.DANGEROUS -> StatusDanger to "Esquema potencialmente peligroso"
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.12f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (report.level == UrlSafetyLevel.SAFE) Icons.Outlined.Shield else Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = accent
                )
            }
            if (report.warnings.isEmpty()) {
                Text(
                    text = "Nunca abrimos enlaces automáticamente. Revisa el dominio antes de continuar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                report.warnings.forEach { warning ->
                    Text(
                        text = "• $warning",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun StructuredContentCard(
    parsed: ParsedContent,
    showWifiPassword: Boolean,
    onToggleWifiPassword: () -> Unit,
    onCopyField: (label: String, value: String, sensitive: Boolean) -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (parsed) {
                is ParsedContent.Url -> {
                    DetailFieldRow("Dominio", parsed.host ?: "No identificado")
                    HorizontalDivider()
                    DetailFieldRow("URL completa", parsed.normalizedUrl)
                }

                is ParsedContent.Wifi -> {
                    DetailFieldRow("Nombre de red (SSID)", parsed.ssid)
                    HorizontalDivider()
                    DetailFieldRow("Seguridad", parsed.securityType.displayName)
                    if (parsed.isHidden) {
                        HorizontalDivider()
                        DetailFieldRow("Visibilidad", "Red oculta")
                    }
                    if (!parsed.password.isNullOrEmpty()) {
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Contraseña",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (showWifiPassword) parsed.password else "••••••••••••",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace)
                                )
                            }
                            Row {
                                IconButton(onClick = onToggleWifiPassword) {
                                    Icon(
                                        imageVector = if (showWifiPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = if (showWifiPassword) "Ocultar contraseña" else "Mostrar contraseña"
                                    )
                                }
                                IconButton(
                                    onClick = { onCopyField("Contraseña Wi-Fi", parsed.password, true) }
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copiar contraseña")
                                }
                            }
                        }
                    }
                }

                is ParsedContent.Phone -> {
                    DetailFieldRow("Número telefónico", parsed.number)
                }

                is ParsedContent.Email -> {
                    DetailFieldRow("Destinatario", parsed.address)
                    parsed.subject?.let {
                        HorizontalDivider()
                        DetailFieldRow("Asunto", it)
                    }
                    parsed.body?.let {
                        HorizontalDivider()
                        DetailFieldRow("Mensaje", it)
                    }
                }

                is ParsedContent.Sms -> {
                    DetailFieldRow("Destinatario", parsed.number)
                    parsed.message?.let {
                        HorizontalDivider()
                        DetailFieldRow("Mensaje", it)
                    }
                }

                is ParsedContent.Contact -> {
                    val items = listOfNotNull(
                        parsed.name?.let { "Nombre" to it },
                        parsed.organization?.let { "Organización" to it },
                        parsed.title?.let { "Cargo" to it },
                        parsed.phone?.let { "Teléfono" to it },
                        parsed.email?.let { "Correo" to it },
                        parsed.address?.let { "Dirección" to it },
                        parsed.website?.let { "Sitio web" to it }
                    )
                    items.forEachIndexed { index, (label, value) ->
                        if (index > 0) HorizontalDivider()
                        DetailFieldRow(label, value)
                    }
                }

                is ParsedContent.Geo -> {
                    DetailFieldRow("Latitud", parsed.latitude.toString())
                    HorizontalDivider()
                    DetailFieldRow("Longitud", parsed.longitude.toString())
                    parsed.query?.let {
                        HorizontalDivider()
                        DetailFieldRow("Etiqueta", it)
                    }
                }

                is ParsedContent.Product -> {
                    DetailFieldRow("Código de producto", parsed.code)
                    HorizontalDivider()
                    DetailFieldRow("Estándar", parsed.format.displayName)
                    parsed.isChecksumValid?.let { valid ->
                        HorizontalDivider()
                        DetailFieldRow(
                            "Dígito de control GS1",
                            if (valid) "Válido" else "No coincide"
                        )
                    }
                }

                is ParsedContent.Text -> {
                    DetailFieldRow("Texto detectado", parsed.text)
                }
            }
        }
    }
}

@Composable
private fun DetailFieldRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SelectionContainer {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ContextualActionsSection(
    parsed: ParsedContent,
    rawContent: String,
    onOpenUrl: (ParsedContent.Url) -> Unit,
    onCopy: (label: String, value: String, sensitive: Boolean) -> Unit,
    onShareText: (String) -> Unit,
    onRequestWifiShare: (ParsedContent.Wifi) -> Unit,
    onActionFeedback: (String) -> Unit
) {
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        when (parsed) {
            is ParsedContent.Url -> {
                Button(
                    onClick = { onOpenUrl(parsed) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Abrir en navegador")
                }
            }

            is ParsedContent.Wifi -> {
                if (!parsed.password.isNullOrEmpty()) {
                    Button(
                        onClick = { onCopy("Contraseña Wi-Fi", parsed.password, true) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Copiar contraseña")
                    }
                }
                FilledTonalButton(
                    onClick = {
                        if (!IntentActions.openWifiSettings(context)) {
                            onActionFeedback("No se pudieron abrir los ajustes Wi-Fi.")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Wifi, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Abrir ajustes de Wi-Fi")
                }
            }

            is ParsedContent.Phone -> {
                Button(
                    onClick = {
                        if (!IntentActions.dialPhone(context, parsed.number)) {
                            onActionFeedback("No se encontró aplicación de teléfono.")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Llamar / Marcar")
                }
                FilledTonalButton(
                    onClick = {
                        if (!IntentActions.insertPhoneContact(context, parsed.number)) {
                            onActionFeedback("No se encontró aplicación de contactos.")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Guardar contacto")
                }
            }

            is ParsedContent.Email -> {
                Button(
                    onClick = {
                        if (!IntentActions.sendEmail(context, parsed)) {
                            onActionFeedback("No se encontró aplicación de correo.")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Abrir app de correo")
                }
            }

            is ParsedContent.Sms -> {
                Button(
                    onClick = {
                        if (!IntentActions.sendSms(context, parsed)) {
                            onActionFeedback("No se encontró aplicación de mensajería.")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Enviar SMS")
                }
            }

            is ParsedContent.Contact -> {
                Button(
                    onClick = {
                        if (!IntentActions.insertContact(context, parsed)) {
                            onActionFeedback("No se encontró aplicación de contactos.")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Guardar contacto")
                }
                if (!parsed.phone.isNullOrBlank()) {
                    FilledTonalButton(
                        onClick = { IntentActions.dialPhone(context, parsed.phone) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Marcar teléfono")
                    }
                }
            }

            is ParsedContent.Geo -> {
                Button(
                    onClick = {
                        if (!IntentActions.openGeoLocation(context, parsed)) {
                            onActionFeedback("No se encontró aplicación de mapas.")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Abrir en mapas")
                }
            }

            is ParsedContent.Product -> {
                Button(
                    onClick = {
                        if (!IntentActions.searchProductOnline(context, parsed.code)) {
                            onActionFeedback("No se encontró navegador para buscar el producto.")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Buscar producto en la web")
                }
            }

            is ParsedContent.Text -> {
                FilledTonalButton(
                    onClick = {
                        if (!IntentActions.searchTextOnline(context, parsed.text)) {
                            onActionFeedback("No se encontró un navegador.")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Buscar en la web")
                }
            }
        }

        // Standard universal copy + share row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    val valueToCopy = when (parsed) {
                        is ParsedContent.Wifi -> "SSID: ${parsed.ssid}" +
                            (parsed.password?.let { "\nContraseña: $it" } ?: "")
                        is ParsedContent.Phone -> parsed.number
                        is ParsedContent.Email -> parsed.address
                        is ParsedContent.Product -> parsed.code
                        else -> rawContent
                    }
                    onCopy(parsed.contentType.displayName, valueToCopy, parsed is ParsedContent.Wifi)
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Copiar")
            }

            OutlinedButton(
                onClick = {
                    if (parsed is ParsedContent.Wifi) {
                        onRequestWifiShare(parsed)
                    } else {
                        onShareText(rawContent)
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Compartir")
            }
        }
    }
}
