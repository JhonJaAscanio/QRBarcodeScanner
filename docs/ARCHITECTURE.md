# Arquitectura Técnica — QR & Barcode Scanner

## 1. Visión General

**QR & Barcode Scanner** está construido en **Kotlin** con **Jetpack Compose**, **Material 3**, **MVVM** y separación clara por capas (`domain`, `data`, `core`, `feature`, `ui`, `di`), priorizando:

1. **Procesamiento 100% local (offline-first):** ni el escaneo por cámara, ni el escaneo desde galería, ni la generación de códigos QR requieren conexión a Internet.
2. **Privacidad verificable:** la aplicación no declara permiso `INTERNET` en el MVP, desactiva `allowBackup` / cloud backup para la base de datos local y marca contraseñas Wi-Fi como contenido sensible al copiarlas al portapapeles (`ClipDescription.EXTRA_IS_SENSITIVE` en Android 13+).
3. **Rendimiento sostenido:** análisis de cámara en un hilo dedicado con `ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST`, deduplicación temporal y liberación automática de CameraX ligada al `LifecycleOwner`.

---

## 2. Estructura de Paquetes (`app/src/main/java/com/independentapps/qrscanner`)

```text
com.independentapps.qrscanner/
├── QrScannerApplication.kt          # Inicialización Hilt (@HiltAndroidApp)
├── MainActivity.kt                  # Single-Activity Compose + tema reactivo
├── core/
│   ├── barcode/                     # Mapeo ML Kit (13 formatos) y escaneo desde galería
│   ├── camera/                      # BarcodeImageAnalyzer para CameraX
│   ├── common/                      # Feedback háptico/sonido, IntentActions, QrImageExporter
│   ├── monetization/                # Contratos desacoplados para futuro AdMob / versión Pro
│   └── navigation/                  # NavHost (5 tabs + ResultScreen) y ResultSessionStore
├── data/
│   ├── local/                       # Room Database, Entity y DAO con índices
│   └── repository/                  # Implementaciones Room y DataStore Preferences
├── di/                              # Módulos Hilt (DatabaseModule, RepositoryBindingsModule)
├── domain/
│   ├── generator/                   # QrPayloadBuilder, QrContrastValidator, QrCodeGenerator
│   ├── model/                       # Modelos puros (ScanRecord, ParsedContent, UserPreferences)
│   ├── parser/                      # BarcodeContentParser (URL, Wi-Fi, vCard, MECARD, etc.)
│   ├── repository/                  # Interfaces de repositorio
│   ├── scanner/                     # ScanDeduplicator con reloj inyectable
│   └── security/                    # UrlSafetyAnalyzer (heurísticas offline anti-phishing)
├── feature/
│   ├── scanner/                     # Cámara en vivo, marco animado, linterna, galería, permisos
│   ├── result/                      # Detalle estructurado, alertas de seguridad y acciones
│   ├── generator/                   # Creador de QR (7 tipos), personalización, contraste, PNG
│   ├── history/                     # Historial buscable y filtrable por tipo/origen
│   ├── favorites/                   # Códigos destacados con búsqueda
│   └── settings/                    # Tema, privacidad, auto-copia, vibración, sonido, ayuda
└── ui/
    ├── theme/                       # Sistema visual Material 3 (Slate & Emerald-Teal)
    └── components/                  # Componentes reutilizables (EmptyStateView, ScanRecordRow)
```

---

## 3. Flujo de Datos

1. **Escaneo en tiempo real (`ScannerScreen` -> `BarcodeImageAnalyzer` -> `ScannerViewModel`):**
   - `ProcessCameraProvider` enlaza `Preview` + `ImageAnalysis` al `LifecycleOwner` activo.
   - `BarcodeImageAnalyzer` decodifica fotogramas en un `SingleThreadExecutor` usando ML Kit (`com.google.mlkit:barcode-scanning`, modelo empaquetado localmente) y cierra siempre `ImageProxy` en `addOnCompleteListener`.
   - `ScanDeduplicator` bloquea lecturas repetidas del mismo `(contenido, formato)` durante una ventana de enfriamiento de 2,5 segundos.
   - `ScannerViewModel` aplica feedback háptico/acústico según DataStore, interpreta el contenido mediante `BarcodeContentParser`, copia automáticamente si el usuario lo activó y persiste en Room solo si `saveHistory = true`. Si el usuario desactivó el historial, usa `ResultSessionStore` en memoria sin exponer datos sensibles en rutas de navegación.

2. **Escaneo desde galería (`PickVisualMedia`):**
   - Usa el **Photo Picker del sistema Android** (`ActivityResultContracts.PickVisualMedia`), eliminando por completo la necesidad de permisos de almacenamiento (`READ_MEDIA_IMAGES` / `READ_EXTERNAL_STORAGE`).

3. **Generación y validación de QR (`GeneratorViewModel`):**
   - `QrPayloadBuilder` valida y escapa caracteres especiales en Wi-Fi (`\;`, `\:`, `\\`), vCard 3.0, URLs, correos, SMS y teléfonos.
   - `QrContrastValidator` calcula el ratio de contraste WCAG 2.1 y advierte ante contraste insuficiente (< 3.5:1) o polaridad invertida.
   - `QrCodeGenerator` genera la matriz mediante ZXing Core y ejecuta `verifyReadable` (decodificación inversa con `MultiFormatReader`) antes de exportar PNG vía `MediaStore` o compartir mediante `FileProvider`.

---

## 4. Formatos Soportados y Limitaciones

### Formatos soportados (ML Kit Barcode Scanning 17.3.0)
- **2D:** `QR_CODE`, `DATA_MATRIX`, `PDF_417`, `AZTEC`.
- **1D (Productos y logística):** `EAN_13`, `EAN_8`, `UPC_A`, `UPC_E`, `CODE_128`, `CODE_39`, `CODE_93`, `ITF`, `CODABAR`.

### Limitaciones documentadas
- **Generación:** el generador crea códigos **QR Code** (los códigos de barras 1D no se generan en el MVP; están previstos como mejora futura).
- **Conexión Wi-Fi automática:** por diseño de seguridad y políticas de Android moderno, la app muestra SSID, seguridad y contraseña protegida con botones de copia segura y acceso a los ajustes Wi-Fi del sistema, evitando permisos de ubicación o modificación forzada de redes.
- **Análisis de URLs sospechosas:** funciona 100% offline mediante heurísticas locales (esquemas peligrosos, HTTP sin cifrar, IPs literales, Punycode `xn--`, credenciales embebidas `@`, acortadores conocidos y exceso de subdominios). No consulta listas remotas en tiempo real para preservar la privacidad offline.

---

## 5. Preparación para Monetización Futura

En `core/monetization/MonetizationContracts.kt` existen las abstracciones `EntitlementRepository` (`FREE` / `PRO`) y `AdPolicyManager` (`HISTORY_BOTTOM_BANNER`, `GENERATOR_BOTTOM_BANNER`). En el MVP ambas usan implementaciones pasivas (`NoOpAdPolicyManager`), asegurando:
- Cero anuncios durante el escaneo activo.
- Cero bloqueos sobre resultados o funciones esenciales.
- Integración futura limpia de AdMob + UMP (consentimiento GDPR/CCPA) y Google Play Billing sin refactorizar pantallas principales.
