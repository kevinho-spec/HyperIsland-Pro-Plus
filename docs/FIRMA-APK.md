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

## Ruta rápida sin ordenador (Termux + gh, sin copiar y pegar)

El script **solo vive en la rama de trabajo**, no en `main`:

```bash
pkg install openssl coreutils git gh
git clone -b arena/959ac806-hyperisland-pro-plus \
  https://github.com/kevinho-spec/HyperIsland-Pro-Plus.git
cd HyperIsland-Pro-Plus
bash tools/keystore/create-keystore.sh ~/keys
```

Crea tres archivos en `~/keys`: el `.p12`, su versión `.b64` y `hyperisland-secrets.env` (chmod 600).
Además **autocomprueba** el keystore recién creado y muestra la huella SHA-256 del certificado, que
es el mismo valor que luego publica el CI en `Signer #1 certificate SHA-256 digest`.

Subida de los 4 secrets con tu propia cuenta (el agente no puede: `gh secret list` le da 403):

```bash
gh auth login        # HTTPS → login por navegador
set -a; . ~/keys/hyperisland-secrets.env; set +a
gh secret set HYPERISLAND_KEYSTORE_BASE64 < ~/keys/hyperisland-release.p12.b64
gh secret set HYPERISLAND_KEYSTORE_PASSWORD --body "$HYPERISLAND_KEYSTORE_PASSWORD"
gh secret set HYPERISLAND_KEY_ALIAS         --body "$HYPERISLAND_KEY_ALIAS"
gh secret set HYPERISLAND_KEY_PASSWORD      --body "$HYPERISLAND_KEY_PASSWORD"
gh secret list
rm -f ~/keys/hyperisland-secrets.env
```

## Verificación tras crear los secrets (protocolo exacto)

1. El workflow se lanza solo con el siguiente push, o a mano desde **Actions → Build & Verify
   HyperIsland Pro+ APK → Run workflow**.
2. En `releases/BUILD_VERIFICATION.txt` deben cumplirse **las cuatro**:
   - `Signing mode: repository-secret`
   - `Keystore de los secrets validado (alias hyperisland).`
   - `Signer #1 certificate SHA-256 digest:` con el valor de **tu** clave
   - `=== CONTINUIDAD DE FIRMA ===` con `RESULTADO: misma firma` (a partir del segundo build)
3. Lanza un **segundo** build y comprueba que el `SHA-256 digest` del certificado es **idéntico**.
   Si coincide en dos runs distintos, la firma es estable de verdad.
4. Solo entonces instala: **primera vez hay que desinstalar** la versión con clave efímera
   (la que tengas del ciclo anterior). A partir de ahí, actualizaciones encima sin desinstalar.

## Qué valida el CI automáticamente ahora

| Comprobación | Dónde | Para qué |
| --- | --- | --- |
| `keytool -list` sobre el keystore de los secrets | paso *Prepare private release signing key* | Detecta base64 truncado, contraseña o alias equivocados **antes** de compilar |
| `apksigner verify --print-certs` del APK anterior vs el nuevo | paso *Verify signed release APK* | Avisa en el reporte si la identidad de firma cambió y hay que desinstalar |
| Gate de publicación | paso *Sync verified APK* | Nunca se publica un APK con clave efímera en la rama |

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
