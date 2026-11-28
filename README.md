# HyperIsland Pro+

Aplicación **Android nativa** (Kotlin + Jetpack Compose, sin WebView, HTML ni JavaScript) que implementa una Isla Dinámica estilo Apple iOS adaptada al **Xiaomi Redmi Note 13 Pro+ 5G (`zircon`)** con **HyperOS 3 sobre Android 16 (API 36)**.

> **Nota de verificación:** el proyecto y el APK se compilan y verifican con el SDK 36 de Android, `lintDebug`, pruebas unitarias JVM, `aapt2`, `apksigner`, `zipalign` y `unzip -t`. No afirmamos haber ejecutado la app en un teléfono físico Redmi Note 13 Pro+ 5G si no se ha probado directamente en dicho hardware.

## Especificaciones técnicas

| Componente | Valor |
| --- | --- |
| `applicationId` | `com.hyperisland.redminote13proplus` |
| Versión | `3.1.0` (`versionCode = 4`) |
| `compileSdk` / `targetSdk` | `36` (Android 16) |
| `minSdk` | `31` (Android 12) |
| Android Gradle Plugin | `8.13.2` |
| Gradle Wrapper | `8.14.3` |
| Kotlin + Compose Compiler | `2.2.21` |
| Jetpack Compose BOM | `2025.11.01` |
| JDK | `17` |

## Características principales

- **Apariencia AMOLED puro (`#000000`)**: bordes redondeados, borde OLED sutil opcional para legibilidad sobre cabeceras claras y oscuras, y modo permanente activable desde los ajustes.
- **Editor en tiempo real**: ajusta posición vertical `Y`, horizontal `X`, ancho, alto y radio de esquina con aplicación inmediata sobre la superposición y botón para restablecer la calibración centrada (`X = 0 dp`) del Redmi Note 13 Pro+ 5G.
- **Gestos estilo Apple**:
  - **1 toque**: expande la actividad en vivo.
  - **Doble toque**: abre la aplicación activa (prefiere el `contentIntent` real de la notificación y usa el launcher como alternativa compatible con Android 14–16).
  - **Toque fuera de la Isla**: contrae la expansión automáticamente mediante `FLAG_WATCH_OUTSIDE_TOUCH` (`ACTION_OUTSIDE`) sin bloquear toques hacia la app inferior. No incluye botón «Contraer» ni «Minimizar».
- **Dual Split-Pill**: dos cápsulas independientes para mostrar dos actividades simultáneas conservando título, paquete, `PendingIntent` y acciones de ambas al alternar o cerrar una.
- **Actividades en vivo reales**:
  - Música (`MediaSession` / `MediaController` + `MediaStyle`, estado de reproducción real y controles).
  - Llamadas (controles para contestar/colgar).
  - Mensajes (WhatsApp, Telegram, SMS, etc., banner transitorio de 6 s).
  - Temporizador y cronómetro (cuenta regresiva/progresiva en vivo cuando la notificación incluye cronómetro).
  - Navegación (Google Maps, Waze, `CATEGORY_NAVIGATION`).
  - Carga HyperCharge (porcentaje real + potencia **estimada** claramente etiquetada como `(est.)` a partir de `BatteryManager`; no inventa telemetría).
  - Auriculares Bluetooth (detectados con `AudioManager.AudioDeviceCallback`, sin permisos Bluetooth).
  - Indicadores de privacidad (punto verde por `CameraManager.AvailabilityCallback` sin permiso `CAMERA`; punto naranja en llamadas y grabaciones activas sin permiso `RECORD_AUDIO`).
- **Animación de desbloqueo**: Face ID, huella óptica o desactivada. Android no expone mediante APIs públicas qué método biométrico desbloqueó el dispositivo; la app reproduce la animación elegida por el usuario al recibir `ACTION_USER_PRESENT`.
- **120 Hz mediante APIs públicas**: selecciona el modo de pantalla compatible con la resolución activa (`DisplayManager` + `supportedModes`) y vota `preferredDisplayModeId` / `preferredRefreshRate`. Respeta la configuración del usuario y degrada limpiamente si HyperOS limita la frecuencia.

## Compilación local (Android Studio o terminal)

Requisitos: JDK 17 y Android SDK con `platforms;android-36` y `build-tools;36.0.0`.

```bash
./gradlew clean assembleDebug
./gradlew lintDebug testDebugUnitTest
./gradlew clean assembleRelease
```

### Firma del APK Release (conservación segura de la clave)

No guardes keystores ni contraseñas en Git. Crea tu clave privada fuera del repositorio (por ejemplo en `~/.android-keys/hyperisland-release.p12`) y guárdala en un gestor de contraseñas o copia cifrada para poder instalar futuras actualizaciones encima sin desinstalar la app:

```bash
keytool -genkeypair -v \
  -storetype PKCS12 \
  -keystore ~/.android-keys/hyperisland-release.p12 \
  -alias hyperisland-release \
  -keyalg RSA -keysize 4096 -validity 10000
```

Luego configura un archivo local **`keystore.properties`** (ignorado por `.gitignore`) en la raíz del proyecto:

```properties
storeFile=/ruta/segura/hyperisland-release.p12
storePassword=TU_CLAVE_SEGURA
keyAlias=hyperisland-release
keyPassword=TU_CLAVE_SEGURA
```

También puedes pasar estas variables por entorno (`HYPERISLAND_KEYSTORE_FILE`, `HYPERISLAND_KEYSTORE_PASSWORD`, `HYPERISLAND_KEY_ALIAS`, `HYPERISLAND_KEY_PASSWORD`). El APK firmado queda en:

```
app/build/outputs/apk/release/app-release.apk
```

## Instalación y permisos en Redmi Note 13 Pro+ 5G (HyperOS 3)

1. Transfiere `app-release.apk` al teléfono e instálalo (permite «Instalar aplicaciones desconocidas» si HyperOS lo solicita).
2. Abre **HyperIsland Pro+**:
   - **Accesibilidad (obligatorio)**: pulsa **Activar** → *Apps descargadas* → **HyperIsland Pro+ · Isla Dinámica**.
     - *Bloqueo «Ajuste restringido» (Android 13+)*: pulsa **Info de la app** → menú `⋮` → **Permitir ajustes restringidos** y vuelve a activar Accesibilidad.
   - **Acceso a notificaciones (obligatorio)**: pulsa **Conceder** y habilita **HyperIsland Pro+ · Actividades en vivo**.
   - **Mostrar sobre otras apps (opcional/recomendado)**: ayuda a mejorar la apertura de apps con doble toque en HyperOS.
3. En HyperOS, abre **Inicio automático** (activado) y **Batería sin restricciones** para que el sistema no cierre el servicio en segundo plano.
4. Ajusta Y, X, ancho, alto y radio si tu versión de HyperOS o DPI desplaza ligeramente la cámara.

## Privacidad y permisos

- **Sin permiso `INTERNET`**: ningún dato de notificación sale del dispositivo.
- **`BIND_ACCESSIBILITY_SERVICE` con `canRetrieveWindowContent="false"`**: únicamente dibuja la ventana `TYPE_ACCESSIBILITY_OVERLAY` sobre la cámara; no lee pantallas ni contraseñas.
- **`BIND_NOTIFICATION_LISTENER_SERVICE`**: lee notificaciones localmente para mostrar controles y `PendingIntent` reales.
- **`SYSTEM_ALERT_WINDOW` (opcional)**: respaldo para apertura de apps en segundo plano en HyperOS.
- No solicita `QUERY_ALL_PACKAGES`, permisos Bluetooth, `CAMERA`, `RECORD_AUDIO` ni `FOREGROUND_SERVICE`.
