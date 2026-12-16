# Política de Privacidad — QR & Barcode Scanner

**Última actualización:** Diciembre de 2026
**Responsable:** Independent Apps Studio
**Identificador de la aplicación:** `com.independentapps.qrscanner`

## 1. Principio fundamental: procesamiento local

**QR & Barcode Scanner** está diseñada para que el escaneo de códigos QR/barras y la generación de códigos QR se realicen de forma local en tu dispositivo. No exigimos creación de cuentas, no solicitamos inicio de sesión y nuestra aplicación nunca sube tus códigos escaneados, generados ni tu historial a servidores propios.

## 2. Datos procesados en tu dispositivo

- **Cámara e imágenes seleccionadas:** los fotogramas de cámara y las fotografías elegidas manualmente mediante el selector del sistema Android (`Photo Picker`) se procesan únicamente en memoria local con Google ML Kit Barcode Scanning (modelo integrado en el dispositivo). Las imágenes de cámara no se almacenan ni se envían a ningún servidor.
- **Historial y favoritos:** si mantienes activada la opción *Guardar historial local*, el contenido de los códigos escaneados o generados, su formato, categoría, origen y fecha se guardan exclusivamente en la base de datos local (Room) de tu dispositivo. Puedes desactivar el guardado o borrar todo el historial en cualquier momento desde **Ajustes**.
- **Preferencias de usuario:** los ajustes de tema, vibración, sonido, copia automática e historial se almacenan localmente mediante Jetpack DataStore.
- **Copia de seguridad en la nube:** la base de datos de historial y las preferencias están excluidas explícitamente de las copias de seguridad automáticas en la nube y transferencias (`android:allowBackup="false"`, `backup_rules.xml` y `data_extraction_rules.xml`).
- **Portapapeles:** al copiar contraseñas de redes Wi-Fi en Android 13 o superior, la aplicación marca el contenido como sensible (`EXTRA_IS_SENSITIVE`) para evitar su visualización en notificaciones emergentes del sistema.

## 3. Permisos utilizados

- **Cámara (`CAMERA`):** utilizado únicamente para leer códigos QR y códigos de barras en tiempo real. Si deniegas este permiso, puedes seguir usando el generador de QR y el escaneo desde galería.
- **Vibración (`VIBRATE`):** utilizado únicamente si mantienes activada la confirmación háptica tras una lectura.
- **Almacenamiento en Android 9 o inferior (`WRITE_EXTERNAL_STORAGE`, `maxSdkVersion="28"`):** utilizado solo en dispositivos con Android 7–9 para exportar imágenes PNG. En Android 10–16 no se solicita ningún permiso de almacenamiento.
- **Acceso a red (`INTERNET` y `ACCESS_NETWORK_STATE`, agregados por el SDK de Google ML Kit):** nuestro código de aplicación no realiza peticiones de red ni transmite tus códigos escaneados. Sin embargo, la biblioteca **Google ML Kit Barcode Scanning** incluye componentes de Google Play Services (`com.google.android.datatransport`) que pueden enviar métricas técnicas anónimas de diagnóstico y rendimiento del SDK (por ejemplo, tiempos de inicialización o códigos de error) cifradas en tránsito; **nunca se transmite el contenido de los códigos QR/barras ni las imágenes capturadas**.
- **Acciones externas iniciadas por el usuario:** al pulsar manualmente botones como *Abrir en navegador*, *Buscar producto en la web*, *Abrir en mapas*, *Llamar*, *Correo* o *SMS*, tu dispositivo abre la aplicación externa que tú elijas, sujeta a su propia política de privacidad. Nunca abrimos enlaces automáticamente.

## 4. Compartición de datos y terceros

No vendemos ni alquilamos datos personales. La versión `1.0.0` no incluye publicidad ni SDKs de rastreo publicitario. El único componente externo con capacidad de telemetría técnica es **Google ML Kit Barcode Scanning**, limitado a diagnósticos técnicos anónimos del SDK bajo las políticas de Google.

Si en una versión futura se incorporan anuncios (p. ej. Google AdMob), esta política se actualizará antes de su publicación e incluirá los mecanismos de consentimiento aplicables.

## 5. Control y eliminación de datos

En cualquier momento puedes:
- Desactivar el guardado del historial en **Ajustes**.
- Eliminar registros individuales o borrar permanentemente todo el historial y favoritos desde **Historial** o **Ajustes**.
- Revocar el permiso de cámara desde los ajustes del sistema Android.
- Desinstalar la aplicación para eliminar por completo la base de datos y preferencias locales.

## 6. Contacto

Antes de publicar en Google Play Console, sustituye el correo de contacto por el correo oficial verificado del propietario de la cuenta de desarrollador (ejemplo: `privacy@tudominio.com`).
