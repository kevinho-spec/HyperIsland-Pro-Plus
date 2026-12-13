# HyperIsland · Plan E1 — auditoría del estado real y propuesta de primera versión funcional

> Documento de **análisis y planificación**. No se ha modificado ni una línea de código, Gradle,
> manifest o workflow para producirlo: este archivo es el único añadido.
> Rama `arena/959ac806-hyperisland-pro-plus` · APK actual: `releases/` (versionCode 5, 4.0.0-alpha01).

---

## 1. Veredicto en tres frases

1. Lo que hay **no es un mockup**: hay ~3.600 líneas de Kotlin real con ventana de accesibilidad,
   clasificador de notificaciones, máquina de estados y UI Compose, y produce un APK verificado.
2. **Nada de eso está verificado en un dispositivo.** Todo lo que sé del comportamiento en el
   Redmi es lectura de código; lo marco como tal en cada fila.
3. Hay **defectos concretos y localizados** (§5), la mayoría de 5–20 líneas de arreglo, más dos
   carencias estructurales: **no hay detección del recorte de cámara** y **no hay diagnóstico
   visible** cuando la ventana no aparece. Esas dos son las que hacen que "no se vea bien" o
   "no se vea nada" sin explicación.

---

## 2. Qué está implementado realmente

Leyenda de estado:
- **CI** = compila, pasa tests/lint y se firmó un APK (verificado en `releases/BUILD_VERIFICATION.txt`).
- **Código** = implementado y revisado a mano, sin ejecución real.
- **Dispositivo** = verificado en el Redmi. **En esta columna todo es ❌ por definición**: no tengo
  el teléfono ni emulador.

| # | Función | Estado | Dónde | Observación real |
| --- | --- | --- | --- | --- |
| 1 | Ventana superpuesta sobre la cámara (`TYPE_ACCESSIBILITY_OVERLAY`) | CI + Código | `service/DynamicIslandOverlayService.kt:280-330` | Cutout `ALWAYS` + `NO_LIMITS`; `canRetrieveWindowContent=false` |
| 2 | Píldora negra permanente (`alwaysVisiblePermanent=true`) | CI + Código | `ui/DynamicIslandComposable.kt:105` | Máscara AMOLED #000 sobre el agujero |
| 3 | Tap expande/contrae · doble tap abre app · toque fuera contrae | CI + Código | comp. `:184-215` + servicio `:556-568` | `ACTION_OUTSIDE` con ventana *wrap-content*: **a verificar en dispositivo** |
| 4 | Editor X/Y/ancho/alto/radio en vivo | CI + Código | `ui/SetupScreen.kt:152-176` | Aplica sin reiniciar servicio (`observeSettings`) |
| 5 | 120 Hz por `preferredDisplayModeId` | CI + Código | servicio `:335-362` | Sin `DisplayListener`: el modo capturado puede quedar obsoleto (§5.8) |
| 6 | Animación al desbloquear (Face ID / huella) | CI + Código | comp. `:610-665` | **Es una animación**, no biometría: se dispara con `ACTION_USER_PRESENT` |
| 7 | Música con estado real (`MediaController` + `PlaybackState`) | CI + Código | listener `:283-330` | Solo se refresca al repostear la notificación (§5.11) |
| 8 | Llamadas (`CATEGORY_CALL` / `CallStyle`) | CI + Código | listener `:145-165` | Se auto-expande al entrar llamada |
| 9 | Mensajes: banner transitorio 6 s + restauración | CI + Código | listener `:222-240`, state `:236-273` | Al restaurar **pierde el estado expandido** (§5.5) |
| 10 | Navegación (Maps/Waze por paquete o categoría) | CI + Código | listener `:196-210` | Sin distancia/ETA: solo título y texto |
| 11 | Temporizador/cronómetro con hora real | CI + Código | listener `:212-224` + comp. `:580-601` | Recomposición cada 1 s; soporta cuenta atrás |
| 12 | Carga con potencia **estimada** | CI + Código | `state/ChargingEstimator.kt` | Normaliza µA/mA y etiqueta "(est.)" — honesto |
| 13 | Dual Split-Pill (dos actividades) | CI + Código | state `:180-235`, comp. `:216-240` | Intercambio por toque en la 2.ª cápsula |
| 14 | Puntos de privacidad cámara/micrófono | CI + Código | servicio `:170-195`, `:479-482` | **Con 3 defectos reales** (§5.1–5.3) |
| 15 | Auriculares Bluetooth (`AudioDeviceCallback`) | CI + Código | servicio `:131-167` | Sin permisos Bluetooth |
| 16 | Onboarding de permisos + atajos HyperOS | CI + Código | `MainActivity.kt:78-140` | Autostart y batería vía componentes MIUI con fallback |
| 17 | Ajustes persistentes (22 campos, `StateFlow`) | CI + Código | `config/IslandPreferences.kt` | Fuente única de verdad |
| 18 | **Liquid Glass v0** (5 capas de cristal) | CI + Código | `designsystem/LiquidGlass.kt` | Nuevo en esta rama; sin refracción AGSL (fase E4) |
| 19 | Capturas de diseño en CI (Roborazzi) | CI | `app/screenshots/island-gallery.png` | **Solo la galería**, no la Isla real (§5.14) |
| 20 | Tests unitarios de lógica | CI (7 tests) | `IslandStateHolderTest.kt` | Cubren gestos, dual pill, transitorios, estimador, unlock, privacidad |

**Lo que NO existe** (ni código): detección del cutout, diagnóstico de fallo de ventana, observación
de sesiones multimedia, atribución de app en los indicadores de privacidad, persistencia de estado
tras muerte del proceso, ajuste automático de tamaño por densidad/escala de HyperOS, iconos
vectoriales (los glifos son caracteres de texto), y tema/ajustes de la propia isla desde el cristal.

---

## 3. La interfaz actual y su estructura

Hay **dos superficies** con estilos distintos y sin sistema de diseño compartido:

| Superficie | Archivo | Estado |
| --- | --- | --- |
| Isla (overlay) | `ui/DynamicIslandComposable.kt` (709 l.) | 3 modos, 2 cápsulas, 9 tipos de actividad, 12 subcomposables. Usa `Color.Black` + `LiquidGlass` |
| Ajustes (Activity) | `ui/SetupScreen.kt` (437 l.) | 6 secciones con Material3 oscuro, `safeDrawing` insets correctos, sliders y switches |
| Galería de diseño (solo test) | `ui/preview/IslandGallery.kt` (314 l.) | No se ejecuta en la app; sirve al CI |

Observaciones de estructura:

- La UI de ajustes **no muestra la Isla**: para calibrar se mira la ventana real encima de la app.
  Funciona, pero no hay vista previa ni "deshacer".
- `SetupScreen` lee `IslandPreferences` como global (`collectAsState` sobre el singleton), mientras
  el resto de parámetros llega por lambda. Testear la pantalla exige mockear el singleton.
- `DynamicIslandRoot` **lee el estado global** (`IslandStateHolder.state`) dentro del composable:
  por eso la captura del CI solo puede renderizar la galería y no la Isla real (§5.14). Es el
  cambio de arquitectura con mejor relación coste/beneficio de E1.
- Los glifos de actividad son **caracteres Unicode** (`♪ ☏ ⏱ ⚡ ✉ ➦ ◎ ●`), no vectoriales:
  dependen de la fuente del sistema y pueden verse distintos o como "tofu" en HyperOS.

---

## 4. Componentes y contratos reales

| Componente | Tipo | Permiso necesario | Riesgo principal |
| --- | --- | --- | --- |
| `DynamicIslandOverlayService` | `AccessibilityService` | Accesibilidad (+ "ajustes restringidos") | HyperOS puede no vincularlo; sin diagnóstico visible |
| `IslandNotificationListener` | `NotificationListenerService` | Acceso a notificaciones | Sin él: no hay música, llamadas, mensajes, temporizador |
| `MainActivity` / `SetupScreen` | `ComponentActivity` + Compose | ninguno | — |
| `IslandStateHolder` | `object` en memoria | — | Estado volátil: se pierde si el proceso muere |
| `IslandPreferences` | `object` + `SharedPreferences` | — | — |
| Sistema de firma | `apksigner` V3 en CI | — | Hoy **efímera**: ver §11 |

Permisos declarados en el APK (verificado con `aapt2`): solo `SYSTEM_ALERT_WINDOW` (para la exención
de inicio en segundo plano) y el permiso interno de receivers. **Sin INTERNET, sin cámara, sin
micrófono, sin Bluetooth, sin QUERY_ALL_PACKAGES.** Eso es correcto y hay que mantenerlo.

---

## 5. Defectos, limitaciones y pendientes

Severidad: **A** = se nota en el uso normal · **B** = molesto en casos concretos · **C** = deuda.

| ID | Sev | Defecto | Evidencia | Efecto en el teléfono | Arreglo propuesto |
| --- | --- | --- | --- | --- | --- |
| 5.1 | **A** | El punto de micrófono **puede quedarse encendido para siempre** | `service:188-193` solo llama `setPrivacyMic(true)`, nunca `false` | Punto naranja permanente sin grabar | Señales con dueño y contador (`micByAudio`, `micByNotification`, `callActive`); el punto se enciende si **cualquiera** está activo |
| 5.2 | **B** | El punto de cámara se enciende con la **cámara trasera** | `service:173-183` acumula *todos* los `cameraId` | Punto verde al hacer una foto, cuando la Isla está sobre la frontal | Filtrar por cámara frontal (`CameraCharacteristics.LENS_FACING_FRONT`) y distinguir "en uso" de "no disponible" |
| 5.3 | **B** | "Grabando" por heurística de texto | `listener:343-350` (`pkgHint \|\| textHint`) | Falsos positivos con cualquier notificación que mencione "microphone"/"voice" | Exigir `FLAG_ONGOING` + paquete de grabador conocido; degradar a aviso informativo |
| 5.4 | **A** | `clearActivity` puede **borrar la actividad equivocada** | `state:311-313`: si el slot no tiene `notificationKey`, hace match por `packageName` | Retirar una notificación de HyperOS apaga la tarjeta de carga; retirar un aviso de Spotify apaga la música | Emparejar **solo por `notificationKey`**; el fallback por paquete solo si además coincide `kind` |
| 5.5 | C | Restaurar tras banner pierde el estado expandido | `state:254-273` fuerza `COMPACT` | Tras un WhatsApp expandido, la música vuelve colapsada | Guardar también `mode` en el snapshot |
| 5.6 | **A** | Animación infinita con 120 Hz forzado | `comp:527-535` (`rememberInfiniteTransition` en `KindGlyph`) + `FORCE_120HZ=true` | Con una llamada o carga en pantalla, la ventana **redibuja cada frame indefinidamente** → batería y calor | Pulso con presupuesto (p. ej. 8 s y luego latido lento) o `Animatable` que se detiene cuando la pantalla está apagada |
| 5.7 | B | Cronómetro recompone cada segundo | `comp:580-586` | Coste bajo, pero suma con 5.6 | Aceptable; solo se mantiene si hay cronómetro visible |
| 5.8 | **B** | `preferredDisplayModeId` puede quedar **obsoleto** | `service:335-362` se calcula al adjuntar y al cambiar ajustes; sin `DisplayManager.DisplayListener` | Si HyperOS cambia de modo (ahorro de batería, 60 Hz), la ventana sigue pidiendo un id que ya no aplica → parpadeo o forzar el modo equivocado | `DisplayListener` + recalcular y `updateViewLayout` |
| 5.9 | **A** | **Calibración a ciegas**: valores fijos en `dp` | `config/IslandDefaults.kt:11-15` (Y=11, 114×31) | En otra densidad/escala de HyperOS la píldora puede tapar mal el agujero o quedar descentrada | Geometría calculada con `WindowMetrics` + `DisplayCutout` (§§ 7.2), sliders como *override* |
| 5.10 | **A** | Si `addView` falla, **no se sabe** | `service:296-301` solo `Log.e` | Isla invisible y banner verde de "activa" | `OverlayDiagnostics` (estado + motivo) visible en la app |
| 5.11 | B | La música solo se actualiza si la notificación se repostea | `listener:118-122` no hay suscripción a `MediaSession` | Play/pausa desde otra app puede dejar el icono desincronizado | `MediaSessionManager.OnActiveSessionsChangedListener` + `MediaController.Callback` |
| 5.12 | B | Lock screen: no hay `FLAG_SHOW_WHEN_LOCKED` ni comprobación fina | `service:313-318`, `:395-402` | Puede no verse sobre el patrón/PIN, o verse cuando no toca | Añadir flag y verificar en dispositivo; respetar `showOnLockScreen` |
| 5.13 | C | Código muerto API<33 | `listener:363-372` | Ninguno (minSdk 34) | Limpiar |
| 5.14 | B | La Isla real **no** está cubierta por capturas | `ui/preview/IslandGallery.kt` es una maqueta paralela | Regresiones visuales en la Isla no se detectan en CI | Desacoplar: `DynamicIslandRoot(state, cfg)` como parámetro + capturas de estados reales |
| 5.15 | B | `versionCode` fijo (5) | `app/build.gradle.kts:45` | Dos builds distintos se instalan como "la misma versión"; no hay historial | Derivar de `GITHUB_RUN_NUMBER` o subir a mano por release |
| 5.16 | C | Estado solo en memoria | `state/IslandStateHolder.kt:106` | Tras muerte del proceso, la Isla arranca vacía hasta que llegan notificaciones | Reconstruir desde `activeNotifications` (ya se hace) + aceptar la limitación |

---

## 6. Alcance propuesto de E1

**Objetivo:** una Isla **estable y creíble** en el Redmi, sin añadir funciones nuevas aparatosas.

Entra en E1:
- Corrección de las señales de actividad y privacidad (5.1–5.5).
- **Calibración automática del recorte de cámara** con *override* manual (5.9).
- **Diagnóstico visible** en la app (5.10) + `DisplayListener` (5.8).
- Presupuesto de animación para no quemar batería a 120 Hz (5.6).
- Desacoplar la Isla del estado global para poder **capturarla en CI** (5.14).
- Versionado del APK (5.15) y limpieza de código muerto (5.13).

**No entra en E1** (fases siguientes, para no mezclar riesgo):
- Refracción real con AGSL, iconos vectoriales, blur del contenido → **E4**.
- Suscripción a `MediaSession` en tiempo real (5.11) → **E2**.
- Atribución de app en los indicadores de privacidad (requiere APIs restringidas) → **E2**, con
  debate honesto de qué se puede y qué no.

**Nada se elimina:** las 20 funciones de §2 siguen existiendo; sólo se corrigen o se les añade
diagnóstico.

---

## 7. Fases de E1, archivos y pruebas

### E1.1 · Señales de actividad y privacidad (estabilidad)
| Archivo | Cambio |
| --- | --- |
| `state/IslandStateHolder.kt` | `PrivacySignals` con dueños (`camera`, `micAudio`, `micNotification`, `call`); `clearActivity` empareja por clave; snapshot guarda `mode` |
| `service/DynamicIslandOverlayService.kt` | Callback de grabación publica `true/false` real; cámara filtrada a lente frontal; `syncCameraPrivacyDot` → `syncPrivacy()` |
| `service/IslandNotificationListener.kt` | Registro de micrófono por clave con dueño `micNotification`; heurística de grabación más estricta |
| `state/PrivacySignals.kt` *(nuevo)* | Lógica pura (sin Android) para poder testearla |

**Pruebas automáticas:** `IslandStateHolderTest` (ampliado) + `PrivacySignalsTest` (nuevo):
- retirar notificación de otro paquete **no** borra la música ni la carga;
- micrófono: audio on → off ⇒ punto apagado; notificación de llamada + audio ⇒ encendido hasta que
  ambos cesen;
- cámara trasera ⇒ punto **no** se enciende; frontal ⇒ sí;
- snapshot conserva `EXPANDED`.

**Aceptación:** los tests verdes en CI y una lista de comprobación manual (§8) sin fallos en 5.1–5.5.

### E1.2 · Calibración automática del recorte (compatibilidad)
| Archivo | Cambio |
| --- | --- |
| `overlay/IslandGeometry.kt` *(nuevo)* | Cálculo puro: centro X, Y, ancho = ancho del cutout + margen, alto, radio, en px y dp; tolerante a cutout ausente |
| `service/DynamicIslandOverlayService.kt` | Leer `windowManager.currentWindowMetrics` + `windowInsets.displayCutout`; aplicar geometría y recolocar en rotación/cambio de densidad |
| `config/IslandPreferences.kt` | Campo `calibrationMode` (`AUTO` / `MANUAL`); en `MANUAL` mandan los sliders |
| `config/IslandDefaults.kt` | Valores fijos pasan a ser **fallback** documentado, no la fuente |
| `ui/SetupScreen.kt` | Selector Auto/Manual + botón "recalibrar" + lectura del cutout detectado |

**Pruebas automáticas:** `IslandGeometryTest` (10+ casos: cutout centrado/descentrado/ausente,
densidades 2.0/2.75/3.0, anchos 1080/1220/1440, rotación).
**Aceptación:** en el teléfono, con el teléfono "de fábrica" en densidad y escala estándar, la
píldora queda centrada y cubre el agujero **sin tocar sliders**.

### E1.3 · Rendimiento y 120 Hz honestos
| Archivo | Cambio |
| --- | --- |
| `ui/DynamicIslandComposable.kt` | Pulso con presupuesto y parada cuando no hay actividad; animaciones sólo si el estado las necesita; comprobar que en reposo **no hay** invalidaciones |
| `service/DynamicIslandOverlayService.kt` | `DisplayManager.DisplayListener`; recalcular modo; **no** pedir 120 Hz con pantalla apagada |
| `config/IslandDefaults.kt` | `FORCE_120HZ` se queda en `true` (decisión de producto); se añade nota de consumo en la UI |

**Pruebas:** no hay test JVM honesto de fps. Se mide **en el teléfono** (protocolo en §8.3) con
`adb shell dumpsys gfxinfo com.hyperisland.redminote13proplus` y `dumpsys SurfaceFlinger --latency`.
**Aceptación:** en reposo, el proceso no gana frames (janky% ~0, sin invalidaciones continuas);
con música, animación fluida y sin caída de batería anómala en 1 h.

### E1.4 · Diagnóstico visible y arquitectura testeable
| Archivo | Cambio |
| --- | --- |
| `overlay/OverlayDiagnostics.kt` *(nuevo)* | Estado observable: ventana adjunta/error, motivo, cutout detectado, modo de refresco real, si el listener está conectado |
| `service/DynamicIslandOverlayService.kt` | Publicar ese estado (no sólo `Log.e`) |
| `MainActivity.kt` | Incluir diagnóstico en `PermissionStatus` |
| `ui/SetupScreen.kt` | Sección "7. Diagnóstico" con esos datos |
| `ui/DynamicIslandComposable.kt` | Firma `DynamicIslandRoot(state: IslandState, cfg: IslandSettings, …)` (estado por parámetro) |

**Pruebas automáticas:** `DynamicIslandScreenshotTest` (nuevo) con **estados reales**: reposo,
compacta con música, expandida con acciones, llamada, carga, dual pill, privacidad, desbloqueo;
+ `SetupScreenScreenshotTest` con `PermissionStatus` falsos.
**Aceptación:** las capturas de la **Isla real** (no de la galería) se generan y commitean en CI, y
la app explica en pantalla por qué no se ve la Isla si falla.

### E1.5 · Cierre de E1
| Archivo | Cambio |
| --- | --- |
| `app/build.gradle.kts` | `versionCode` por `GITHUB_RUN_NUMBER` (con fallback local), `versionName 4.1.0` |
| `.github/workflows/build-apk.yml` | Añadir los nuevos tests **(mismos pasos: no se rompe el pipeline)**; nada más |
| `README.md`, `docs/FIRMA-APK.md` | Estado E1 y guía actualizada |

---

## 8. Cómo verificaremos los resultados

### 8.1 Automático, en cada push (ya funciona, se amplía)
| Prueba | Qué demuestra |
| --- | --- |
| `assembleDebug` + `lintDebug` + `assembleRelease` (R8) | compila, sin errores de lint, APK release |
| `testDebugUnitTest` (lógica) | reducer, prioridades, privacidad, geometría |
| `testDebugUnitTest` (capturas Roborazzi) | render real de la Isla y de Ajustes en JVM |
| `zipalign` + `apksigner` + `aapt2 badging` | APK instalable, firmado V3, metadatos correctos |

### 8.2 Manual, en tu Redmi (yo no puedo hacerlo)
Checklist que acompañará al APK de E1 (`docs/PRUEBAS-E1.md`, se crea en E1.5):

| # | Prueba | Resultado esperado |
| --- | --- | --- |
| 1 | Instalar el APK | Instala sin error; versión visible en Ajustes de Android |
| 2 | Activar accesibilidad (+"ajustes restringidos") | La píldora aparece centrada sobre el agujero |
| 3 | Sliders X/Y/ancho/alto/radio | Se mueve en tiempo real; "Auto" la devuelve al centro |
| 4 | Tap / doble tap / toque fuera | Expande, abre la app, contrae |
| 5 | Música (Spotify/YouTube Music) | Título, artista y play/pausa funcionan |
| 6 | Play/pausa desde la app de música | La Isla se actualiza |
| 7 | Llamada entrante | Se expande con contestar/colgar |
| 8 | WhatsApp | Banner 6 s y vuelta a la actividad previa (en el modo previo) |
| 9 | Temporizador y Maps | Hora real y guía en la Isla |
| 10 | Cargar con el 120 W | Porcentaje real y W estimados con "(est.)" |
| 11 | Abrir la cámara **trasera** | El punto verde **no** debe encenderse |
| 12 | Abrir la cámara frontal | Punto verde encendido mientras está en uso |
| 13 | Grabar audio y parar | Punto naranja **se apaga** al parar (bug 5.1) |
| 14 | Dos actividades (música + temporizador) | Dos cápsulas; tocar la 2.ª intercambia |
| 15 | Bloquear/desbloquear | Animación de desbloqueo según ajuste |
| 16 | Diagnosticar | Sección "Diagnóstico" coherente con lo que se ve |

### 8.3 Medición de rendimiento (protocolo, lo ejecutas tú)
```bash
adb shell dumpsys gfxinfo com.hyperisland.redminote13proplus reset   # con la Isla en reposo
# esperar 30 s sin tocar nada
adb shell dumpsys gfxinfo com.hyperisland.redminote13proplus
# repetir con una llamada/carga en pantalla y comparar frames y janky%
adb shell dumpsys SurfaceFlinger --latency 2>&1 | head -40
```
Criterio E1: en reposo, sin frames nuevos en el periodo medido.

---

## 9. Riesgos de E1 y qué no prometo

| Riesgo | Mitigación |
| --- | --- |
| `ACTION_OUTSIDE` puede no llegar con ventana *wrap-content* | Se valida en la prueba 4; si falla, ventana de ancho completo con región táctil reducida |
| HyperOS puede bloquear `startActivity` desde el servicio | Ya se usa `PendingIntent` + `ActivityOptions` de BAL; si falla, se documenta |
| Los `DisplayCutout` de HyperOS pueden venir vacíos en contexto de servicio | `IslandGeometry` cae a `IslandDefaults` y la UI lo dice |
| Sin dispositivo, el "arreglo" de 5.1–5.4 se basa en tests, no en pantalla | Checklist §8.2 prioriza justo esos casos |
| Cambiar `dynamicIslandRoot` a estado por parámetro toca la UI que ya funciona | Cambio mecánico, cubierto por capturas antes/después en el mismo PR |

**Lo que no prometo:** que se vea "idéntico a iOS". Sin root no hay blur del fondo ajeno
(§`docs/DIAGNOSTICO-FASE0.md` 5.5), y la Isla seguirá siendo una ventana superpuesta, no parte de
SystemUI.

---

## 10. Orden recomendado y esfuerzo

| Fase | Contenido | Riesgo | Orden |
| --- | --- | --- | --- |
| E1.1 | Privacidad y borrado de actividades | Bajo | 1.º (bugs visibles) |
| E1.4a | Diagnóstico + `DisplayListener` | Bajo | 2.º (deja de haber fallos "mudos") |
| E1.2 | Calibración del cutout | Medio | 3.º (lo que más se nota) |
| E1.3 | Presupuesto de animación | Medio | 4.º |
| E1.4b | Estado por parámetro + capturas reales | Medio | 5.º (blindaje del diseño) |
| E1.5 | Versionado y cierre | Bajo | 6.º |

---

## 11. Firma estable: cómo se conserva

- **No toco** `signingConfigs`, el keystore ni el paso de `apksigner` del workflow. La configuración
  de firma estable (`HYPERISLAND_KEYSTORE_*`) queda igual.
- El APK actual sigue diciendo `Signing mode: ephemeral-private-rsa4096` porque **los 4 secrets aún
  no existen** (la API de GitHub me devuelve 403 para gestionarlos; solo tú puedes crearlos).

> ⚠️ **Orden importante**: si instalas el APK actual (clave efímera A), el siguiente build usará
> una clave efímera B y Android te exigirá **desinstalar**. Para evitarlo: crea los secrets
> (§`docs/FIRMA-APK.md`, 5 minutos) **antes** de instalar, y instala el primer APK que salga ya
> firmado con la clave estable. A partir de ahí, actualizaciones normales.

---

## 12. Qué necesito de ti para empezar

1. **Autorización** para ejecutar E1 en el orden de §10.
2. Confirmación de una decisión de producto: **120 Hz por defecto** (`FORCE_120HZ = true`) implica
   más consumo. ¿Lo dejamos así y añadimos presupuesto de animación (recomendado), o lo ponemos en
   `false` por defecto y que se active desde Ajustes?
3. Si quieres, el **checklist manual** (§8.2) lo puedo entregar como `docs/PRUEBAS-E1.md` junto al
   primer build de E1, para que lo rellenes mientras lo pruebas.

Sin tu autorización no escribo código: solo he leído el repositorio y añadido este documento.

---

## 13. Estado de ejecución (evidencia, no promesas)

Actualizado 2026-12-13. Cada fila se apoya en un run de CI concreto; **ninguna** en un dispositivo.

| Fase | Estado | Evidencia |
| --- | --- | --- |
| E1.1 Privacidad y borrado | ✅ Hecho | run `49157615048` (verde): `testDebugUnitTest` SUCCESS con `PrivacySignalsTest` (7 casos) |
| E1.4a Diagnóstico visible | ✅ Hecho | `overlay/OverlayDiagnostics.kt` + sección «7. Diagnóstico» en `SetupScreen`; run `49157615048` |
| E1.2 Servicio persistente (decisión 6.1) | ✅ Hecho | `service/IslandForegroundService.kt`; `lintDebug` SUCCESS en `49157615048` |
| Objetivo 2 (biometría honesta) | ✅ Hecho | `biometric/UnlockMethodResolver.kt` + `UnlockMethodResolverTest` (7 casos) |
| E1.2 Calibración automática del cutout | ⬜ Pendiente | — |
| E1.3 Presupuesto de animación / `DisplayListener` | ⬜ Pendiente | — |
| E1.4b Estado por parámetro + capturas de la Isla real | ⬜ Pendiente | — |
| E1.5 Versionado por run + cierre | ⬜ Pendiente | — |

### Correcciones verificadas por test (no por pantalla)

| Defecto | Test que lo fija |
| --- | --- |
| 5.1 punto de micrófono eterno | `micStaysOnWhileAnySourceIsActiveAndTurnsOffAtTheEnd` |
| 5.2 cámara trasera | `privacySignalsAreIndependentAndDerivedFromOwners` + filtro `LENS_FACING_FRONT` en el servicio |
| 5.3 «Grabando» por texto | heurística en `IslandNotificationListener.isRecordingNotification` (paquete **o** texto + acción de parar) |
| 5.4 borrado por paquete | `removingUnrelatedNotificationDoesNotKillChargingCard` |
| 5.5 pérdida del modo expandido | `transientNotificationRestoresExpandedMode` |

### Estado del APK

`Signing mode: ephemeral-private-rsa4096` (run `49157615048`). El gate añadido al workflow
**no publica** el APK con clave efímera: el build produce y verifica el APK, pero solo se commitea
`releases/BUILD_VERIFICATION.txt`. Para publicar hacen falta los 4 secrets `HYPERISLAND_KEYSTORE_*`
(ver `docs/FIRMA-APK.md`).
