# HyperIsland Pro+ · Dynamic Island nativa para Redmi Note 13 Pro+ 5G

App **Android nativa** (Kotlin + Jetpack Compose, sin WebView) que dibuja una isla dinámica estilo
iOS sobre el agujero de la cámara frontal del **Redmi Note 13 Pro+ 5G** con **HyperOS 3 / Android 16
(API 36)**, con estética **Liquid Glass** y seguimiento de eventos reales del sistema.

| Componente | Versión |
| --- | --- |
| Android Gradle Plugin | 8.13.2 |
| Gradle (wrapper incluido) | 8.14.3 |
| Kotlin + Compose Compiler | 2.2.21 |
| Compose BOM / Material 3 | 2025.11.01 |
| `compileSdk` / `targetSdk` | 36 (Android 16) |
| `minSdk` | 34 (Android 14) |
| JDK | 17 |
| Versión de la app | 4.0.0-alpha01 (`versionCode` 5) |

> **Estado:** fase **E0/E1** del plan de `docs/DIAGNOSTICO-FASE0.md`. Base importada de la rama
> `arena/b56fe133-…` (v3.1.0), que produjo un APK release verificado.

## Estado del proyecto

| Etapa | Contenido | Estado |
| --- | --- | --- |
| E0 | Fuentes en el repo + CI que compila desde el repo + firma estable | ✅ |
| E1 | Base v4, Liquid Glass v0 y capturas de diseño automatizadas | ✅ |
| E2 | Motor de estado y fuentes de actividad | ⏳ |
| E3 | Ventana, gestos y calibración | ⏳ |
| E4 | Sistema de diseño Liquid Glass | ⏳ |
| E5 | Onboarding HyperOS + fiabilidad | ⏳ |
| E6 | Release endurecido | ⏳ |

## Capturas de diseño en CI

Cada push genera `app/screenshots/island-gallery.png` con Robolectric + Roborazzi (render real de
Compose en la JVM, sin emulador) y el workflow la commitea en la rama. Permite revisar el cristal,
las proporciones y los desbordes de texto sin instalar nada. La validación final sigue siendo el
dispositivo.

## Cómo conseguir el APK

El proyecto **se compila en GitHub Actions** (no hace falta Android Studio ni SDK local):

1. Pestaña **Actions** → **Build & Verify HyperIsland Pro+ APK** → **Run workflow**.
2. Al terminar (~5 min), el workflow commitea el APK firmado y su informe en la carpeta
   **`releases/`** de esta rama:
   - `releases/HyperIsland-Pro-Plus-release.apk`
   - `releases/BUILD_VERIFICATION.txt` (SHA-256, `aapt2 badging`, `apksigner verify`, `zipalign -c`)
3. También queda como *artifact* descargable (`HyperIsland-Pro-Plus-Release-APK`).

Instalación en el Redmi: descarga el `.apk`, permite "instalar apps desconocidas" al gestor de
archivos y ábrelo.

> El primer build puede salir firmado con clave **efímera**. Para actualizaciones sin desinstalar,
> configura la firma estable siguiendo `docs/FIRMA-APK.md`.

## Compilar en Android Studio (opcional)

1. Abre la raíz del repositorio en Android Studio (Ladybug o posterior).
2. Acepta la instalación de **Android SDK Platform 36** y **Build-Tools 36.0.0**.
3. **Build → Build App Bundle(s) / APK(s) → Build APK(s)**.

Desde terminal, con JDK 17 y `ANDROID_HOME` configurados:

```bash
./gradlew assembleDebug        # Linux / macOS
gradlew.bat assembleDebug      # Windows
```

## Configuración en el teléfono (HyperOS 3)

1. **Accesibilidad**: Ajustes → Apps → Apps descargadas → *HyperIsland Pro+* → activar.
   Android 13+ bloquea este interruptor en apps instaladas por APK ("Ajustes restringidos"):
   **Info de la app → ⋮ → Permitir ajustes restringidos** y repetir.
2. **Acceso a notificaciones**: activar HyperIsland.
3. **Mostrar sobre otras apps** (opcional, recomendado para abrir apps desde la isla).
4. HyperOS: activar **Inicio automático** y **Ahorro de batería → Sin restricciones**.
5. Si HyperOS 3 trae su isla nativa, desactívala en Ajustes → Notificaciones para evitar
   superposiciones.

## Arquitectura

```
app/src/main/java/com/hyperisland/redminote13proplus/
├── MainActivity.kt                          Onboarding, permisos, editor en vivo
├── app/                                     (v4) entrada y wiring
├── config/IslandDefaults.kt                 Calibración por defecto
├── config/IslandPreferences.kt              Ajustes persistentes (SharedPreferences + StateFlow)
├── state/IslandStateHolder.kt               Estado global (StateFlow inmutable)
├── state/ChargingEstimator.kt               Estimación de carga para 120 W
├── service/DynamicIslandOverlayService.kt   Accesibilidad: ventana TYPE_ACCESSIBILITY_OVERLAY
├── service/IslandNotificationListener.kt    Notificaciones → actividades en vivo
└── ui/DynamicIslandComposable.kt, ui/SetupScreen.kt
```

La arquitectura objetivo (módulos `:core`, `:designsystem`, `:overlay`, `:sources`) y sus decisiones
técnicas están en **`docs/DIAGNOSTICO-FASE0.md` §5**.

## Privacidad

- **Sin** permiso `INTERNET`, sin `QUERY_ALL_PACKAGES`, sin cámara, sin micrófono, sin Bluetooth.
- El servicio de accesibilidad **no lee el contenido de la pantalla**
  (`canRetrieveWindowContent="false"`): solo permite dibujar la ventana superpuesta.
- El oyente de notificaciones procesa los textos **en el dispositivo** y no los envía a ningún lado.

## Documentación

- `docs/DIAGNOSTICO-FASE0.md` — diagnóstico, entorno, arquitectura y plan por etapas.
- `docs/FIRMA-APK.md` — firma estable del APK.
