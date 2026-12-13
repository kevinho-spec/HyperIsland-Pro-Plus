# HyperIsland 2.0 — Plan técnico (E1 → E6) y estado del gate de firma

> Documento de planificación. **No se ha escrito código de producto.** El único añadido son los
> documentos `docs/PLAN-V2.md` y el previo `docs/PLAN-E1.md`.
> Rama: `arena/959ac806-hyperisland-pro-plus` · APK válido actual: `releases/` (versionCode 5).

---

## 0. GATE DE FIRMA — **NO SUPERADO** ❌

Es la primera condición de tu encargo ("comienza únicamente cuando la configuración de firma
estable esté verificada; si falta algún secreto, detente"). Comprobado con evidencia del propio CI,
no con suposiciones:

| Comprobación | Resultado | Fuente |
| --- | --- | --- |
| Modo de firma del último build | **`ephemeral-private-rsa4096`** | `releases/BUILD_VERIFICATION.txt` (run del 2026-12-13 18:52 UTC, commit `1d64b1b`) |
| Secrets `HYPERISLAND_*` en el repo | **No existen** o el workflow no los recibe | El workflow solo entra en modo efímero cuando las 4 variables llegan **vacías** (`build-apk.yml:58-82`) |
| ¿Puedo crearlos yo? | **No** | `gh secret list` → `HTTP 403 Resource not accessible by integration` |
| Clave o `keystore.properties` en el repo | **Ninguno** (correcto) | `git ls-files` sin `.jks/.p12/keystore.properties` |
| Configuración de firma en Gradle | Intacta, nadie la ha tocado | `app/build.gradle.kts:60-72` |

### 0.1 Qué significa, en la práctica

Cada build se firma con una clave **nueva y destruida** al terminar. Consecuencia real: **cada
instalación exige desinstalar la anterior** y se pierden los ajustes. No es aceptable para un
producto real ni para los seis hitos que vienen.

### 0.2 Cómo lo resuelves (elige una vía)

**Vía A — script incluido (necesitas JDK 17+ u `openssl` en tu ordenador)**
```bash
bash tools/keystore/create-keystore.sh
```
Genera `hyperisland-release.p12`, su base64 y una contraseña aleatoria; imprime los 4 valores.

**Vía B — Android Studio (sin terminal)**
1. *Build → Generate Signed Bundle / APK → APK → Create new…*
2. Key store path: `hyperisland-release.jks` · Alias: `hyperisland` · RSA **4096** · Validity 10000.
3. Te queda el `.jks`. Base64:
   - macOS/Linux: `base64 -i hyperisland-release.jks | tr -d '\n'`
   - Windows: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("hyperisland-release.jks"))`

**Vía C — sin ordenador: GitHub Codespaces** (navegador, plan gratuito)
Abre el repo en Codespaces y ejecuta la Vía A en su terminal; descarga el `.b64`.

### 0.3 Los 4 secrets (nombres exactos — no los cambies)

En `https://github.com/kevinho-spec/HyperIsland-Pro-Plus/settings/secrets/actions` → **New repository secret**:

| Secret | Contenido |
| --- | --- |
| `HYPERISLAND_KEYSTORE_BASE64` | el archivo `.p12`/`.jks` completo en base64 (una sola línea) |
| `HYPERISLAND_KEYSTORE_PASSWORD` | contraseña del almacén |
| `HYPERISLAND_KEY_ALIAS` | alias (p. ej. `hyperisland`) |
| `HYPERISLAND_KEY_PASSWORD` | contraseña de la clave (normalmente la misma) |

> **No me envíes el keystore ni las contraseñas por el chat.** No los necesito: el CI los lee de
> GitHub. Yo solo verifico el resultado.

### 0.4 Cómo verifico el gate (sin ver los secretos)

1. Tú creas los 4 secrets y me avisas.
2. Lanzo `workflow_dispatch` del workflow.
3. Leo `releases/BUILD_VERIFICATION.txt` y exijo la línea **`Signing mode: repository-secret`**.
4. Además comparo el `Signer #1 certificate SHA-256 digest` entre dos builds consecutivos: **debe
   ser idéntico**. Ahí el gate queda cerrado y empiezo E1.

### 0.5 Aviso de continuidad (importante)

El APK actual y cualquier copia ya instalada están firmados con clave efímera. Al pasar a la clave
estable habrá **un último desinstalar** (una vez). A partir de ahí, todas las actualizaciones se
instalan encima. Recomendación: **no instales más builds hasta que el gate esté cerrado**.

---

## 1. Estado de partida (lo que hay, verificado)

| Aspecto | Estado |
| --- | --- |
| Código | ~3.600 líneas Kotlin · 1 Activity · 2 servicios · estado central + Compose |
| APK | versionCode 5 · 4.0.0-alpha01 · minSdk 34 · targetSdk 36 · firmado V3 · 1,74 MB |
| Tests | 7 tests JVM (estado) + 1 test de captura de diseño |
| CI | `assembleDebug` → tests → lint → capturas (Roboazzi) → `assembleRelease` → zipalign → apksigner → verificación `aapt2` · **verde** |
| Permisos | solo `SYSTEM_ALERT_WINDOW` (exención de BAL). Sin INTERNET, sin cámara, sin micrófono |
| Pendientes de la auditoría previa | defectos 5.1–5.5, 5.9, 5.10, 5.14 (`docs/PLAN-E1.md` §5) |

---

## 2. Viabilidad honesta de los 11 objetivos

Antes del plan, lo que **se puede** y lo que **no se puede** en Android 16 sin root. Es la parte que
evita prometer una demo y entregar una decepción.

| # | Objetivo | Veredicto | Razón técnica |
| --- | --- | --- | --- |
| 1 | Servicio persistente | **Sí, con matices** | Un `AccessibilityService` lo vincula **el sistema**, no tu tarea: cerrar desde recientes **no** lo destruye. El riesgo real es que HyperOS mate el **proceso** (se revincula y pierde estado) o que WMS elimine la ventana. Un *foreground service* **no** resuelve eso y añade notificación fija (choca con el objetivo 8) |
| 2 | Animación biométrica por método | **Parcial** | Android **no expone** qué biometría desbloqueó (`ACTION_USER_PRESENT` no lo dice). Solo se puede detectar **capacidad** (`BiometricManager`, `hasSystemFeature`) y dejar que el usuario elija. En este Redmi: huella en pantalla + desbloqueo facial 2D de Xiaomi → "Auto" debe resolver a **huella** |
| 3 | Reproductor avanzado | **Sí, completo** | `MediaSessionManager` + `MediaController.Callback` dan estado, posición, velocidad, `seekTo` y metadatos con portada. Es la vía correcta |
| 4 | Cápsula contraíble | **Sí, con diseño** | Un overlay **invisible no recibe toques**: hace falta una superficie de recuperación (zona táctil imperceptible sobre el recorte + Quick Settings Tile + autoaparición por evento) |
| 5 | Centro de notificaciones | **Sí** | `getActiveNotifications()` + historial propio + iconos desde `notification.smallIcon` (no requiere visibilidad de paquetes) + `SwipeToDismissBox` |
| 6 | Letras musicales | **No por API de sistema** | Android no tiene API de letras. **Melod y Bitchord no ofrecen API pública**; extraer sus datos incumpliría sus términos y exigiría INTERNET. Única vía legítima: servicio abierto **LRCLIB** (gratuito, sin clave) con permiso INTERNET y opt-in explícito |
| 7 | Rediseño Liquid Glass | **Sí** | Tokens + componentes de cristal + iconos vectoriales propios (sin dependencias) + preview interactiva |
| 8 | Sin notificaciones duplicadas | **Parcial, con decisión tuya** | Un tercero **no puede** suprimir el * heads-up* de otra app. Solo: (a) desactivar "notificaciones emergentes" por app en Ajustes (oficial), (b) `snoozeNotification(key, ms)` para ocultarla mientras la Isla la muestra — con efecto visible: desaparece de la cortina y vuelve luego, (c) `cancelNotification` = destructivo. Nada de esto es magia: hay que elegir |
| 9 | Liquid Glass avanzado | **Sí, con presupuesto** | `RuntimeShader` (AGSL, API 33+) da refracción y bordes luminosos reales. **No** hay blur del fondo ajeno. Coherencia con el fondo: `WallpaperManager.getWallpaperColors()` (sin permisos) para teñir el cristal con los colores del fondo |
| 10 | Personalización completa | **Sí** | 8 controles nuevos + migración de `IslandSettings`; requiere quitar los `dp` fijos del composable |
| 11 | Calibración inteligente | **Sí** | `WindowMetrics` + `WindowInsets.displayCutout` en el servicio; contenido desplazado fuera del rectángulo del cutout; autoajuste de texto con `TextMeasurer` |

---

## 3. Arquitectura objetivo (evolución, no reescritura)

Se conserva todo lo que funciona y se reordena en paquetes con dependencias en una sola dirección:

```
core/         modelo, reducer, prioridades, geometría pura, tiempo        (Kotlin puro → tests JVM)
sources/      notificaciones, media, llamadas, batería, privacidad       (Android, sin UI)
overlay/      servicio, ventana, gestos, calibración, diagnóstico        (Android + Compose host)
designsystem/ tokens, cristal (capas + AGSL), iconos vectoriales, motion (Compose puro)
feature/      player, notification-center, settings, onboarding          (Compose)
app/          MainActivity, wiring, permisos
```

Reglas que se mantienen:
- **Sin dependencias nuevas obligatorias.** Iconos: `ImageVector` propios. Portadas: `Bitmap` de
  `MediaMetadata`. Persistencia del historial: JSON con `org.json`. Letras (si se aprueba): 
  `HttpURLConnection`. Cero librerías de terceros → CI estable y "gratis" garantizado.
- El composable de la Isla recibe `IslandUiState` **por parámetro** (hoy lee el singleton): es lo
  que permite capturarlo en CI y previsualizarlo en la app.

---

## 4. Hitos

Convención: cada hito termina con **tests + lint + `assembleRelease` + capturas + informe + APK
disponible**, exactamente el pipeline actual (no se elimina ningún paso). `versionCode` se deriva de
`GITHUB_RUN_NUMBER`; `versionName` sube por hito.

### E1 · Persistencia, estabilidad y biometría — `4.2.0`
| Objetivo | Cambio |
| --- | --- |
| 1 | `onServiceConnected` idempotente + *watchdog* de ventana (re-adjunta si WMS la elimina) · `onUnbind`/`onDestroy` limpios · **snapshot de estado a disco** para sobrevivir a la muerte del proceso · guía HyperOS (autostart, bloquear en recientes, batería) · diagnóstico visible |
| 2 | Detección de **capacidades** biométricas (`BiometricManager`, `FEATURE_FINGERPRINT/FACE`) · selector Auto/Huella/Face/Off · "Auto" = huella en este dispositivo · **una sola** animación al `ACTION_USER_PRESENT`, sin afirmar qué método se usó |
| auditoría | Defectos 5.1–5.5 (micrófono pegado, cámara trasera, borrado por paquete, snapshot sin `mode`) |

Archivos: `service/DynamicIslandOverlayService.kt`, `state/IslandStateHolder.kt`,
`state/PrivacySignals.kt` **(n)**, `state/IslandSnapshotStore.kt` **(n)**,
`biometric/BiometricCapabilities.kt` **(n)**, `overlay/OverlayDiagnostics.kt` **(n)**,
`MainActivity.kt`, `ui/SetupScreen.kt`, `config/IslandPreferences.kt`.

Tests: `PrivacySignalsTest`, `IslandSnapshotStoreTest`, `BiometricResolutionTest` (JVM, matriz de
capacidades), ampliación de `IslandStateHolderTest`, `SetupScreenScreenshotTest`.
**No** entra: *foreground service* (decisión pendiente, ver §6.1).

### E2 · Reproductor musical — `4.3.0`
`MediaSessionManager.addOnActiveSessionsChangedListener` + `MediaController.Callback` (posición real
interpolada con `lastPositionUpdateTime` y `playbackSpeed`), barra **arrastrable** con `seekTo`
respetando `PlaybackState.ACTION_SEEK_TO`, botones **vectoriales** anteriores/play-pausa/siguiente
deshabilitados si la sesión no los soporta, portada (`METADATA_KEY_ALBUM_ART/ART` o `ART_URI` vía
`ContentResolver`), caché LRU y descarte de bitmaps grandes.

Archivos: `sources/MediaSessionSource.kt` **(n)**, `feature/player/PlayerControls.kt` **(n)**,
`designsystem/IslandIcons.kt` **(n)**, `ui/DynamicIslandComposable.kt`, `core/PlaybackProgress.kt` **(n)**.

Tests: `PlaybackProgressTest` (interpolación, pausa, seek fuera de rango, `speed`), simulacros de
`PlaybackState`, capturas del reproductor en 3 estados (reproduciendo, pausado, sin sesión).
Medición en dispositivo: `gfxinfo` con la barra animando.

### E3 · Centro de notificaciones y duplicados — `4.4.0`
Historial propio (50 entradas, agrupado por app, persistido en JSON), expandir la cápsula → lista,
deslizar para descartar, **iconos originales** vía `notification.smallIcon`, soporte de
WhatsApp/TikTok/Spotify por categoría y paquete. Dismissal: por defecto **solo** quita del historial
de HyperIsland; cancelación real en el sistema y `snoozeNotification` quedan **detrás de un
interruptor explícito** con advertencia en pantalla. "Modo concentrador": oculta el *heads-up* de
apps elegidas durante N segundos mientras la Isla la representa, y explica que la notificación
desaparece de la cortina ese tiempo.

Archivos: `sources/NotificationHistory.kt` **(n)**, `feature/center/NotificationCenter.kt` **(n)**,
`service/IslandNotificationListener.kt`, `ui/DynamicIslandComposable.kt`, `config/IslandPreferences.kt`.

Tests: `NotificationHistoryTest` (orden, tope, agrupación, persistencia, dedupe por clave),
`sources/HeadsUpPolicyTest` (cuándo se hace snooze y cuándo no), capturas del centro.
**No prometo** suprimir el heads-up del sistema sin el modo concentrador: es imposible para un tercero.

### E4 · Cápsula contraíble y calibración automática — `4.5.0`
Modo "latente": la Isla desaparece visualmente y queda una **zona táctil imperceptible** sobre el
recorte de la cámara (tocar el agujero la invoca), más un **Quick Settings Tile** "Mostrar isla" y
autoaparición al llegar una actividad. Nunca queda cápsula vacía: sin actividad y sin modo
permanente → invisible de verdad. Calibración: `WindowMetrics` + `DisplayCutout`, contenido y texto
fuera del rectángulo del cutout, autoajuste de tamaño con `TextMeasurer`, override manual y
**preview** en la app.

Archivos: `core/IslandGeometry.kt` **(n)**, `overlay/CollapseController.kt` **(n)**,
`overlay/IslandTileService.kt` **(n)**, `service/DynamicIslandOverlayService.kt`,
`config/IslandDefaults.kt`, `ui/SetupScreen.kt`.

Tests: `IslandGeometryTest` (cutout centrado/descentrado/ausente, densidades 2.0/2.75/3.0, rotación),
`CollapseControllerTest` (estados latente/visible, timer), capturas de calibración.

### E5 · Rediseño Liquid Glass 2.0 y personalización — `5.0.0`
Tokens completos (radios, luces, sombras, tipografía, espaciados), `GlassSurface` con **AGSL**
(refracción en el canto, borde luminoso, grano, especular), tinte derivado de
`WallpaperManager.getWallpaperColors()`, animación de fondo contenida, iconografía vectorial propia,
ajustes por secciones con búsqueda, y **preview interactiva** de la Isla dentro de la app (misma
Composable que el overlay). 8 controles nuevos: ancho/alto colapsada, ancho/alto expandida, radio,
tamaño de icono, tamaño de texto, espaciado y márgenes. Niveles de cristal: *Lite* (gradientes),
*Estándar* (capas), *Alto* (AGSL) para que el rendimiento lo decida el usuario.

Archivos: `designsystem/*` (tokens, `GlassSurface.kt`, `IslandIcons.kt`, `Motion.kt`),
`ui/DynamicIslandComposable.kt`, `ui/SetupScreen.kt` → `feature/settings/*`, `core/IslandLayout.kt` **(n)**,
`config/IslandPreferences.kt` + migración.

Tests: capturas de todas las pantallas nuevas y de los 3 niveles de cristal; tests de migración de
preferencias (valores antiguos → nuevos); verificación en dispositivo de fps por nivel.

### E6 · Letras y cierre — `5.1.0`
Letras **solo si lo apruebas**: `LyricsProvider` contra LRCLIB (kits abiertos, sin clave), con
permiso INTERNET, caché local, marcar "sin letra disponible" cuando no exista y **sin inventar
sincronía**. Melod y Bitchord quedan fuera por falta de API. Ajuste fino de batería/memoria,
presupuesto de animación, pruebas finales y release.

Archivos: `sources/LyricsProvider.kt` **(n)**, `feature/player/LyricsView.kt` **(n)**,
`AndroidManifest.xml` (INTERNET, **solo si se aprueba**), `docs/PRUEBAS-V2.md` **(n)**.

---

## 5. Rendimiento y batería (transversal a todos los hitos)

| Regla | Cómo se aplica |
| --- | --- |
| Presupuesto de animación | Sin animaciones infinitas por defecto; el pulso tiene tope y se apaga con pantalla apagada. En reposo la ventana **no debe invalidar** |
| 120 Hz con criterio | Se pide el modo solo si hay actividad visible; `DisplayListener` recalcula; nunca con pantalla apagada |
| Sin trabajo por frame | Sólo `graphicsLayer`; nada de medir/recomponer en animación |
| Memoria | Sin retener `Notification`/`Bitmap` completos: se extrae y se recorta; LRU para portadas e iconos |
| Procesos | Un solo proceso; sin *foreground service* salvo decisión explícita |
| Medición | `dumpsys gfxinfo` en reposo, con música y con el centro abierto, antes/después de cada hito |

---

## 6. Decisiones tomadas por el propietario (2026-12-13)

| ID | Decisión | Consecuencia en el plan |
| --- | --- | --- |
| 6.1 | **FGS: SÍ** — se acepta notificación permanente, con opción de detener y consumo optimizado | E1 añade `IslandForegroundService` + `POST_NOTIFICATIONS` + `FOREGROUND_SERVICE_SPECIAL_USE` y acción **Detener** en la notificación y en Ajustes |
| 6.2 | **Notificaciones: MODO CONSERVADOR** — no cancelar ni silenciar notificaciones ajenas | E3 **elimina** `snoozeNotification` y `cancelNotification` del diseño. Solo: historial propio, guía en la app para desactivar emergentes por app, y deduplicación **visual** dentro de HyperIsland |
| 6.3 | **Letras: INTERNET autorizado** para LRCLIB, opt-in, desactivable | E6 implementa `LyricsProvider` con caché, solo título+artista, sin datos de usuario, apagado por defecto |
| 6.4 | **Firma**: gate pendiente | No se escribe código hasta `Signing mode: repository-secret` |

### 6.1-bis Detalle de implementación del FGS (E1)

- Tipo: `FOREGROUND_SERVICE_SPECIAL_USE` (API 34+), con `<property
  android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE">` descriptivo.
- Permisos: `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`.
- Notificación: canal propio de baja importancia, texto fijo ("Isla activa"), **acción Detener** y
  acción "Abrir HyperIsland". Sin sonido ni *heads-up*.
- Se arranca **desde la Activity** (primer plano) para no depender de exenciones de inicio en
  segundo plano; `START_STICKY` para recuperación.
- Optimización: sin *wake locks*, sin *timers* propios; el servicio solo mantiene el proceso vivo y
  refleja el estado de la Isla. Todo el trabajo real sigue en el `AccessibilityService`.
- **Honestidad técnica**: un FGS **no impide** que HyperOS mate el proceso ni sustituye al servicio de
  accesibilidad; reduce la probabilidad y da al usuario un punto de control explícito. La
  verificación real exige tu prueba en el dispositivo.

### 6.2-bis Consecuencia del modo conservador

Sin `snoozeNotification`/`cancelNotification`, HyperIsland **no puede** impedir que HyperOS muestre
su notificación emergente. Lo que sí hará:

1. Mostrar la notificación **una sola vez** dentro de la Isla (deduplicación por `key` + paquete).
2. Ofrecer en Ajustes un asistente que abre la pantalla de **notificaciones emergentes** de cada app
   (vía oficial de Android) y la de HyperOS para desactivarlas.
3. Nunca tocar la cortina, ni el historial del sistema, ni el contenido de la notificación original.

---

## 7. Qué no se va a prometer

- Blur real del fondo ajeno: imposible sin root o `MediaProjection` (que añade notificación + 1 frame
  de latencia).
- Saber **qué** biometría desbloqueó el teléfono: no hay API.
- Suprimir heads-up de otras apps sin `snooze`/`cancel` ni tocar sus notificaciones.
- Letras de Melod/Bitchord: no hay API pública.
- "Idéntico a iOS": sin root, la Isla es una ventana superpuesta, no parte de SystemUI.
- Nada se marcará como *verificado en tu Redmi* hasta que tú lo pruebes y lo reportes.
