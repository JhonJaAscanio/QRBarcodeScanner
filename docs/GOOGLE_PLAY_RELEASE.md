# Preparación Comercial y Cumplimiento Google Play — QR & Barcode Scanner (RC 1.0.0)

## 1. Identidad del Producto y Estrategia ASO

| Campo | Valor |
| :--- | :--- |
| **Nombre definitivo sugerido** | **QR & Barcode Scanner** *(alternativa diferenciada: **QR & Barcode Scanner — Local**)* |
| **Application ID único** | `com.independentapps.qrscanner` |
| **VersionCode / VersionName** | `1` / `1.0.0` |
| **Categoría recomendada** | **Herramientas** (`Tools`) |
| **Clasificación de contenido esperada (IARC)** | Para todos (`Everyone` / `PEGI 3`) |
| **Compatibilidad SDK** | `minSdk = 24` (Android 7.0) · `targetSdk = 36` (Android 16) · `compileSdk = 36` |
| **Compatibilidad 16 KB** | **Verificada** en APK y AAB Release (`PT_LOAD p_align = 16384` + `zipalign -c -P 16` = `Verification successful`) |
| **Publicidad en v1.0.0** | **No contiene anuncios** (marcar *No* en la declaración de anuncios de Play Console para `1.0.0`) |
| **Acceso a la app (App Access)** | **Todas las funciones disponibles sin acceso restringido** (sin login ni cuentas) |

### Palabras clave ASO objetivo
- **Español:** escáner qr, lector qr, código de barras, leer qr, crear código qr, generador qr, qr wifi, escáner sin internet, lector ean, escanear imagen galería.
- **Inglés:** qr scanner, barcode scanner, qr code reader, qr generator, offline qr scanner, wifi qr code, barcode reader, scan qr from gallery.

### Propuesta de Icono Comercial (implementado en vectores adaptativos)
- **Concepto:** marco visor de precisión en verde azulado (`#2DD4BF`) con módulos QR geométricos limpios en blanco (`#F8FAFC`) y línea de lectura horizontal sobre fondo pizarra profundo (`#0F172A` / `#132238`).
- **Archivos incluidos:** `res/drawable/ic_launcher_background.xml`, `res/drawable/ic_launcher_foreground.xml`, `res/mipmap-anydpi-v26/ic_launcher*.xml` (con capa `<monochrome>` para iconos temáticos de Android 13–16) y fallback vectorial en `res/mipmap-anydpi/` para Android 7.0–7.1.
- **Pendiente de diseño para Play Console:** exportar versión PNG de alta resolución `512×512 px` (sin transparencia) y gráfico de funciones `1024×500 px`.

---

## 2. Textos de Ficha en Google Play (Honestos y sin Afirmaciones Inventadas)

### Español (`es-ES` / `es-419`)

**Descripción corta (77 / 80 caracteres):**
> Escáner rápido y privado de códigos QR y barras, generador QR y 100% offline.

**Descripción larga:**
> Escanea y crea códigos QR y códigos de barras de forma rápida, clara y con procesamiento local en tu dispositivo.
>
> **QR & Barcode Scanner** ofrece una interfaz limpia, moderna y centrada en la velocidad y la privacidad, sin cuentas obligatorias ni envío de tus códigos a servidores propios.
>
> **Escáner rápido y preciso**
> • Lectura en tiempo real con enfoque automático, toque para enfocar, linterna, cambio de cámara y control de pausa/reanudación.
> • Escaneo directo desde fotografías usando el selector seguro del sistema Android (sin pedir acceso completo a tu almacenamiento).
> • Prevención automática de lecturas duplicadas consecutivas y confirmación háptica o sonora configurable.
> • Compatible con 13 formatos: QR Code, EAN-13, EAN-8, UPC-A, UPC-E, Code 128, Code 39, Code 93, ITF, Codabar, Data Matrix, PDF417 y Aztec.
>
> **Interpretación inteligente y seguridad primero**
> • Reconoce enlaces web, redes Wi-Fi, contactos (vCard / MECARD), teléfonos, correos electrónicos, SMS, ubicaciones geográficas y códigos de producto (con validación de dígito de control GS1).
> • Nunca abre enlaces ni ejecuta acciones automáticamente. Incluye alertas locales ante enlaces HTTP sin cifrar, direcciones IP, dominios Punycode, acortadores o esquemas peligrosos.
> • Ocultación visual de contraseñas Wi-Fi, copia protegida en Android 13+ y opción para compartir redes sin revelar la contraseña.
>
> **Creador de códigos QR personalizable**
> • Genera códigos QR para texto, enlaces, Wi-Fi, contactos, teléfono, correo y SMS.
> • Personaliza colores, resolución PNG (512, 1024 o 1536 px) y nivel de corrección de errores (L, M, Q, H).
> • Evaluación automática de contraste y verificación de legibilidad antes de guardar o compartir.
>
> **Historial, favoritos y control total**
> • Busca y filtra códigos escaneados y generados por tipo u origen.
> • Marca favoritos para acceso inmediato.
> • Desactiva el guardado de historial o bórralo por completo cuando quieras.
> • Tema claro, oscuro o automático del sistema.

### Inglés (`en-US`)

**Short description (76 / 80 characters):**
> Fast, private QR & barcode scanner and custom QR generator. Works offline.

**Full description:**
> Scan and generate QR codes and barcodes quickly, safely, and with on-device processing.
>
> **QR & Barcode Scanner** delivers a clean, modern experience focused on speed and privacy—no account required and your scanned codes are never uploaded by our app.
>
> **Fast On-Device Scanner**
> • Real-time scanning with autofocus, tap-to-focus, flashlight, camera switch, pause/resume, and duplicate read protection.
> • Scan QR codes and barcodes from images using Android's system Photo Picker (no broad media storage permission required).
> • Supports 13 formats: QR Code, EAN-13, EAN-8, UPC-A, UPC-E, Code 128, Code 39, Code 93, ITF, Codabar, Data Matrix, PDF417, and Aztec.
>
> **Safe Result Actions**
> • Parses URLs, Wi-Fi networks, vCard/MECARD contacts, phone numbers, emails, SMS, geographic locations, and product barcodes with GS1 check-digit validation.
> • Never opens links automatically; displays local warnings for HTTP links, IP hosts, Punycode domains, URL shorteners, and dangerous schemes.
>
> **Customizable QR Generator**
> • Create QR codes for text, URLs, Wi-Fi, contacts, phone, email, and SMS.
> • Customize colors, PNG size (512 / 1024 / 1536 px), and error correction levels (L/M/Q/H) with contrast warnings and automatic readability verification.

---

## 3. Checklist de Seguridad de Datos (Google Play Data Safety)

Basado en la auditoría real del código fuente y del `AndroidManifest.xml` fusionado de Release:

| Pregunta de Google Play Data Safety | Respuesta recomendada | Base técnica auditada |
| :--- | :--- | :--- |
| ¿La app recopila o comparte datos del usuario? | **Sí (únicamente diagnósticos técnicos anónimos del SDK Google ML Kit)** | El código de la app **no recopila ni transmite nada**. Sin embargo, `com.google.mlkit:barcode-scanning:17.3.0` incluye `com.google.android.datatransport` (Firelog) que puede enviar métricas técnicas anónimas del SDK (latencia, errores, inicialización). |
| Tipo de dato a declarar | **Información y rendimiento de la aplicación -> Diagnósticos** | Recopilado automáticamente por el SDK de ML Kit para funcionalidad y estabilidad; **nunca** incluye contenido de códigos QR/barras, imágenes, historial ni contraseñas Wi-Fi. |
| ¿Se cifran los datos en tránsito? | **Sí** | `android:usesCleartextTraffic="false"` + transporte HTTPS de Google Play Services. |
| ¿Se comparten datos con terceros con fines publicitarios? | **No** | Sin SDKs de publicidad ni analítica de terceros en `1.0.0`. |
| ¿Se recopila ubicación, contactos, fotos o contenido escaneado? | **No** | Todo el procesamiento de cámara/galería y el almacenamiento Room/DataStore son 100% locales en el dispositivo. |

---

## 4. Plan de Capturas de Pantalla (1080×1920 px — Teléfono + Tablet 7"/10" opcional)

1. **Escáner en vivo:** visor limpio con insignia local, controles de linterna, cambio de cámara y botón Galería.
2. **Detalle de resultado y seguridad:** URL con insignia de seguridad o red Wi-Fi con contraseña protegida y acciones contextuales.
3. **Creador de QR personalizado:** vista previa en tiempo real, validación de legibilidad/contraste y exportación PNG.
4. **Historial con búsqueda y filtros:** lista filtrada por tipo y origen.
5. **Favoritos:** códigos destacados listos para copiar o compartir.
6. **Ajustes en tema oscuro:** control de privacidad, historial, tema y guía de 13 formatos.

---

## 5. Firma de Producción Reproducible (Sin Secretos en Git)

`app/build.gradle.kts` soporta firma de producción mediante un archivo local `keystore.properties` (ignorado por `.gitignore`) **o** variables de entorno:

### Opción A — Archivo local `keystore.properties` en la raíz del proyecto (NO versionar)
```properties
storeFile=C:/ruta/segura/fuera-del-repo/qrscanner-upload.jks
storePassword=TU_PASSWORD_KEYSTORE
keyAlias=upload
keyPassword=TU_PASSWORD_KEY
```

### Opción B — Variables de entorno
- `RELEASE_KEYSTORE_PATH`
- `RELEASE_KEYSTORE_PASSWORD`
- `RELEASE_KEY_ALIAS`
- `RELEASE_KEY_PASSWORD`

### Generación del keystore de subida (ejecutar localmente fuera del repositorio)
```powershell
keytool -genkeypair -v -keystore "C:\ruta\segura\qrscanner-upload.jks" -keyalg RSA -keysize 2048 -validity 10000 -alias upload
```

Una vez configurado `keystore.properties` o las variables de entorno, regenera los artefactos firmados con:
```powershell
.\gradlew.bat clean assembleRelease bundleRelease
```

---

## 6. Cumplimiento de Políticas Vigentes de Google Play (2026) y Checklist de Publicación

### Requisitos técnicos ya cumplidos en código
- [x] `targetSdk = 36` (Android 16) — obligatorio desde agosto de 2026 para nuevas apps y actualizaciones en Google Play.
- [x] `minSdk = 24` (Android 7.0) — amplio alcance de dispositivos.
- [x] Compatibilidad con **páginas de memoria de 16 KB** verificada en binario sobre APK y AAB Release (`PT_LOAD = 16384` y `zipalign -c -P 16`).
- [x] Sin restricción fija de orientación (`screenOrientation` eliminado) — cumple adaptación de pantallas grandes / Android 16.
- [x] Uso de **Android Photo Picker** (`PickVisualMedia`) — cumple la política de permisos de fotos/vídeos de Google Play sin solicitar `READ_MEDIA_IMAGES`.
- [x] `usesCleartextTraffic="false"`, `allowBackup="false"`, R8 minification + resource shrinking activos, `debuggable` desactivado en Release.
- [x] Cero secretos, keystores o contraseñas en el repositorio Git.

### Trámites obligatorios del propietario en Google Play Console
- [ ] Generar keystore de subida local y compilar `app-release.aab` firmado (`.\gradlew.bat bundleRelease`).
- [ ] Activar **Play App Signing** al crear la primera versión en Play Console.
- [ ] Publicar `docs/PRIVACY_POLICY.md` en una URL HTTPS pública con correo real de contacto del desarrollador.
- [ ] Ejecutar `.\gradlew.bat connectedDebugAndroidTest` y prueba manual final del APK Release firmado en dispositivo físico (y/o emulador Android 16 de 16 KB).
- [ ] Subir icono `512×512 px`, gráfico de funciones `1024×500 px` y capturas de pantalla reales.
- [ ] Completar cuestionarios de Play Console: **Data Safety** (con diagnóstico anónimo de ML Kit), **Clasificación de contenido (IARC)**, **Público objetivo**, **Acceso a la app** y **Declaración de publicidad (No)**.
- [ ] **Prueba cerrada previa a producción (cuentas personales creadas a partir del 13 de noviembre de 2023):** reclutar al menos **12 testers** (recomendado 15–20 como margen) activos de forma continua durante **14 días** en la pista de prueba cerrada antes de solicitar acceso a producción. *(Cuentas de organización o personales anteriores a esa fecha están exentas).*
