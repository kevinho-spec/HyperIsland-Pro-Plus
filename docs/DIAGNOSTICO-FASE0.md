# HyperIsland · Fase 0 — Diagnóstico técnico y arquitectura propuesta

> Documento de la **TAREA 1** (inspección, verificación de entorno, arquitectura y plan).
> **Estado: no se ha modificado ni eliminado ningún archivo existente.** Este documento es el
> único archivo nuevo. No se ha instalado ninguna dependencia, ni se ha compilado nada.
>
> Fecha: 2026-12-13 · Rama: `arena/959ac806-hyperisland-pro-plus` (base `main` @ `958c3ac`)

---

## 1. Resumen ejecutivo

| Pregunta | Respuesta corta |
| --- | --- |
| ¿Hay código Android en el repositorio? | **No.** `main` solo contiene **2 archivos ZIP** y 1 workflow. Cero archivos `.kt`, cero `gradlew`, cero proyecto Gradle. |
| ¿Los ZIP contienen un proyecto Android? | **Sí**, un proyecto Kotlin + Compose v3.0.0 completo (y, aparte, una demo web Vite/React que embebe ese mismo proyecto). |
| ¿Existe trabajo previo compilado? | **Sí.** Una rama **no fusionada** (`arena/b56fe133-…`, 14 días de antigüedad) tiene la v3.1.0 y un **APK release firmado y verificado** commiteado en `releases/`. |
| ¿Se puede compilar APK en este sandbox? | **No.** No hay JDK, Gradle ni Android SDK, y las descargas necesarias (`dl.google.com`, `services.gradle.org`, Maven Central, Maven de Google) están **bloqueadas** por la red del sandbox. |
| ¿Hay una vía viable para producir un APK instalable? | **Sí: GitHub Actions** (runner `ubuntu-latest` con internet completo, repo público = minutos gratis ilimitados). Ya está probado en este mismo repo: 2 builds verdes. |
| ¿La app actual cumple el objetivo "Liquid Glass"? | **No.** El código existente tiene estética Apple básica (negro, un degradado, resorte); **no hay** shaders, blur, capas de refracción ni sistema de diseño de cristal. Ahí hay trabajo real de diseño. |

**Veredicto:** el proyecto es viable y el camino crítico no es "¿funciona Android?", sino **"¿cómo construimos sin toolchain local?"**. La respuesta es CI-first. Antes de escribir una línea de código hay **4 decisiones** que necesito de ti (sección 11).

---

## 2. Inventario real del repositorio

```
/home/user/HyperIsland-Pro-Plus
├── .github/workflows/blank.yml                             543 B   → build CI (bug: compila desde el ZIP, no desde fuentes)
├── HyperIsland-ProPlus-Android16-RedmiNote13ProPlus.zip   119 KB   → proyecto Android Studio v3.0.0
├── develop-android-dynamic-island.zip                      11.7 MB → demo web Vite/React + copia del proyecto + 13 MB de bundle base64
└── docs/DIAGNOSTICO-FASE0.md                                  (este archivo, nuevo)
```

`git status`: **limpio** (0 modificaciones, 0 archivos sin seguimiento antes de este documento).
`git log`: un solo commit (`958c3ac Update blank.yml`).

### 2.1 Contenido de `HyperIsland-ProPlus-Android16-RedmiNote13ProPlus.zip` (119 KB)

Proyecto **Android nativo** completo, listo para abrir en Android Studio:

| Elemento | Estado |
| --- | --- |
| `settings.gradle.kts`, `build.gradle.kts`, `app/build.gradle.kts` | Correctos; usan catálogo de versiones (`gradle/libs.versions.toml`) |
| `gradle/wrapper/` (jar + properties) | Completo, Gradle **8.14.3** |
| AGP / Kotlin / Compose BOM | **8.13.2 / 2.2.21 / 2025.11.01** |
| `compileSdk` / `targetSdk` / `minSdk` | **36 / 36 / 31** |
| Código Kotlin | 7 archivos, ~1 900 líneas |
| Recursos, iconos adaptativos, tema | Presentes |
| Ruido | 1 archivo `.gradle/` (caché de build) y `build/` dentro del ZIP: debería ir fuera de control de versiones |

Los 7 archivos Kotlin:

```
MainActivity.kt                     145 líneas  Pantalla de permisos + editor de posición
config/IslandDefaults.kt             41         Calibración por defecto
config/IslandPreferences.kt         149         SharedPreferences + StateFlow
state/IslandStateHolder.kt          427         Estado global de la Isla
service/DynamicIslandOverlayService.kt 571      Accesibilidad: ventana overlay + ComposeView
service/IslandNotificationListener.kt  370      Notificaciones → actividades en vivo
ui/DynamicIslandComposable.kt       714         Isla (Compose)
ui/SetupScreen.kt                   437         Ajustes/onboarding
```

### 2.2 Contenido de `develop-android-dynamic-island.zip` (11.7 MB, 548 entradas)

App **web** (Vite + React + TypeScript) tipo "HyperIsland Studio": simulador de la isla sobre un
marco de teléfono, panel de disparadores, inspector de calibración y un `ApkExportModal`.
Incluye:

- `src/generated/androidApkBundle.ts` — **13.3 MB**: un APK en base64 incrustado en el bundle web.
- `src/generated/androidProjectBundle.ts` — 188 KB: el proyecto Android como texto, para exportarlo.
- `android-project/` — copia del proyecto (con `build/intermediates/` ya generados).
- `scripts/*.mjs` — utilidades de sincronización/verificación del APK embebido.

**Conclusión:** es un artefacto de prototipado/entrega, no el proyecto de producción. Útil como
referencia de diseño (el simulador muestra la intención visual), **no** como base de código.

### 2.3 Rama no fusionada `arena/b56fe133-hyperisland-pro-plus` (commit `75f52fc`)

Trabajo previo **completo y superior** al del ZIP. En el remoto, **sin fusionar a `main`**:

- Proyecto en la raíz del repo (no en ZIP), versión **3.1.0** (`versionCode 4`).
- Nuevo archivo `state/ChargingEstimator.kt` y **test unitario** `IslandStateHolderTest.kt`.
- Firmado de release configurable por `keystore.properties` o variables de entorno.
- Workflow `build-apk.yml` que: `assembleDebug` → `testDebugUnitTest` → `lintDebug` →
  `assembleRelease` → `zipalign -p 4` → `apksigner` (V2+V3) → verificación con
  `aapt2`/`apksigner`/`zipalign`/`unzip` → **commit automático del APK** en `releases/`.

**APK ya verificado (datos reales, no supuestos).** Descargué el árbol de esa rama y comprobé el
APK yo mismo:

| Comprobación | Resultado |
| --- | --- |
| Tamaño / integridad | 1 743 865 B · `unzip -t` → **sin errores** |
| `package` | `com.hyperisland.redminote13proplus` · `versionCode 4` · `versionName 3.1.0` |
| `minSdk` / `targetSdk` / `compileSdk` | **31 / 36 / 36** (Android 16) |
| Firma | `apksigner`: **v1 false, v2 false, v3 true** — RSA 4096, clave **efímera** (se borra tras el build) |
| Permisos declarados | solo `SYSTEM_ALERT_WINDOW` (+ permiso interno de receivers) |
| Contenido | `classes.dex` 1.5 MB, 4 ABI de `libandroidx.graphics.path.so`, baseline profile |
| Registro de build | `releases/BUILD_VERIFICATION.txt` con salida real de CI de los 4 pasos (todos SUCCESS) |

**Dos consecuencias importantes:**

1. Ese APK **no se puede volver a firmar** (clave efímera destruida) → cualquier build futuro
   tendrá otra firma y Android pedirá **desinstalar antes de instalar** (y se pierden ajustes).
2. Los 2 *artifacts* de Actions caducan el **~2026-12-28**, pero el APK **commiteado en la rama no
   caduca**: es la entrega duradera.

### 2.4 Bug visible en el workflow actual de `main` (`blank.yml`)

```bash
PROJECT_DIR="$(dirname "$(find proyecto -name gradlew -type f | head -n 1)")"
if [ -z "$PROJECT_DIR" ]; then ... fi      # ← esta comprobación nunca salta
```

`dirname ""` devuelve `"."`, no vacío: el guard **no protege de nada**. Además el workflow
compila el proyecto **de dentro del ZIP**, no las fuentes del repositorio, de modo que cualquier
cambio real de código sería ignorado. El último *run* en `main` falló en 23 s; **no he podido leer
sus logs** (el host de logs está bloqueado, ver §3.2), así que no afirmo la causa exacta.

---

## 3. Verificación del entorno de compilación

### 3.1 Herramientas presentes / ausentes

| Herramienta | Estado | Consecuencia |
| --- | --- | --- |
| JDK / `javac` (`JAVA_HOME`) | ❌ **ausente** | Gradle no arranca: Gradle y AGP exigen JVM |
| Gradle (`gradle`) | ❌ ausente | solo habría wrapper, y su distribución está bloqueada |
| Android SDK (`ANDROID_HOME`, `sdkmanager`, `aapt2`, `apksigner`, `d8`) | ❌ **ausente** | no se puede compilar recursos, ni dexear, ni firmar |
| Emulador / dispositivo (`adb`) | ❌ ausente | **no hay pruebas en dispositivo**: no puedo validar UI ni gestos |
| `git` + `gh` (autenticado como `kevinho-spec`, **admin** del repo) | ✅ | puedo leer el repo, lanzar workflows y mirar checks |
| Node 22.22.3 / npm 10.9.8, Python 3.11.2, `unzip`, `curl` | ✅ | utilidades auxiliares |
| SO / HW | Debian 12 · **2 vCPU** · **3.8 GB RAM** · 20 GB libres | insuficiente incluso con SDK para un build cómodo |
| Repo `kevinho-spec/HyperIsland-Pro-Plus` | **público** | GitHub Actions = **gratis, sin límite de minutos** |

### 3.2 Conectividad de red (medida, no supuesta)

| Host | Código | Necesario para |
| --- | --- | --- |
| `dl.google.com` | **000 (bloqueado)** | Android SDK, Maven de Google (AGP, AndroidX) |
| `services.gradle.org` | **000 (bloqueado)** | distribución de Gradle del wrapper |
| `api.adoptium.net` | **000 (bloqueado)** | descargar el JDK |
| `repo1.maven.org` / `repo.maven.apache.org` | **000 (bloqueado)** | Kotlin, Compose, coroutines |
| `plugins.gradle.org` | **000 (bloqueado)** | plugins de Gradle |
| `objects.githubusercontent.com` | **bloqueado** (redirección de *assets* y *artifacts*) | descargar APK/JDK ya publicados |
| `results-receiver.actions.githubusercontent.com` | **bloqueado** | leer logs de runs antiguos |
| `raw.githubusercontent.com` | **bloqueado** | leer archivos sueltos del remoto |
| `github.com`, `api.github.com`, `codeload.github.com` | **200** | git, API, tarballs de ramas |
| `registry.npmjs.org`, `pypi.org` | **200** | paquetes de test/utilidades |

> **Prueba empírica:** la descarga del JDK Temurin devolvió `302` hacia
> `objects.githubusercontent.com` y ahí se cortó. Lo mismo ocurre con los *artifacts* de Actions.

### 3.3 Conclusión del entorno

> **Es imposible generar un APK dentro de este sandbox.** No es cuestión de instalar paquetes: sin
> JDK, sin SDK y con Maven bloqueado, ni el *wrapper* ni AGP pueden resolverse.

**Ruta de compilación obligatoria: GitHub Actions.** Ya demostrada en este repo (2 builds verdes,
APK verificado). Modelo de trabajo: yo escribo el código y el CI, el CI compila y **commitea el APK
en la rama**, y tú lo descargas desde GitHub. La única cosa que yo no puedo hacer es descargar el
binario (host bloqueado); el enlace público sí te sirve a ti.

---

## 4. Qué necesitamos exactamente para un APK instalable

| # | Requisito | Estado | Notas |
| --- | --- | --- | --- |
| 1 | Código fuente Kotlin/Compose en el repo | ❌ **falta en `main`** | a importar (decisión D1) |
| 2 | Proyecto Gradle + wrapper | ⚠️ existe en el ZIP / rama previa | versiones ya probadas en CI |
| 3 | AGP 8.13.2 + Kotlin 2.2.21 + Compose BOM 2025.11.01 | ✅ validado por builds reales | no hay que "adivinar" versiones |
| 4 | SDK Platform 36 + Build-Tools 36.0.0 | ✅ lo instala el CI (`sdkmanager`) | `compileSdk 36` |
| 5 | Workflow que compile desde **fuentes del repo** | ❌ `blank.yml` compila desde el ZIP | hay que reescribirlo |
| 6 | Firma | ⚠️ hoy **efímera** | decisión D2 (clave estable) |
| 7 | Permiso de instalación en HyperOS | requiere acción tuya | "Ajustes restringidos" + orígenes desconocidos |
| 8 | Verificación de instalabilidad | `aapt2` + `apksigner` + `zipalign` en CI | ya implementado en la rama previa |

**Tiempo de CI medido en este repo:** build + tests + lint + release firmado ≈ **5 min** por push.

---

## 5. Arquitectura técnica propuesta

### 5.1 Principio rector

Una isla estilo iOS en Android **sin root** solo puede ser **una ventana superpuesta**, nunca parte
del sistema. Todo el diseño parte de esa restricción.

| Opción | Permiso | Sobre barra de estado | En pantalla de bloqueo | Veredicto |
| --- | --- | --- | --- | --- |
| **`TYPE_ACCESSIBILITY_OVERLAY`** (servicio de accesibilidad) | Accesibilidad | **Sí** | **Sí** | ✅ **elegida** |
| `TYPE_APPLICATION_OVERLAY` | "Mostrar sobre otras apps" | Limitado por OEM | No de forma fiable | solo como respaldo |
| Hook en SystemUI | root / firma de sistema | Sí | Sí | ❌ descartado |

Coste de la elección, dicho sin adornos: la isla es una **capa ajena** al sistema. No puede
interceptar toques de la barra de estado real, no participa del *layout* del sistema, y en algunas
ROMs puede quedar tapada por otras superposiciones o por el panel de la isla nativa de HyperOS.

### 5.2 Diagrama

```
                        ┌──────────────────────────────────────────┐
   NotificationListener │  fuentes de actividad (Sources)          │
   MediaSession.Token   │  NotificationSource · MediaSource        │
   Battery broadcast    │  CallSource · TimerSource · NavSource     │
   Camera/AudioService  │  ChargingSource · PrivacySource          │
   ACTION_USER_PRESENT  │  UnlockSource · AudioDeviceSource        │
                        └───────────────────┬──────────────────────┘
                                            │ IslandEvent (Canales/Flow)
                                            ▼
                        ┌──────────────────────────────────────────┐
                        │  IslandCore (Kotlin puro, testeable JVM)  │
                        │  PriorityArbiter → IslandReducer          │
                        │  IslandUiState (StateFlow, inmutable)     │
                        └───────────────────┬──────────────────────┘
                                            │ StateFlow<IslandUiState>
                        ┌───────────────────▼──────────────────────┐
                        │  IslandOverlayService (Accessibility)     │
                        │  WindowManager + ComposeView              │
                        │  Gestos · Calibración · Frame pacing      │
                        └───────────────────┬──────────────────────┘
                                            │
                        ┌───────────────────▼──────────────────────┐
                        │  DesignSystem "Liquid Glass"              │
                        │  AGSL RuntimeShader · capas · specular    │
                        │  Tokens · Motion (spring iOS-like)        │
                        └──────────────────────────────────────────┘
        MainActivity (onboarding, permisos, editor en vivo, módulos)
```

### 5.3 Módulos Gradle

**Fase inicial (recomendada): 2 módulos** — el CI corre en 2 vCPU y cada módulo encarece el
build; la modularidad prematura aquí no paga.

```
:app        → Activity, onboarding, ajustes, DI manual, wiring
:core       → Kotlin puro (modelo, reducer, árbitro, formatos, estimadores) → tests JVM
             (ui/designsystem/servicios viven en :app con paquetes claros)
```

**Cuando el proyecto supere ~6–8 k líneas**, se parte en: `:designsystem`, `:island-core`,
`:island-overlay`, `:sources`. Paquetes previstos desde el día 1 para que esa extracción sea mecánica:

```
com.hyperisland.island
├── core/        modelo, reducer, prioridad, tiempo (sin Android)
├── designsystem/ LiquidGlass, tokens, motion, shaders (.agsl)
├── overlay/     servicio, ventana, gestos, calibración, frame pacing
├── sources/     notificaciones, media, llamadas, batería, privacidad
└── app/         MainActivity, onboarding, settings
```

### 5.4 Decisiones técnicas clave

| Tema | Decisión | Por qué |
| --- | --- | --- |
| Estado | `StateFlow<IslandUiState>` inmutable + reducer puro + árbitro de prioridad | testeable en JVM, sin dispositivo; base de la rama previa ya validada |
| UI en overlay | `ComposeView` con `LifecycleOwner`/`SavedStateRegistryOwner` propios | el camino ya compilado y funcionando; alternativa nativa solo si falla el rendimiento |
| Animación | `Animatable` + spring, **solo** `graphicsLayer` (sin re-layout por frame) | 120 Hz reales exigen evitar medidas/recomposiciones por frame |
| Efectos de cristal | **AGSL `RuntimeShader`** (API 33+) + `RenderEffect` | refracción/especular reales por píxel, sin librerías de terceros |
| Calibración | leer `WindowMetrics` + `DisplayCutout` en runtime; sliders como respaldo; perfil guardado por dispositivo | **nunca** hardcodear píxeles del Redmi |
| Fuentes | `NotificationListenerService` + `MediaSession.Token` + broadcasts | cero INTERNET, cero permisos invasivos |
| Batería | ventana estática en reposo; animación solo con actividad activa; sin `wakelock` | un overlay animado a 120 Hz siempre encendido es un problema real de batería |
| Rendimiento | medir con `gfxinfo`/`FrameMetrics` en tu dispositivo, no "a ojo" | yo no tengo dispositivo: la validación final es tuya |

### 5.5 El objetivo "Liquid Glass": qué es posible y qué no

Lo que **sí** se puede hacer (y no existe hoy en el código):

1. **Refracción simulada por shader (AGSL):** el campo de color detrás del cristal se sintetiza
   (tinte de actividad + degradado + ruido) y se refracta con un desplazamiento dependiente de la
   normal del borde → efecto "lupa" en los cantos.
2. **Bisel especular:** trazo interior de 1 px con brillo arriba/oscuro abajo + barrido de luz
   animado.
3. **Grano anti-banding:** ruido hash de bajo coste (AMOLED de 10 bits muestra banding sin él).
4. **Profundidad real:** sombras multicapa (la elevación estándar es invisible sobre negro).
5. **Morfing líquido:** interpolación de `Path` entre píldora y tarjeta expandida con spring con
   rebote (el "blob" característico de iOS).
6. **Blur real del contenido propio** (`RenderEffect.createBlurEffect`, API 31+) para el texto/arte
   que va *sobre* el cristal.

Lo que **no** se puede hacer sin root, y hay que decirlo antes de prometerlo:

> **No es posible desenfocar el fondo ajeno** (el escritorio, otra app) desde una ventana overlay.
> `RenderEffect` actúa sobre el contenido **propio** de la ventana. La única vía sería
> `MediaProjection` (capturar pantalla), que implica permiso explícito, una notificación
> persistente y **1 frame de retraso** → visualmente peor. Queda como "modo experimental"
> opcional, nunca como base del diseño.

Recomendación honesta: a 30–50 dp de alto (tamaño de la isla), la diferencia entre blur real y una
refracción bien simulada es prácticamente indistinguible. El "cristal líquido" se vende con **bordes,
luz y movimiento**, no con blur.

---

## 6. Cómo verificaremos sin dispositivo (transparencia total)

| Nivel | Herramienta | Qué demuestra | Qué **no** demuestra |
| --- | --- | --- | --- |
| Unitarias JVM | JUnit 4 (ya usado) | lógica de estado, prioridades, estimadores | nada visual |
| Lint + R8 | `lintDebug`, `assembleRelease` | calidad estática, firmado, tamaño | comportamiento real |
| Verificación de APK | `aapt2`/`apksigner`/`zipalign` | que el APK es instalable y está bien firmado | que se vea bien |
| **Screenshots en JVM** | Paparazzi o Roborazzi *(requiere tu aprobación de dependencia)* | render real de Compose a PNG **en el CI**, commitado a la rama → **yo puedo revisar el diseño visualmente** | fidelidad 100 % de shaders/AGSL |

Si no se aprueba el nivel de screenshots, mi única retroalimentación visual serán tus capturas. Con
screenshots en CI el ciclo "diseño → veo → corrijo" no depende de ti.

---

## 7. Plan de desarrollo por etapas

Cada etapa termina en un artefacto **verificable**, no en "creo que funciona".

### E0 · Línea base y CI verde — *~1 sesión*
- Importar la base elegida (D1) al repo **sin borrar los ZIP** (quedan como archivo histórico).
- `.gitignore` correcto (fuera `build/`, `.gradle/`, `local.properties`, `*.keystore`).
- Reemplazar `blank.yml` por un pipeline que compile **desde las fuentes del repo**.
- **Aceptación:** run verde + APK en `releases/` + `BUILD_VERIFICATION.txt` con datos reales.

### E1 · Esqueleto de la app v4.0 y "isla mínima" — *~1 sesión*
- Paquetes `core/designsystem/overlay/sources/app`, sin lógica heredada innecesaria.
- Overlay que dibuja una píldora negra calibrada sobre el agujero de la cámara, con tap para
  expandir/contraer.
- **Aceptación:** APK instalable que muestra una píldora estable a 120 Hz sin fugas de memoria.

### E2 · Motor de estado + fuentes de actividad — *~2 sesiones*
- `IslandEvent`, `PriorityArbiter`, `IslandReducer` + tests JVM.
- Notificaciones (música, llamadas, mensajes, temporizador, navegación), carga y desbloqueo.
- **Aceptación:** tests verdes cubriendo prioridad/expiración/dos actividades simultáneas.

### E3 · Ventana, gestos y calibración — *~2 sesiones*
- Gestos Apple: tap expande, doble tap abre la app, toque fuera contrae, swipe colapsa.
- Calibración runtime con `WindowMetrics` + `DisplayCutout`, sliders y perfil persistido.
- Gestión de rotación/landscape/split-screen, lock screen, `ACTION_USER_PRESENT`.
- **Aceptación:** editor en vivo que no deja la isla fuera de pantalla en ninguna orientación.

### E4 · Sistema de diseño Liquid Glass — *~3 sesiones*
- Tokens (radios, luces, tintes, sombras), `LiquidGlassSurface` con AGSL, bisel, grano, specular.
- Animaciones tipo iOS: morfing, spring, expansión por fases, haptics.
- **Aceptación:** screenshots en CI que reviso y apruebo; 60 fps estables en tu dispositivo
  (medido con `gfxinfo` por ti).

### E5 · Onboarding HyperOS 3 + ajustes + fiabilidad — *~2 sesiones*
- Guía paso a paso de los 4 permisos, incluido **"Permitir ajustes restringidos"** y autostart.
- Detección de conflicto con la isla nativa de HyperOS.
- Presupuesto de batería y arranque tras reinicio.
- **Aceptación:** instalación de cero a funcionando siguiendo solo la app.

### E6 · Release endurecido — *~1 sesión*
- R8 + baseline profile, tamaño final, firma estable (D2), Release de GitHub con el APK.
- **Aceptación:** APK release verificado (v2/v3, zipalign, `aapt2 badging`) y documentado.

**Orden deliberado:** primero *que exista APK* (E0–E1), luego *que sea correcto* (E2–E3), luego
*que sea bonito* (E4). El diseño visual es lo que más iteración consume y necesita tu ojo.

---

## 8. Riesgos y limitaciones (sin maquillar)

| # | Riesgo | Impacto | Mitigación |
| --- | --- | --- | --- |
| R1 | **Sin build local**: todo pasa por CI (~5 min/ciclo) | iteración lenta | commits agrupados, caché de Gradle en CI, `workflow_dispatch` |
| R2 | **Sin dispositivo** en mi lado | no verifico UI, gestos, batería, HyperOS | screenshots en CI + tu instalación con reporte |
| R3 | Firma efímera → reinstalar exige desinstalar | pierdes ajustes en cada build | D2: keystore estable en *Actions secret* |
| R4 | **No hay blur del fondo ajeno** | expectativa "Liquid Glass" mal calibrada | refracción simulada + sección 5.5 explicada |
| R5 | AGSL en Mali-G610 (Dimensity 7200‑Ultra) | shader puede ir lento o verse distinto | ruta alternativa con capas de gradiente, medir en tu equipo |
| R6 | HyperOS 3 mata servicios en segundo plano | la isla desaparece | guía autostart + sin restricciones de batería; sin foreground service invasivo |
| R7 | Isla nativa de HyperOS 3 (Super Island) | solapamiento visual | detección + instrucción de desactivarla |
| R8 | "Ajustes restringidos" bloquea accesibilidad en sideload | no arranca | onboarding específico (ya documentado en la rama previa) |
| R9 | Compose en ventana overlay (ciclo de vida manual) | cuelgues si se gestiona mal | `LifecycleOwner`/`SavedStateRegistry` propios, `DisposeOnDetachedFromWindow`, tests |
| R10 | Política de Google Play | no publicable en tienda | distribución directa (uso personal); no es un problema aquí |
| R11 | `gh` sin permiso sobre *secrets* (403 verificado) | no puedo crear el keystore secreto | lo configuras tú en la UI de GitHub, o aceptamos firma efímera |

**Datos del dispositivo (ficha oficial mi.com / GSMArena):** 6.67" AMOLED **1220×2712**, **446 ppi**,
hasta **120 Hz**, Dimensity 7200‑Ultra (**Mali‑G610 MC4**), 5000 mAh / 120 W, Android 13 → **Android 16
con HyperOS 3**. Aun así, **todo el layout se calcula en runtime**: si la ficha y el terminal no
coinciden, la app no se rompe.

---

## 9. Cumplimiento de tus reglas en esta tarea

| Regla | Cumplimiento |
| --- | --- |
| No eliminar archivos existentes | ✅ nada eliminado (`git status` limpio + este doc) |
| No modificar nada todavía | ✅ ni un byte de código, Gradle o workflow tocado |
| No instalar dependencias sin autorización | ✅ cero instalaciones (ni `pip`, ni `npm`, ni `apt`) |
| No inventar resultados de pruebas | ✅ todo dato viene de comandos ejecutados aquí o de logs de CI del repo; lo que no pude leer, está marcado como no leído |
| Priorizar herramientas gratuitas | ✅ GitHub Actions (repo público = gratis), AGP/SDK/Android Studio gratis, JUnit y shaders propios; ninguna dependencia de pago |

---

## 10. Lo que propongo (recomendación, no decisión unilateral)

1. **Base de código: la rama `arena/b56fe133-…` (v3.1.0)**, no el ZIP. Está un escalón por encima,
   tiene tests y su pipeline ya produjo un APK verificado. Los ZIP quedan intactos como histórico.
2. **Importar a esta rama** como punto de partida, y a partir de ahí **refactorizar hacia la
   arquitectura de §5** (no reescribir 2 900 líneas a ciegas: se migra por etapas con CI verde).
3. **Construir siempre en GitHub Actions**, con el APK commiteado en `releases/`.
4. **Liquid Glass se construye en E4**, con screenshots en CI para que yo pueda iterar el diseño
   sin depender de tus capturas.

---

## 11. Decisiones que necesito de ti antes de tocar código

| ID | Decisión | Opciones |
| --- | --- | --- |
| **D1** | Punto de partida | (a) rama previa v3.1.0 *(recomendado)* · (b) ZIP v3.0.0 · (c) desde cero absoluto |
| **D2** | Firma del APK | (a) keystore estable en *secret* (tú lo pegas en GitHub) *(recomendado)* · (b) efímera (desinstalar en cada build) |
| **D3** | `minSdk` | (a) 31 como ahora · (b) **34** *(recomendado: menos ramas legacy)* · (c) 36 (solo Android 16, máxima limpieza) |
| **D4** | Verificación visual | (a) añadir screenshots en CI (Paparazzi/Roborazzi, requiere dependencia) · (b) sin dependencias extra: reviso con tus capturas |
| **D5** | Alcance de arranque | (a) E0+E1 ya · (b) solo E0 (CI + APK) · (c) plan completo E0–E6 |

Sin tu autorización no escribo código, no instalo nada y no lanzo builds.
