# Preparación Comercial y Google Play — QR & Barcode Scanner

## 1. Identidad del Producto

| Campo | Valor |
| :--- | :--- |
| **Nombre provisional** | QR & Barcode Scanner |
| **Propuestas ASO de marca (opcional)** | *QR & Barcode Scanner: Local*, *ClearScan QR & Barcode*, *SwiftQR — QR & Barcode Scanner* |
| **Application ID único** | `com.independentapps.qrscanner` |
| **VersionCode / VersionName** | `1` / `1.0.0` |
| **Categoría recomendada** | **Herramientas** (`Tools`) |
| **Clasificación de contenido esperada** | Para todos (`Everyone` / `PEGI 3`) |
| **SDK objetivo** | `minSdk = 24` (Android 7.0) · `targetSdk = 36` (Android 16) · `compileSdk = 36` |

---

## 2. Textos de Ficha en Google Play (ASO — sin afirmaciones inventadas)

### Español (`es-ES` / `es-419`)

**Descripción corta (77 / 80 caracteres):**
> Escáner rápido y privado de códigos QR y barras, generador QR y 100% offline.

**Descripción completa:**
> Escanea y crea códigos QR y códigos de barras de forma rápida, clara y totalmente local en tu dispositivo.
>
> **QR & Barcode Scanner** está diseñado para ofrecer una experiencia limpia, rápida y centrada en tu privacidad, sin cuentas obligatorias ni envíos de datos a servidores externos.
>
> **Escáner rápido y preciso (offline)**
> • Lectura en tiempo real con enfoque automático, toque para enfocar, linterna y cambio de cámara.
> • Escaneo directo desde fotografías de tu galería usando el selector seguro del sistema Android.
> • Pausa y reanudación manual con prevención automática de lecturas duplicadas.
> • Compatible con 13 formatos: QR Code, EAN-13, EAN-8, UPC-A, UPC-E, Code 128, Code 39, Code 93, ITF, Codabar, Data Matrix, PDF417 y Aztec.
>
> **Acciones inteligentes y seguridad primero**
> • Detecta enlaces web, redes Wi-Fi, contactos (vCard/MECARD), teléfonos, correos, SMS, ubicaciones y códigos de producto.
> • Nunca abre enlaces automáticamente. Incluye alertas locales para enlaces HTTP sin cifrar, direcciones IP, dominios Punycode o acortadores.
> • Protección visual de contraseñas Wi-Fi y opción para compartir redes sin exponer la clave.
>
> **Creador de códigos QR personalizable**
> • Genera códigos QR para texto, enlaces, Wi-Fi, contactos, teléfono, correo y SMS.
> • Personaliza colores, tamaño PNG (512, 1024 o 1536 px) y nivel de corrección de errores (L, M, Q, H).
> • Validación automática de contraste y verificación de legibilidad antes de guardar o compartir.
>
> **Historial, favoritos y control total**
> • Busca y filtra tus códigos escaneados y generados.
> • Guarda favoritos para acceso inmediato.
> • Desactiva el guardado de historial o bórralo por completo cuando quieras.
> • Tema claro, oscuro o automático del sistema.

### Inglés (`en-US`)

**Short description (76 / 80 characters):**
> Fast, private QR & barcode scanner and custom QR generator. Works offline.

**Full description:**
> Scan and create QR codes and barcodes quickly, safely, and completely offline on your device.
>
> **QR & Barcode Scanner** focuses on speed, clarity, and local privacy—no sign-in required and no external server uploads.
>
> **Fast Offline Scanner**
> • Real-time camera scanning with tap-to-focus, flashlight toggle, camera switch, and pause/resume.
> • Scan QR codes and barcodes from images using Android's system Photo Picker (no broad storage permission needed).
> • Supports 13 formats: QR Code, EAN-13, EAN-8, UPC-A, UPC-E, Code 128, Code 39, Code 93, ITF, Codabar, Data Matrix, PDF417, and Aztec.
>
> **Safe Result Handling**
> • Recognizes URLs, Wi-Fi networks, vCard/MECARD contacts, phone numbers, emails, SMS, geographic locations, and product barcodes.
> • Never opens links automatically; warns locally on suspicious URLs, unencrypted HTTP, IP hosts, Punycode domains, and shortened links.
>
> **Customizable QR Generator**
> • Create QR codes for text, URLs, Wi-Fi, contacts, phone, email, and SMS.
> • Customize colors, PNG resolution, and error correction levels (L/M/Q/H) with contrast warnings and readability verification.

---

## 3. Declaración de Seguridad de Datos (Google Play Data Safety)

| Pregunta de Play Console | Respuesta MVP | Justificación técnica |
| :--- | :--- | :--- |
| ¿La app recopila o comparte datos del usuario? | **No** | Sin permiso `INTERNET`, sin SDK de analítica ni publicidad, procesamiento 100% local con ML Kit empaquetado. |
| ¿Se transmiten datos fuera del dispositivo? | **No** | Toda lectura y persistencia (Room + DataStore) permanece en el almacenamiento privado del dispositivo. |
| ¿El usuario puede eliminar sus datos? | **Sí** | Eliminación individual y botón «Eliminar todo el historial» con confirmación, además de interruptor para desactivar el historial. |

---

## 4. Justificación de Permisos

| Permiso | Nivel | Uso real |
| :--- | :--- | :--- |
| `android.permission.CAMERA` | Runtime | Vista previa y lectura en tiempo real de códigos QR y de barras. Se solicita únicamente al usar el escáner; con pantalla de explicación clara y alternativa de galería si se deniega. |
| `android.permission.VIBRATE` | Normal | Confirmación háptica opcional al detectar un código. |
| `android.permission.WRITE_EXTERNAL_STORAGE` (`maxSdkVersion="28"`) | Legacy API ≤ 28 | Exportación PNG en dispositivos antiguos. En Android 10–16 no se solicita ningún permiso de almacenamiento. |

---

## 5. Plan de Capturas de Pantalla (Play Store — 1080×1920 px)

1. **Escáner en acción:** marco limpio con insignia «100% local», controles de linterna y acceso a galería.
2. **Detalle de resultado seguro:** ejemplo de URL o red Wi-Fi mostrando alerta/verificación y acciones contextuales.
3. **Generador QR personalizado:** selector de tipo, vista previa en vivo con verificación de contraste y exportación PNG.
4. **Historial con búsqueda y filtros:** registros ordenados con chips de filtro por tipo y origen.
5. **Favoritos:** acceso rápido a códigos importantes.
6. **Ajustes y privacidad:** tema oscuro, control de historial y guía de formatos compatibles.

---

## 6. Cumplimiento de Políticas Google Play (2026) y Checklist Pre-Publicación

### Requisitos técnicos verificados
- [x] `targetSdk = 36` (Android 16) — obligatorio para nuevas apps en Google Play en 2026.
- [x] `minSdk = 24` — amplia compatibilidad de dispositivos.
- [x] Photo Picker del sistema (`PickVisualMedia`) — cumple la política restrictiva de permisos de fotos/vídeos de Google Play.
- [x] Sin claves privadas, keystores ni secretos en el repositorio (`.gitignore` bloquea `*.jks`, `*.keystore`, `keystore.properties`).
- [x] Minificación R8 y reducción de recursos configuradas en `buildTypes.release`.
- [x] Política de privacidad redactada en `docs/PRIVACY_POLICY.md`.
- [x] Icono adaptativo vectorial configurado (`mipmap-anydpi-v26` + fallback `mipmap-anydpi`).

### Verificaciones y acciones humanas pendientes antes de publicar
- [ ] **Verificar alineación ELF de 16 KB en AAB/APK de release** (`libbarhopper_v3.so` de ML Kit 17.3.0) antes de subir a Play Console; si Play Console marcara incompatibilidad 16 KB en `barcode-scanning:17.3.0`, evaluar actualización de ML Kit o variante Play Services documentando el impacto offline.
- [ ] **Crear keystore de subida (upload key)** de forma segura fuera del repositorio y configurar firma de release + Play App Signing.
- [ ] **Generar Android App Bundle firmado (`.aab`)** con `./gradlew bundleRelease`.
- [ ] **Publicar la Política de Privacidad en una URL HTTPS pública** (con correo real de soporte del estudio).
- [ ] **Capturar screenshots reales y gráfico de funciones (1024×500 px)** en un dispositivo físico o emulador.
- [ ] **Completar pruebas en dispositivo físico** (cámara trasera/frontal, linterna, enfoque, galería, escaneo real de los 13 formatos, exportación PNG en Android 10–16).
- [ ] **Completar cuestionarios de Play Console** (Clasificación IARC, Seguridad de Datos, Público Objetivo y Pruebas cerradas de 14 días si aplica a cuenta personal nueva).
