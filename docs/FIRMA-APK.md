# Firma estable del APK (D2)

Objetivo: que **cada build nuevo se pueda instalar encima del anterior** sin desinstalar y sin
perder los ajustes de la isla.

## Por qué hace falta

Android identifica una app por `applicationId` **+ firma**. Si la firma cambia, el sistema rechaza
la actualización (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`) y hay que desinstalar primero.

El APK de la v3.1.0 que existe en la rama `arena/b56fe133-…` se firmó con una clave **efímera**
generada y destruida dentro del runner. Por eso, la **primera** instalación de la v4 sí requiere
desinstalar aquella versión (una única vez). A partir de ahí, con clave estable, las actualizaciones
son normales.

## Cómo activarlo (5 minutos, una sola vez)

1. En tu ordenador, con JDK 17+ o `openssl`:

   ```bash
   bash tools/keystore/create-keystore.sh
   ```

   Genera `hyperisland-release.p12`, su versión `…p12.b64` y una contraseña aleatoria.
   **Guarda la contraseña y el `.p12`** en tu gestor de contraseñas y en un backup.

2. En GitHub → **Settings → Secrets and variables → Actions → New repository secret**, crea:

   | Secret | Valor |
   | --- | --- |
   | `HYPERISLAND_KEYSTORE_BASE64` | contenido completo de `hyperisland-release.p12.b64` |
   | `HYPERISLAND_KEYSTORE_PASSWORD` | contraseña mostrada por el script |
   | `HYPERISLAND_KEY_ALIAS` | `hyperisland` |
   | `HYPERISLAND_KEY_PASSWORD` | la misma contraseña |

3. Lanza el workflow **Build & Verify HyperIsland Pro+ APK** (`workflow_dispatch`).
   En `releases/BUILD_VERIFICATION.txt` la línea `Signing mode:` debe decir
   **`repository-secret`**. Si dice `ephemeral-private-rsa4096`, los secrets no están llegando.

## Notas de seguridad

- La clave privada **nunca** entra en el repositorio: `.gitignore` excluye `*.p12`, `*.jks`,
  `*.keystore`, `keystore.properties` y `*.apk` fuera de `releases/`.
- El workflow borra la clave temporal del runner al terminar (`if: always()`).
- El agente que mantiene este repositorio **no puede leer ni escribir los secrets** (la API
  devolvió `403 Resource not accessible by integration`), así que la clave solo la ves tú.
- Alternativa sin secrets: el workflow cae automáticamente a clave efímera. Es funcional, pero
  cada build exigirá desinstalar antes de instalar.

## Si algún día quieres publicar en Google Play

La clave debe generarse con *Play App Signing* y **no** reutilizar esta. Además, una app basada en
servicios de accesibilidad para dibujar sobre la pantalla no cumple la política de Play; la
distribución directa por APK es el canal previsto.
