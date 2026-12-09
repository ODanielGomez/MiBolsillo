# Mi Bolsillo para Android

Este proyecto empaqueta los archivos web de la raíz del repositorio. La app
funciona sin conexión para registrar y consultar datos. En **Ajustes** puedes
importar y guardar copias JSON, o abrir la web para iniciar sesión con Google.
Los comprobantes se comparten como imágenes usando el menú de Android.

## Compilar en GitHub

Incorpora el contenido del ZIP en la raíz del repositorio. El flujo **Compilar APK
de Mi Bolsillo** se activa con los cambios de Android y de los archivos web. Desde
la pestaña **Actions** también puedes ejecutarlo manualmente cuando el flujo esté
en la rama principal. Descarga **MiBolsillo-APK** al final de la ejecución.

## Firma para las actualizaciones

En una compilación de prueba, el flujo genera una clave temporal. Para instalar
una compilación posterior sobre la anterior, configura una clave propia antes
de distribuir la primera APK y reutilízala en todos los builds. El flujo admite
un almacén PKCS12 con alias `mibolsillo` y una sola contraseña. Configura el
almacén codificado en Base64 como secreto `MIBOLSILLO_KEYSTORE_BASE64` y la
contraseña como secreto `MIBOLSILLO_KEYSTORE_PASSWORD`.
