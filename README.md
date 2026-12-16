# QRBarcodeScanner — QR & Barcode Scanner (Independent Apps Studio | Product 01)

Modern Android QR & Barcode Scanner built with Kotlin and Jetpack Compose. Offline scanning, QR generation, history and favorites.

Aplicación Android comercial construida con **Kotlin**, **Jetpack Compose**, **Material 3**, **MVVM**, **CameraX**, **ML Kit Barcode Scanning (on-device)**, **ZXing Core**, **Room**, **DataStore** y **Hilt**.

Funciona **localmente en el dispositivo** para escaneo por cámara, escaneo desde galería y generación de códigos QR personalizados, sin inicio de sesión obligatorio ni transmisión de códigos por parte de la app. *(Ver detalles de telemetría técnica de ML Kit en [docs/PRIVACY_POLICY.md](docs/PRIVACY_POLICY.md)).*

---

## Funcionalidades Principales

- **Escáner en tiempo real (CameraX + ML Kit local):** enfoque automático y toque para enfocar, linterna, cambio de cámara trasera/frontal, pausa/reanudación, prevención de lecturas duplicadas y feedback háptico/acústico configurable.
- **13 formatos soportados:** `QR_CODE`, `EAN_13`, `EAN_8`, `UPC_A`, `UPC_E`, `CODE_128`, `CODE_39`, `CODE_93`, `ITF`, `CODABAR`, `DATA_MATRIX`, `PDF_417`, `AZTEC`.
- **Escaneo desde imágenes:** integrado con el **Photo Picker del sistema Android** (`PickVisualMedia`) sin pedir acceso completo al almacenamiento.
- **Interpretación contextual segura:** URLs (con analizador heurístico offline anti-phishing y confirmación explícita, nunca apertura automática), Wi-Fi (contraseña oculta, copia sensible en Android 13+, compartir seguro con o sin clave), Contactos (vCard 3.0 / MECARD), Teléfono (`ACTION_DIAL`), Correo (`mailto:` / `MATMSG:`), SMS, Ubicación (`geo:`), Códigos de producto (validación de dígito GS1 y búsqueda explícita) y Texto.
- **Generador de QR personalizado:** texto, URL, Wi-Fi, contacto, teléfono, correo y SMS; personalización de colores, tamaño PNG (512 / 1024 / 1536 px) y nivel de corrección de errores (`L`, `M`, `Q`, `H`); evaluación de contraste WCAG y verificación automática de legibilidad antes de guardar PNG o compartir.
- **Historial y Favoritos (Room):** búsqueda en vivo, filtros por tipo de contenido y origen (`Escaneado` / `Generado`), favoritos, eliminación individual con deshacer, limpieza total con confirmación y opción para desactivar el guardado del historial.
- **Ajustes y Privacidad (DataStore):** tema claro/oscuro/sistema, copia automática, vibración, sonido, control de historial y pantalla de ayuda.

---

## Stack y Dependencias Principales

Ver catálogo completo en [`gradle/libs.versions.toml`](gradle/libs.versions.toml):

| Dependencia | Versión | Propósito |
| :--- | :--- | :--- |
| Android Gradle Plugin | `9.0.1` | Compilación Android (Kotlin integrado) |
| Gradle Wrapper | `9.1.0` | Sistema de build compatible con JDK 17–25 |
| Kotlin / Compose Compiler | `2.3.0` | Lenguaje principal y compilador Compose |
| KSP | `2.3.6` | Procesamiento de anotaciones (Room, Hilt) |
| Jetpack Compose BOM | `2026.02.00` | UI declarativa y Material 3 |
| Navigation Compose | `2.9.0` | Navegación inferior de 5 pestañas + detalle |
| Hilt | `2.59.2` | Inyección de dependencias |
| Room | `2.7.2` | Base de datos local de historial y favoritos |
| Jetpack DataStore | `1.1.7` | Preferencias reactivas de usuario |
| CameraX | `1.4.2` | Cámara con gestión de ciclo de vida |
| ML Kit Barcode Scanning | `17.3.0` | Decodificación offline de 13 formatos |
| ZXing Core | `3.5.4` | Generación y verificación inversa de QR |

---

## Cómo Ejecutar y Probar

### Requisitos
- Android Studio (2025/2026+) o JDK 17–25.
- Android SDK Platform 36 y Build-Tools 36.0.0 (`local.properties` configurado con `sdk.dir`).

### Comandos

```powershell
# Ejecutar pruebas unitarias (parser, seguridad URL, generador QR, contraste, deduplicador y Room/Robolectric)
.\gradlew.bat testDebugUnitTest

# Compilar APK de depuración
.\gradlew.bat assembleDebug

# Compilar tests instrumentados
.\gradlew.bat assembleDebugAndroidTest

# Compilar APK Release y Android App Bundle (.aab)
.\gradlew.bat assembleRelease bundleRelease

# Ejecutar análisis estático Lint
.\gradlew.bat lint

# Ejecutar tests instrumentados en dispositivo/emulador conectado
.\gradlew.bat connectedDebugAndroidTest
```

Artefactos generados:
- APK Debug: `app/build/outputs/apk/debug/app-debug.apk`
- APK Release: `app/build/outputs/apk/release/`
- Android App Bundle (Google Play): `app/build/outputs/bundle/release/app-release.aab`

---

## Documentación Adicional

- [Arquitectura técnica](docs/ARCHITECTURE.md)
- [Informe final de QA y Release Readiness (RC 1.0.0)](docs/QA_FINAL_REPORT.md)
- [Resultados detallados de pruebas](docs/TEST_RESULTS.md)
- [Política de privacidad](docs/PRIVACY_POLICY.md)
- [Preparación para Google Play y ASO](docs/GOOGLE_PLAY_RELEASE.md)
