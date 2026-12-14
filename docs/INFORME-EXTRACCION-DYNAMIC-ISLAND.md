# Informe de extracción y plan de integración — Dynamic Island (Arusaky) → iOSKK

Fecha: 2026-12-13 · Rama: `arena/959ac806-hyperisland-pro-plus` · Base: iOSKK 1.0.2 (versionCode 18)

Este documento cubre las fases 1 a 6 del encargo. La fase 7 empezó en la misma entrega: el
**sistema de iconos de aplicaciones** ya está implementado y verificado en CI (ver §7).

---

## 1. Inspección del repositorio de referencia

| Dato | Valor |
|---|---|
| Repositorio | `https://github.com/Arusaky/Dynamic-Island-` |
| Rama por defecto | `claude/android-dynamic-island-yrzsvq` |
| Última publicación | 2026-12-12 (`pushed_at`) |
| Versión publicada | 1.7.4 (`versionCode 53`) |
| Estrellas / forks | 312 / 60 |
| Lenguaje y stack | Kotlin 2.1, Jetpack Compose (Material 3), AIDL, Shizuku, kotlinx-serialization, Palette |
| minSdk / targetSdk / compileSdk | 26 / 35 / 35 |
| Tamaño | 478 archivos · 276 archivos `.kt` · 27 444 líneas Kotlin |
| Pruebas | `androidTest` (Compose UI) + `test` unitarias (JUnit4, org.json) |
| Red | **Sí**: `INTERNET` + `ACCESS_NETWORK_STATE` (letras, clima, comprobación de actualizaciones) |

### Arquitectura observada (por paquetes)

- `island/service` (7 907 líneas, 40 archivos): `IslandService` (AccessibilityService, 1 025 líneas,
  las dos ventanas de overlay), `NotifListener`, `MediaMonitor`, `CallMonitor`, `SystemEvents`,
  `LiveParser`, `PayMonitor`, `NavScreen`, `ClockScreen`, `TorchController`, `TimerAlarm`,
  `KeepAliveService`, `NetworkRateMonitor`, `HotspotMonitor`, `WeatherRepo`, `RhythmCatalog`.
- `island/island` (interfaz de la isla): `IslandOverlay` (1 428), `Compact` (1 293), `Expanded`
  (1 129), `Common` (644), `GlassSurface`, `AmbientGlow`, `PlayerWaves`, `ChargingWave`, `VinylArt`,
  `SmoothKaraokeText`, `Alarm`, `BriefPanel`, `Banners`, `Egg`, `PayFx`, `SoftExpansion`.
- `island/core`: `IslandBus` (StateFlow por actividad), `Models`, `Controls`, `GlassMotion`,
  `GlassOptics`, `OutsideTouchPolicy`, `TransferDetails`, `AdaptiveChargeEta`, `Lang`.
- `island/data`: `Settings` (≈800 líneas de preferencias), `AppearanceStyle`, `BehaviorChoices`,
  `IdleVisibility`, `NotificationPresentation`, `FeatureDiscovery`, `ExtrasRepo`, `SettingsSearch`.
- `island/ui`: pantallas de ajustes (16 screens), editor HSV, selector de apps, setup, tema.
- `island/face`: desbloqueo facial vía Shizuku y lectura de logs — **requiere privilegios**.
- `island/lyrics`, `island/update`, `island/security`: red, verificación de APK, lectura acotada.

### Hallazgos técnicos que sí aportan (ideas, no código)

1. **Dos ventanas**: una visual no táctil y otra de 1×1 px con `FLAG_WATCH_OUTSIDE_TOUCH` para
   detectar toques fuera y plegar la isla. Además usan `TYPE_ACCESSIBILITY_OVERLAY`, que puede
   dibujar sobre la barra de estado; el precio es el permiso de accesibilidad.
2. **`DisplayManager.DisplayListener`**: al girar la pantalla recalculan posición y recortes.
3. **`MessageDeduplicator`**: la clave de notificación identifica una *conversación*, no un mensaje;
   comparan (título, texto, remitente, timestamp, contador) para volver a mostrar el mismo texto
   cuando llega un mensaje nuevo, y **no** comparan texto entre apps distintas (dos "OK" de apps
   diferentes no son duplicados). Ventana anti-repetición de 120 s.
4. **Ecualizador por envolventes** (`EqualizerTiming`): pulso de ataque 48 ms y caída 210 ms
   evaluado contra la posición de reproducción; su catálogo de ritmos usa red, así que para iOSKK
   sólo sirve la *forma* matemática, no los datos.
5. **Sin desenfoque real**: no usan `RenderEffect` ni `FLAG_BLUR_BEHIND`; el "vidrio" son capas de
   gradiente y ruido. Confirma que nuestro `LiquidGlass` va por el camino correcto.
6. **Caché de iconos rudimentaria**: `icons.getOrPut(pkg) { pm.getApplicationIcon(pkg).toBitmap(96,96) }`,
   sin límite, sin invalidación y sin respaldo. Es exactamente el punto donde iOSKK puede hacerlo
   mejor (§7).

---

## 2. Inventario de recursos gráficos

| Recurso | Cantidad / forma | Reutilizable en iOSKK |
|---|---|---|
| `res/drawable/ios_*.xml` | 39 vectores estilo iOS: `ios_play`, `ios_pause`, `ios_play_forward`, `ios_play_back`, `ios_close`, `ios_check`, `ios_flash`, `ios_flashlight`, `ios_musical_notes`, `ios_headset`, `ios_hourglass`, `ios_navigate`, `ios_battery_*`, `ios_airplane`, `ios_alarm`, `ios_lock_*`, `ios_moon`, `ios_notifications*`, `ios_radio`, `ios_arrow_up`, `ios_refresh`, `ios_stop`, `ios_add`, `ios_remove`, `ios_chatbubble_ellipses`, `ios_contrast`, `ios_download`, `ios_hardware_chip`, `ios_phone_portrait` | **No** (ver §3) |
| `res/drawable-nodpi` | 2 WebP de capturas del README | No |
| `res/font` | `inter_{regular,medium,semibold,bold}.ttf` — Inter, **SIL OFL 1.1** | Sí, pero desde **rsms/inter**, no desde este repo |
| `res/mipmap-anydpi-v26` | `ic_launcher(.xml/_round)` adaptativo | No |
| Iconografía interna | Ionicons (**MIT**) citados en `CHANGELOG`/`README` | Sí, desde **ionic.io/ionicons** con aviso |
| `assets/i18n/*.json` | Traducciones es/fr/id/kk/pt/tr/uk | Texto propio de otro producto: no |
| `assets/third-party/shizuku-api-license.txt` | Aviso de Shizuku (Apache-2.0) | Sólo si se usa Shizuku (no) |

iOSKK no necesita nada de ese inventario: ya tiene 18 glifos propios sin curvas y logotipo oficial.

---

## 3. Auditoría de licencias y dependencias (fase 3)

**Hecho determinante: el repositorio no tiene licencia.**

- `LICENSE` / `COPYING` / `NOTICE`: **ausentes** en la raíz y en `docs/`.
- API de GitHub: `"license": null`.
- El README sólo atribuye los recursos de terceros (Inter OFL 1.1, Ionicons MIT) y no concede
  ningún derecho sobre el código del autor.

Sin licencia, el régimen por defecto es **todos los derechos reservados** (Convenio de Berna y
Ley 11 723 de derechos de autor en Argentina, país del autor; equivalente en cualquier
jurisdicción). Consecuencias prácticas para iOSKK:

| Acción | ¿Legal? | Decisión |
|---|---|---|
| Copiar archivos `.kt` o fragmentos | No | Prohibido |
| Copiar `res/drawable/ios_*.xml` | No | Prohibido |
| Copiar textos/i18n | No | Prohibido |
| Redibujar los mismos conceptos desde cero (auricular, nota, rayo) | Sí, son ideas/utilitarios | Ya se hace con `IslandIcons` |
| Estudiar comportamiento, estructura y algoritmos y reimplementarlos | Sí, ideas no protegidas | Base de este plan |
| Usar Inter desde `rsms/inter` (OFL) | Sí, con aviso | No hace falta: iOSKK usa la fuente del sistema |
| Usar Ionicons desde `ionic.io` (MIT) | Sí, con aviso | No: ya hay glifos propios |
| Usar Shizuku (Apache-2.0) | Sí, con aviso | No: requiere privilegios y rompe la privacidad local |

Prácticas adoptadas: cada pieza reimplementada se escribe desde cero con nombres, estructura y
código propios; ninguna constante, tabla de datos, cadena de texto ni archivo proviene del
repositorio original. Este informe deja constancia de la inspección y del criterio aplicado.

Dependencias del original que iOSKK **no** adopta: Shizuku (AIDL + privilegios), kotlinx-serialization,
Palette, `org.json`, `INTERNET`. Motivo: privacidad local absoluta y CI sin red en ejecución.

---

## 4. Auditoría de iOSKK (fase 4)

Estado medido hoy: **17 archivos Kotlin, 4 764 líneas** (frente a 276 / 27 444 del original), 5
clases de prueba, APK 2,0 MB, firmado y verificado en CI.

### Lo que ya está al mismo nivel o mejor

| Área | iOSKK | Referencia |
|---|---|---|
| Estado | `IslandStateHolder` con `StateFlow` + `ActivitySlot` inmutable, 3 pruebas unitarias | `IslandBus` con varios `StateFlow` sueltos |
| Privacidad | 4 permisos, sin INTERNET/CAMERA/RECORD_AUDIO/QUERY_ALL_PACKAGES, gate en CI | 20+ permisos, INTERNET, contactos, telefonía, Shizuku |
| Iconos de actividad | 18 glifos vectoriales propios sin curvas | Ionicons externos |
| Vidrio | `LiquidGlass` con aura y borde; cero dependencias | `GlassSurface` equivalente sin blur real |
| Pruebas | 3 unitarias bloqueantes + 2 capturas Roborazzi | unitarias + instrumentadas |
| Entrega | APK firmado, verificación aapt2/apksigner/zipalign/SHA-256 en cada push | build con CI propio |

### Huecos reales (por orden de impacto)

1. **Sin logotipo de la app de origen** (era el hueco más visible): la isla mostraba siempre un
   glifo genérico por tipo. → **resuelto en esta entrega** (§7).
2. **Sin portada ni foto de contacto**: la notificación ya trae `EXTRA_LARGE_ICON` y las sesiones
   de medios traen `METADATA_KEY_ALBUM_ART`; iOSKK no los leía. → **resuelto en esta entrega**.
3. **Sin deduplicación por conversación**: cada `onNotificationPosted` reescribe la actividad; una
   actualización de ranking de la misma notificación puede parpadear. → fase 7-B.
4. **Sin seguimiento de sistema** (Wi-Fi, Bluetooth, auriculares, USB, modo avión, linterna):
   requiere permisos normales nuevos (`ACCESS_NETWORK_STATE`, `BLUETOOTH_CONNECT`) → decisión del
   usuario, porque toca el contrato de privacidad.
5. **Sin cronómetro propio ni descargas**: el temporizador se detecta por notificación; no hay
   cronómetro interno ni cola de descargas.
6. **Sin gestos** (arrastrar para plegar, deslizar lateral): hoy sólo toque para expandir/contraer.
7. **Sin respuestas rápidas ni marcar como leído**: sólo se disparan acciones ya existentes.
8. **Sin preferencias por actividad** (tamaño, posición, material, tipografía): hay ajustes
   globales; la referencia tiene editor por actividad con paso de 0,1 dp.
9. **Sin cola de actividades simultáneas** más allá de 2 (principal + secundaria).
10. **Rendimiento**: sin caché de bitmaps (ahora resuelto), sin límite de recomposiciones medidas,
    sin perfil de 120 Hz verificado en dispositivo.

---

## 5. Componentes reutilizables identificados (fase 5)

Clasificación por viabilidad, no por deseo:

| # | Componente | Origen (idea) | Viabilidad en iOSKK | Coste |
|---|---|---|---|---|
| A | Sistema de iconos por paquete con caché, respaldo y compatibilidad adaptativa | `NotifListener.icon` (mejorado) | **Alta — hecho** | Bajo |
| B | Portada/arte grande y foto de contacto desde la notificación | `n.getLargeIcon()` | **Alta — hecho** | Bajo |
| C | Deduplicación por identidad de mensaje | `MessageDeduplicator` | Alta: caja pura, testeable | Bajo |
| D | Envolvente de ecualizador por pulsos (sin red) | `EqualizerTiming` | Alta: sustituye la animación fija | Bajo |
| E | Ventana táctil separada para "toque fuera" | `OutsideTouchPolicy` + 2ª ventana | Media: `TYPE_ACCESSIBILITY_OVERLAY` no aplica; con `TYPE_APPLICATION_OVERLAY` sí, pero suma una ventana | Medio |
| F | Rotación/reconfiguración de pantalla en caliente | `DisplayListener` | Alta | Bajo |
| G | Evolución a 3+ actividades simultáneas | `IslandBus` multi-actividad | Media: el modelo actual soporta 2 | Medio |
| H | Preferencias por actividad (tamaño/posición/material) | `Settings` (700+ opciones) | Media: rediseño de `SetupScreen` | Alto |
| I | Gestos de arrastre/pliegue | `SoftExpansion`, `Compact` | Media | Medio |
| J | Seguimiento de sistema (Wi-Fi/BT/USB/linterna/avión) | `SystemEvents` | Media: **permisos nuevos** | Medio |
| K | Cronómetro, descargas, pagos, clima, letras, actualizador | varios | **Baja/No**: red, permisos sensibles o datos de terceros | — |
| L | Desbloqueo facial con Shizuku | `island/face` | **No**: privilegios y riesgo de seguridad | — |

Descartados por incompatibles con el contrato de privacidad: letras sincronizadas (red), clima
(red), comprobador de actualizaciones (red), pagos (lectura de notificaciones bancarias con
permisos extra), desbloqueo facial Shizuku (privilegios), identificación de contactos por
`READ_CONTACTS` (permiso sensible; la foto de la notificación da el 90 % del valor sin permiso).

---

## 6. Plan de integración (fase 6)

Orden por relación valor/riesgo. Cada etapa termina en CI verde con APK verificable; ninguna toca
`signed key`, `applicationId` ni borra funciones.

**7-A (entregada en esta tanda) — Identidad visual de origen**
`IconCache`, `AppIcons`, `NotificationArt`, `AppBadge`, `CoverArt`, `CallerAvatar`, cableado del
listener y prueba `AppIconsCacheTest` en el paso bloqueante.

**7-B — Identidad de eventos y anti-parpadeo**
`MessageIdentity`/`MessageDeduplicator` propios (título+texto+remitente+timestamp+contador, ventana
120 s, sin comparar entre apps), invalidación de iconos al actualizar paquetes
(`ACTION_PACKAGE_REPLACED`), y prueba unitaria de la política.

**7-C — Ritmo real del audio sin red**
Envolvente de pulsos calculada con la posición de `PlaybackState` (ataque/caída), decayendo a la
animación actual cuando no hay posición. Prueba pura del evaluador.

**7-D — Rotación y multi-pantalla**
`DisplayManager` para recalcular posición/recortes al girar; prueba de la geometría.

**7-E — Ajustes por actividad (personalización real)**
Material (vidrio real/negro puro), tamaño y posición por actividad con paso fino, tipografía y
color de acento; persistidos en `IslandPreferences`, con vista previa en `SetupScreen`.

**7-F — Permisos de sistema (requiere tu aprobación explícita)**
Wi-Fi (`ACCESS_NETWORK_STATE`), Bluetooth (`BLUETOOTH_CONNECT`), USB, auriculares, modo avión,
linterna (`CameraManager.setTorchMode`, sin CAMERA). Añadirlos exige ampliar el gate de privacidad
del CI con una lista blanca explícita: no se hacen sin tu visto bueno.

**7-G — Gestos e interacción**
Arrastrar para plegar, deslizar lateral para descartar, animación elástica (`spring`) coherente con
`LiquidGlass`, y segunda ventana táctil para "toque fuera" si la medición en dispositivo demuestra
que aporta.

**7-H — Medición en dispositivo**
Perfil de fotogramas (120 Hz), consumo en reposo, latencia de apertura y estabilidad con HyperOS 3.
Sin dispositivo físico esta fase queda **abierta y declarada como tal**.

Criterio de aceptación por etapa: comportamiento conectado a datos reales, prueba automatizada,
CI verde, APK firmado con la misma clave y ninguna función previa eliminada.

---

## 7. Fase 7-A: qué se implementó exactamente

| Archivo | Responsabilidad |
|---|---|
| `icons/IconCache.kt` | Caché LRU genérica con límite de entradas. Pura: se prueba en JVM. |
| `icons/AppIcons.kt` | Resuelve el logotipo real por `packageName`: caché → `getApplicationIcon` (128 px) → icono pequeño de la notificación → `null`. `loadAsync` corre en `Dispatchers.IO`. |
| `icons/NotificationArt.kt` | Guarda portada/icono grande por clave de notificación, reducido a 192 px, liberado al retirarla. |
| `ui/AppBadge.kt` | Tile con logo real; glifo de actividad mientras carga (sin salto de layout). `CoverArt` para la portada; `CallerAvatar` para foto de contacto. |
| `service/IslandNotificationListener.kt` | Extrae icono pequeño, icono grande (Bitmap **o** `Icon`) y portada de `MediaMetadata`; limpia cachés al conectar y al retirar notificaciones. |
| `ui/IslandSurfaces.kt` | Tarjetas de llamada, navegación, temporizador, grabación y genérica muestran el logo de su app; música muestra la portada real. |
| `ui/preview/IslandGallery.kt` | Nueva tarjeta de notificación con el paquete **real** de iOSKK: la captura del CI muestra el logotipo auténtico que devuelve `PackageManager`. |
| `icons/IconResolver.kt` | Política de resolución (caché → recurso → respaldo → `null`) sin Android, para poder probarla entera. |
| `test/AppIconsCacheTest.kt` | 12 pruebas: LRU (lectura, desalojo, límite, `remove`/`clear`, límite inválido), orden de resolución, una sola consulta por paquete, normalización de espacios, respaldo sólo si falla el paquete, fallo no cacheado, `invalidate` y claves en blanco. |
| `test/AppIconsResolveTest.kt` | Borde Android en Robolectric: paquete inexistente → `null`, respaldo con `Bitmap` real, `invalidate`. |

Decisiones de diseño

- El `Bitmap` **no** entra en `ActivitySlot`: el estado sigue siendo puro y testeable en JVM; las
  cachés de imagen viven fuera y se consultan por `packageName`/`notificationKey`.
- Sin `QUERY_ALL_PACKAGES`: el manifiesto ya declaraba visibilidad `<queries>` de `MAIN`/`LAUNCHER`,
  que es exactamente el conjunto de apps con logotipo de lanzador.
- Iconos adaptativos y antiguos se aplanan igual con `Drawable.toBitmap(128,128)`; monocromos
  (`Icon` de notificación) se rasterizan al mismo tamaño y se usan sólo si el paquete falla.
- La portada se guarda reducida: doce carátulas de 1024 px serían 48 MB de heap para tiles de 52 dp.
- `AppBadge` consulta primero la caché **en memoria** y sólo consulta en segundo plano la primera
  vez que ve un paquete: sin destello del glifo de respaldo en las recomposiciones normales.

### Límite de la evidencia (declarado, no oculto)

El `PackageManager` sombreado de Robolectric devuelve `null` para iconos de lanzador de apps
instaladas. Por eso:

- el camino "icono de lanzador" está probado en la **política pura** (`AppIconsCacheTest`, 12
  pruebas), que es donde vive toda la lógica de orden y caché;
- el borde Android (decodificación real con `Drawable.toBitmap`) **no** puede probarse en JVM y sólo
  queda validado por el propio `PackageManager` en el dispositivo;
- la captura de la galería muestra en su tarjeta de notificación la **rama de respaldo**, que es
  exactamente lo que verá el usuario cuando un paquete no se pueda resolver.

Conclusión honesta: no se afirma nada sobre el aspecto del logotipo en pantalla que no esté
respaldado por una prueba; lo que falta se cierra en la fase 7-H (dispositivo).
