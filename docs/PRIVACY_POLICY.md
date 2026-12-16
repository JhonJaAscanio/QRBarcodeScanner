# Política de Privacidad — QR & Barcode Scanner

**Última actualización:** Diciembre de 2026
**Responsable:** Independent Apps Studio
**Identificador de la aplicación:** `com.independentapps.qrscanner`

## 1. Principio fundamental: privacidad local

**QR & Barcode Scanner** está diseñada para funcionar completamente de manera local en tu dispositivo. No requerimos registro, no creamos perfiles de usuario y no enviamos el contenido de tus códigos escaneados o generados a servidores externos.

## 2. Datos procesados en tu dispositivo

- **Cámara e imágenes seleccionadas:** las imágenes capturadas por la cámara o elegidas manualmente desde el selector de fotografías del sistema se analizan únicamente en memoria local mediante ML Kit integrado en el dispositivo para detectar códigos QR y códigos de barras. Las imágenes no se almacenan ni se transmiten fuera del dispositivo.
- **Historial y favoritos:** si mantienes activada la opción *Guardar historial local*, el contenido de los códigos escaneados o generados, su formato, tipo y fecha se almacenan exclusivamente en la base de datos local (Room) de tu dispositivo. Puedes desactivar esta opción o eliminar todo el historial en cualquier momento desde **Ajustes**.
- **Preferencias de usuario:** tus ajustes de tema, vibración, sonido, copia automática e historial se guardan localmente mediante Jetpack DataStore.
- **Copia de seguridad en la nube:** excluimos explícitamente la base de datos de historial y las preferencias de las copias de seguridad automáticas en la nube (`allowBackup="false"` y reglas `data_extraction_rules`).

## 3. Permisos solicitados

- **Cámara (`CAMERA`):** utilizado únicamente para escanear códigos QR y de barras en tiempo real. Puedes usar el generador de QR y el escaneo desde galería incluso si rechazas este permiso.
- **Vibración (`VIBRATE`):** utilizado únicamente si mantienes activada la confirmación háptica al detectar un código.
- **Almacenamiento en Android 9 o inferior (`WRITE_EXTERNAL_STORAGE`, `maxSdkVersion="28"`):** utilizado solo en dispositivos antiguos para exportar códigos QR en PNG. En Android 10 o superior no se solicita ningún permiso de almacenamiento.
- **Acceso a Internet:** esta versión MVP **no solicita permiso `INTERNET`**. Cuando pulsas manualmente «Abrir en navegador» o «Buscar producto en la web», tu navegador externo abre la dirección elegida por ti bajo su propia política de privacidad.

## 4. Compartición con terceros

No vendemos, alquilamos ni compartimos datos personales con terceros. La aplicación no integra SDKs de rastreo publicitario ni analítica de terceros en su versión inicial.

Si en una versión futura se incorporan anuncios (por ejemplo, Google AdMob), esta política se actualizará antes de su publicación e incluirá los mecanismos de consentimiento exigidos por las normativas aplicables y las políticas de Google Play.

## 5. Control del usuario

En todo momento puedes:
- Desactivar el guardado automático del historial en **Ajustes**.
- Eliminar registros individuales o limpiar el historial completo desde **Historial** o **Ajustes**.
- Revocar el permiso de cámara desde los ajustes del sistema Android.

## 6. Contacto

Para cualquier consulta relacionada con privacidad o soporte técnico, publica un correo de contacto oficial del desarrollador antes de subir la ficha a Google Play Console (por ejemplo: `privacy@independentapps.example.com`).
