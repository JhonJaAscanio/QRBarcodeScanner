# Informe Final de QA y Preparación para Release — QR & Barcode Scanner (RC 1.0.0)

- **Producto:** QR & Barcode Scanner (Independent Apps Studio | Product 01)
- **Package ID:** `com.independentapps.qrscanner`
- **Versión:** `1.0.0` (`versionCode = 1`)
- **Rama de auditoría:** `release/1.0.0` (creada desde `main` @ `3ed9728553eb5a7bb7bd8f43f27c716ead23fea9`)
- **Fecha de auditoría:** Diciembre de 2026
- **Clasificación final:** **READY WITH MANUAL ACTIONS**

> La aplicación supera todas las validaciones técnicas automatizadas (45/45 pruebas unitarias/Room/Robolectric, Android Lint con 0 errores, compilación Release R8/minify + shrinkResources, APK Release, AAB Release y verificación binaria de alineación de páginas de memoria de 16 KB). Se clasifica como **READY WITH MANUAL ACTIONS** porque faltan acciones que solo puede ejecutar el propietario: configurar su clave de firma de carga (upload keystore) fuera de Git para firmar el AAB, ejecutar `connectedDebugAndroidTest` en un dispositivo físico/emulador conectado y completar los trámites de Google Play Console.

---

## 1. Defectos Encontrados y Corregidos Durante la Auditoría

| # | Severidad | Área | Defecto encontrado | Corrección aplicada |
| :-: | :--- | :--- | :--- | :--- |
| 1 | **Alta** | Privacidad / Data Safety | La auditoría del `AndroidManifest.xml` fusionado reveló que `com.google.mlkit:barcode-scanning:17.3.0` agrega transitivamente `INTERNET`, `ACCESS_NETWORK_STATE` y `com.google.android.datatransport` (Firelog) para telemetría técnica anónima del SDK. La documentación inicial afirmaba ausencia total del permiso `INTERNET`. | Se actualizó el diálogo de privacidad en `SettingsScreen.kt`, `docs/PRIVACY_POLICY.md` y `docs/GOOGLE_PLAY_RELEASE.md` (sección Data Safety) para reflejar con total exactitud el comportamiento real del SDK y el manifiesto fusionado. |
| 2 | **Media** | Escáner / UX | Si la inicialización de CameraX fallaba o el dispositivo no tenía cámara disponible/ocupada, la pantalla podía quedar en negro sin opción de recuperación. | Se añadió estado de error recuperable (`CameraErrorFallback`) con botón **Reintentar cámara** y acceso alternativo a **Galería** en `ScannerScreen.kt`. |
| 3 | **Media** | Parser vCard | En `BarcodeContentParser.parseVCard`, `ORG:Studio\;Pro;Division` dividía por `;` antes de desescapar `\;`, dejando una barra invertida residual (`Studio\ Division`), y no desplegaba líneas continuadas RFC 6350 ni prefijos `TEL;VALUE=URI:tel:`. | Se implementó unfolding RFC 6350, división respetando escapes (`splitEscaped`) y desescapado correcto en `ORG`, `ADR`, `FN` y `TEL`. |
| 4 | **Media** | Códigos de producto | `validateGs1Checksum` validaba `UPC_E` solo por longitud sin expandir a `UPC_A` ni calcular el dígito de control GS1, y retornaba `false` en lugar de `null` para formatos no-producto (p. ej. `CODE_128`). | Se implementó la expansión oficial `expandUpcEToUpcA` + verificación real del dígito de control GS1 y retorno `null` temprano cuando `!format.isProductFormat`. |
| 5 | **Media** | Seguridad URL / Parser | `UrlSafetyAnalyzer` no marcaba explícitamente IPs decimales/hexadecimales ni caracteres bidi/invisibles (`\u202E`). `tel:` y `mailto:` aceptaban valores malformados sin validar estructura mínima. | Se reforzó `UrlSafetyAnalyzer` (IPv6, IPs numéricas/hex, caracteres de control/bidi) y se endureció la validación de `tel:` (3–20 dígitos) y `mailto:`/`MATMSG:` (formato email válido). |
| 6 | **Baja** | Rendimiento / Estabilidad | `FeedbackController` creaba un `Thread` nuevo por cada pitido; `ScanRecordRow` re-parseaba contenido y recreaba `DateFormat` en recomposiciones; `GeneratorViewModel` recalculaba la matriz QR sin debounce al escribir rápido; `GalleryBarcodeScanner` corría I/O en `Dispatchers.Default` sin capturar `OutOfMemoryError`. | Se reemplazó el `Thread` por `Handler(Looper.getMainLooper()).postDelayed`, se agregó `remember(...)` en `ScanRecordRow`, `ThreadLocal` en `DateTimeFormatter`, debounce de `100 ms` en `GeneratorViewModel` y `Dispatchers.IO` + captura de `OutOfMemoryError` en `GalleryBarcodeScanner`. |
| 7 | **Baja** | Android 16 / Lint / Release | `AndroidManifest.xml` declaraba `android:screenOrientation="unspecified"` (advertencia `DiscouragedApi` en Android 16), faltaba `usesCleartextTraffic="false"` y `enableOnBackInvokedCallback="true"`, `file_paths.xml` tenía barra final redundante, `proguard-rules.pro` no eliminaba `Log.v/d/i` y faltaba configuración segura de firma release. | Se limpiaron todas las advertencias de código de Lint (`0` errores, `0` warnings de código/seguridad/Android 16), se añadió `usesCleartextTraffic="false"`, reglas R8 para stripping de logs debug y soporte de firma release mediante `keystore.properties` o variables de entorno sin secretos en Git. |

---

## 2. Auditoría de Seguridad y Privacidad

- **Permisos en manifiesto fuente:** `CAMERA`, `VIBRATE`, `WRITE_EXTERNAL_STORAGE (maxSdkVersion="28")`.
- **Permisos adicionales en manifiesto fusionado Release:** `INTERNET` y `ACCESS_NETWORK_STATE` (inyectados únicamente por `com.google.mlkit:barcode-scanning:17.3.0` -> `com.google.android.datatransport`), además del permiso interno de firma `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`.
- **Tráfico en texto claro:** bloqueado explícitamente (`android:usesCleartextTraffic="false"`).
- **Copia de seguridad en nube:** deshabilitada (`android:allowBackup="false"` y exclusión explícita de Room + DataStore en `backup_rules.xml` y `data_extraction_rules.xml`).
- **Ejecución automática:** bloqueada por diseño. Ninguna URL, teléfono, SMS, correo ni red Wi-Fi se abre o ejecuta automáticamente tras escanear. `IntentActions.openWebUrl` rechaza cualquier esquema distinto de `http://` o `https://`.
- **Portapapeles sensible:** las contraseñas Wi-Fi se marcan con `ClipDescription.EXTRA_IS_SENSITIVE = true` en Android 13+ para evitar exposición en la vista previa del portapapeles del sistema.
- **FileProvider:** configurado con `android:exported="false"`, `grantUriPermissions="true"`, restringido exclusivamente a `cacheDir/shared_qr` y con limpieza automática de archivos temporales previos.
- **Logs en Release:** sin registro de códigos escaneados ni contraseñas en Logcat; regla R8 `-assumenosideeffects` elimina llamadas `Log.v/d/i` en producción.
- **Flag debuggable/testOnly en Release:** verificado en el manifiesto fusionado de Release (`app/build/intermediates/merged_manifest/release/processReleaseMainManifest/AndroidManifest.xml`) — ausentes ambos flags.

---

## 3. Auditoría de Compatibilidad de Páginas de Memoria de 16 KB (Evidencia Binaria)

Inspección directa de encabezados ELF (`PT_LOAD p_align`) sobre **todas** las bibliotecas nativas `.so` incluidas en `app-release-unsigned.apk` y `app-release.aab`, más validación oficial con `zipalign -c -P 16 -v 4` de Android SDK Build-Tools `36.0.0`:

| Biblioteca nativa (64-bit `arm64-v8a` y `x86_64`) | ELF `PT_LOAD p_align` | `zipalign -c -P 16` | Estado 16 KB |
| :--- | :--- | :--- | :---: |
| `libbarhopper_v3.so` (ML Kit 17.3.0) | `[16384, 16384, 16384]` | `OK` | **Compatible** |
| `libimage_processing_util_jni.so` (CameraX 1.4.2) | `[16384, 16384, 16384]` | `OK` | **Compatible** |
| `libsurface_util_jni.so` (CameraX 1.4.2) | `[16384, 16384]` | `OK` | **Compatible** |
| `libdatastore_shared_counter.so` (DataStore 1.1.7) | `[16384, 16384, ...]` | `OK` | **Compatible** |
| `libandroidx.graphics.path.so` (Compose/AndroidX) | `[16384, 16384, 16384]` | `OK` | **Compatible** |

Resultado global de `zipalign -c -P 16 -v 4 app-release-unsigned.apk`: **`Verification successful`**.

---

## 4. Artefactos Compilados y Checksums SHA-256

| Artefacto | Ruta local | Tamaño | SHA-256 | Firma |
| :--- | :--- | :---: | :--- | :--- |
| **APK Release** | `app/build/outputs/apk/release/app-release-unsigned.apk` | `22.98 MB` (`24,094,032` bytes) | `1279CA6F6987DC1B020D1A75A2A37B2C505A0112FC43320C76F1068F057E809F` | Sin firmar (pendiente keystore local) |
| **AAB Release** | `app/build/outputs/bundle/release/app-release.aab` | `15.04 MB` (`15,772,352` bytes) | `6783225D201D2EFDB60E7FFCFA9C7BAFB341236F9B3A04D670FD533E86928B28` | Sin firmar (pendiente keystore local) |
| **APK Debug** | `app/build/outputs/apk/debug/app-debug.apk` | `43.19 MB` (`45,285,104` bytes) | `CB7B0612B5C19997AF4E43CDF4B1BD71D0197762E43D5F352AE54B42261D2679` | Firma debug |
| **APK AndroidTest** | `app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk` | `0.96 MB` (`1,004,444` bytes) | `72B964619E9572362D80F59B61BD7CBBAEA54C10E4D9C6C20AE2F64AFAEC9F23` | Firma debug |

---

## 5. Pruebas Pendientes de Validación Física / Acciones del Propietario

1. **Firma de producción:** crear la clave de carga local (`.jks`) fuera del repositorio, configurar `keystore.properties` (ignorado por Git) o las variables `RELEASE_KEYSTORE_PATH`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS` y `RELEASE_KEY_PASSWORD`, y volver a ejecutar `.\gradlew.bat bundleRelease assembleRelease`.
2. **Validación instrumentada en hardware real (`adb devices` vacío en esta sesión):** conectar un dispositivo Android físico (o AVD con imagen de 16 KB) y ejecutar `.\gradlew.bat connectedDebugAndroidTest`, además de verificar físicamente el APK Release firmado (cámara trasera/frontal, linterna, enfoque, lectura de formatos 1D/2D reales, galería, exportación PNG en MediaStore y compartir por FileProvider).
3. **Google Play Console:** completar ficha de tienda, capturas de pantalla, Data Safety (declarando diagnóstico anónimo de ML Kit), IARC, Play App Signing y prueba cerrada (12 testers durante 14 días continuos si es cuenta personal creada desde noviembre de 2023).
