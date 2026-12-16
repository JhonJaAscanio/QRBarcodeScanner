# Resultados de Pruebas — QR & Barcode Scanner (RC 1.0.0)

## 1. Comandos de Validación Ejecutados

```powershell
.\gradlew.bat clean testDebugUnitTest lint assembleDebug assembleRelease bundleRelease assembleDebugAndroidTest --no-daemon
```

- **Resultado global:** `BUILD SUCCESSFUL` (`157` tareas completadas, `0` errores de compilación, `0` advertencias del compilador Kotlin/Compose).
- **Dispositivos ADB conectados:** `0` (`adb devices -l` vacío) — por lo tanto `connectedDebugAndroidTest` no pudo ejecutarse en esta sesión y permanece marcado como pendiente.

---

## 2. Suite de Pruebas Unitarias y Robolectric (`45 / 45` Aprobadas)

### Suites Base Existentes (28 tests)

| Clase de prueba | Tests | Fallos | Omitidos | Duración | Cobertura principal |
| :--- | :-: | :-: | :-: | :-: | :--- |
| `BarcodeContentParserTest` | 13 | 0 | 0 | 0.026s | URLs, Wi-Fi escapado/abierto, vCard 3.0, MECARD, `mailto:`, `SMSTO:`, `tel:`, `geo:`, EAN-13 GS1 y entradas malformadas |
| `UrlSafetyAnalyzerTest` | 7 | 0 | 0 | 0.003s | HTTPS, HTTP, IPv4, Punycode, credenciales `@`, acortadores y esquemas peligrosos (`intent:`, `file:`) |
| `QrGeneratorAndValidationTest` | 5 | 0 | 0 | 0.228s | Payloads + round-trip parser, entradas inválidas, contraste WCAG, decodificación inversa ZXing (L/M/Q/H) |
| `ScanDeduplicatorTest` | 2 | 0 | 0 | 0.002s | Supresión de duplicados, ventana de enfriamiento, cambio de contenido, `reset()` y valores vacíos |
| `ScanHistoryDatabaseTest` | 1 | 0 | 0 | 8.893s | Room SQLite en memoria + Robolectric: inserción, orden, búsqueda, filtros, favoritos, borrado individual y limpieza total |

### Nueva Suite QA de Regresión RC 1.0.0 (17 tests nuevos)

| Clase de prueba | Tests | Fallos | Omitidos | Duración | Cobertura principal |
| :--- | :-: | :-: | :-: | :-: | :--- |
| `BarcodeFormatsAndEdgeCasesTest` | 5 | 0 | 0 | 0.007s | Mapeo de los 13 formatos ML Kit, checksum GS1 para EAN-13/EAN-8/UPC-A/UPC-E (expansión real a UPC-A), formatos 1D/2D (`CODE_128`, `CODE_39`, `CODE_93`, `ITF`, `CODABAR`, `DATA_MATRIX`, `PDF_417`, `AZTEC`), Unicode/emojis/multilínea, vCard plegado RFC 6350, teléfonos/emails/geo inválidos y Wi-Fi WPA3 SAE |
| `QrRoundTripAndStressTest` | 4 | 0 | 0 | 1.041s | Round-trip completo con compresión PNG real + decodificador ZXing independiente para los 7 tipos de QR, estrés de texto largo (900 chars) y límite máximo (>2900), dimensión mínima (`128px`) y fuera de rango, matriz de paletas de color + contraste y limpieza de caché temporal PNG |
| `UrlSafetySecurityRegressionTest` | 3 | 0 | 0 | 0.133s | Todos los esquemas peligrosos (`javascript:`, `JaVaScRiPt:`, `file:`, `intent:`, `data:`, `vbscript:`, `content:`), IPv6 `[::1]`, IPs numéricas/hexadecimales, spoofing bidi `\u202E`, subdominios excesivos y bloqueo en `IntentActions.openWebUrl` |
| `HistoryPersistenceAndPreferencesTest` | 3 | 0 | 0 | 0.660s | Persistencia real en disco de Room tras cerrar y reabrir la base de datos, manejo de códigos duplicados, filtros combinados, DataStore Preferences (valores por defecto y actualización completa) y `ResultSessionStore` (modo historial desactivado) |
| `ViewModelStateAndNavigationRegressionTest` | 2 | 0 | 0 | 0.282s | `ResultViewModel` (persistido, transitorio, favorito sobre transitorio, borrado, `notFound`), `HistoryViewModel` (filtros, deshacer borrado), `FavoritesViewModel` y `SettingsViewModel` |

**Total ejecutado:** `45` pruebas · `45` aprobadas · `0` fallos · `0` errores · `0` omitidas.

---

## 3. Pruebas Instrumentadas (`androidTest`)

- **Clases compiladas en `app-debug-androidTest.apk`:**
  1. `QrScannerRoomInstrumentedTest` — persistencia Room en runtime Android.
  2. `QrScannerInstrumentedQaTest` — persistencia en disco tras cierre/reapertura, generación/compresión PNG + decodificación y creación de URI con `FileProvider` en runtime Android.
- **Estado:** Compiladas correctamente (`assembleDebugAndroidTest` = `PASSED`), **pendientes de ejecución** (`connectedDebugAndroidTest`) en un dispositivo físico o emulador.

---

## 4. Resultados de Android Lint (`lintDebug`)

- **Errores bloqueantes:** `0`
- **Advertencias de código / seguridad / Android 16 / rendimiento:** `0` (todas resueltas en RC 1.0.0)
- **Advertencias informativas restantes (`66`):**
  - `UnusedResources`: `30` (recursos de texto preparados en `strings.xml` / `values-en/strings.xml` para migración progresiva de literales UI).
  - `GradleDependency`: `21` y `NewerVersionAvailable`: `13` y `AndroidGradlePluginVersion`: `2` (avisos informativos de nuevas versiones menores/alpha en repositorios Maven; se mantienen deliberadamente versiones estables probadas en conjunto).

---

## 5. Pruebas de Hardware Pendientes de Verificación Técnica Directa

Aunque el propietario confirmó pruebas manuales previas satisfactorias, las siguientes validaciones técnicas quedan documentadas como **no ejecutadas en esta sesión** por ausencia de dispositivo conectado vía ADB:

- Cámara trasera y frontal en vivo, toque para enfocar, linterna, pausa/reanudación, rotación en vivo y recuperación desde segundo plano.
- Lectura física con cámara de cada uno de los 13 formatos (QR y códigos de barras 1D/2D).
- Selección real desde Android Photo Picker (imágenes con QR, barras, sin códigos, corruptas y cancelación).
- Guardado físico en `MediaStore` (`Pictures/QR Barcode Scanner`) y diálogo nativo de compartir (`FileProvider`) sobre el APK Release firmado.
- Reinicio físico del dispositivo verificando persistencia de Room/DataStore.
