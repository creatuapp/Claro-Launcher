# Cómo generar e instalar el APK de ClaroHogar

La configuración de `app/build.gradle.kts` ya está lista para compilar tanto **APK instalables** como **Android App Bundles (AAB)** (`applicationId = "com.aistudio.clarohogar.vktqmn"`, `minSdk = 24`, `targetSdk = 37`). No modifiques los bloques `signingConfigs` ni `buildTypes` para mantener la compatibilidad con AI Studio y las actualizaciones.

---

## Opción 1: Descargar el APK automáticamente desde GitHub (Recomendada)

Este proyecto incluye el flujo automático `.github/workflows/build-apk.yml`:

1. Sincroniza el proyecto con tu repositorio de **GitHub**.
2. Abre tu repositorio en GitHub y entra a la pestaña **Actions**.
3. Selecciona el flujo **Generar APK de ClaroHogar** (se ejecuta solo al sincronizar, o puedes tocar **Run workflow** para iniciarlo manualmente).
4. Cuando termine (marca verde ✓), entra en la ejecución y baja hasta la sección **Artifacts**.
5. Descarga **ClaroHogar-APK**, descomprime el `.zip` y encontrarás `app-debug.apk` listo para instalar en tu celular Android.

---

## Opción 2: Generar el APK directamente desde Google AI Studio

1. Abre el menú de configuración (**Settings**) en la parte superior del proyecto en AI Studio.
2. Selecciona la opción para generar/exportar **APK** (para instalar directo en tu teléfono) o **AAB** (para publicar en Google Play).

---

## Opción 3: Compilar en tu computadora (Android Studio o terminal)

### Requisitos previos
- **Java JDK 21** (o Android Studio actualizado).
- **Android SDK** con la plataforma **API 37**.

### Paso 1: Crear `debug.keystore` local (solo la primera vez tras clonar de GitHub)
El archivo `debug.keystore` no se sube a GitHub por seguridad (`.gitignore`), pero `app/build.gradle.kts` lo utiliza para firmar compilaciones `debug`. Ejecuta este comando en la carpeta raíz del proyecto:

```bash
keytool -genkeypair -v -keystore debug.keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
```

### Paso 2: Generar el APK instalable
- **Desde Android Studio:** menú **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
- **Desde terminal:**
  ```bash
  ./gradlew :app:assembleDebug
  ```
  El archivo generado quedará en:
  `app/build/outputs/apk/debug/app-debug.apk`

### Paso 3 (Opcional): Generar APK o AAB firmado de producción (Release)
Crea tu llave de firma `my-upload-key.jks` (con alias `upload`) y define las variables de entorno antes de compilar:

```bash
export KEYSTORE_PATH="$(pwd)/my-upload-key.jks"
export STORE_PASSWORD="TU_CLAVE_KEYSTORE"
export KEY_PASSWORD="TU_CLAVE_ALIAS"

# Para APK firmado:
./gradlew :app:assembleRelease

# Para AAB (Google Play):
./gradlew :app:bundleRelease
```

Los archivos quedarán en:
- `app/build/outputs/apk/release/app-release.apk`
- `app/build/outputs/bundle/release/app-release.aab`

---

## Cómo instalar el APK en un teléfono Android

1. Copia `app-debug.apk` al teléfono (por USB, Google Drive, correo o WhatsApp).
2. Toca el archivo desde el gestor de archivos del teléfono.
3. Si Android lo solicita, activa **"Permitir instalar aplicaciones desconocidas"** para esa app y confirma **Instalar**.
4. Al abrir **ClaroHogar**, puedes ir a **Perfiles → Elegir ClaroHogar como inicio** para fijarla como pantalla principal del dispositivo.
