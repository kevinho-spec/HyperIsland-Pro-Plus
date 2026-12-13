#!/usr/bin/env bash
# ---------------------------------------------------------------------------------------------
# HyperIsland Pro+ · crea la clave de firma ESTABLE del APK
#
# Ejecútalo TÚ. El agente no puede: no hay JDK en su sandbox y la API de GitHub le da 403 para
# crear secrets.
#
#   Uso:  bash tools/keystore/create-keystore.sh [directorio_salida]
#   Requisitos: keytool (JDK 17+) o, en su defecto, openssl. En Termux basta con openssl.
#
# Crea en el directorio de salida:
#   hyperisland-release.p12        la clave privada (guárdala para siempre)
#   hyperisland-release.p12.b64    el mismo archivo en una línea (va al secret BASE64)
#   hyperisland-secrets.env        contraseña + alias, para subirlos con `gh` sin copiar a mano
#
# ⚠️ Si pierdes el .p12 y la contraseña no podrás volver a publicar una actualización que se
#    instale encima de la que ya tengas en el teléfono.
# ---------------------------------------------------------------------------------------------
set -euo pipefail

OUT_DIR="${1:-.}"
ALIAS="hyperisland"
OUT="$OUT_DIR/hyperisland-release.p12"

if [ -f "$OUT" ]; then
  echo "ERROR: $OUT ya existe. Muévelo antes de continuar (no lo sobreescribo)." >&2
  exit 1
fi
mkdir -p "$OUT_DIR"

# Contraseña aleatoria de 24 bytes en hexadecimal (se muestra una sola vez).
PASS="$(LC_ALL=C tr -dc 'a-f0-9' </dev/urandom | head -c 48)"

if command -v keytool >/dev/null 2>&1; then
  keytool -genkeypair -noprompt \
    -storetype PKCS12 \
    -keystore "$OUT" \
    -storepass "$PASS" \
    -keypass "$PASS" \
    -alias "$ALIAS" \
    -keyalg RSA -keysize 4096 -validity 10000 \
    -dname "CN=HyperIsland Pro Plus, OU=Android Native, O=HyperIsland, C=PA"
  TOOL="keytool"
elif command -v openssl >/dev/null 2>&1; then
  TMP="$(mktemp -d)"
  # CA:FALSE como cualquier certificado de firma de app (algunas versiones viejas de openssl no
  # soportan -addext, así que hay plan B sin esas extensiones).
  openssl req -x509 -newkey rsa:4096 -nodes -days 10000 \
    -subj "/CN=HyperIsland Pro Plus/OU=Android Native/O=HyperIsland/C=PA" \
    -addext "basicConstraints=critical,CA:FALSE" \
    -addext "keyUsage=critical,digitalSignature" \
    -keyout "$TMP/key.pem" -out "$TMP/cert.pem" >/dev/null 2>&1 \
  || openssl req -x509 -newkey rsa:4096 -nodes -days 10000 \
    -subj "/CN=HyperIsland Pro Plus/OU=Android Native/O=HyperIsland/C=PA" \
    -keyout "$TMP/key.pem" -out "$TMP/cert.pem" >/dev/null 2>&1
  openssl pkcs12 -export -name "$ALIAS" \
    -inkey "$TMP/key.pem" -in "$TMP/cert.pem" \
    -out "$OUT" -passout "pass:$PASS"
  rm -rf "$TMP"
  TOOL="openssl"
else
  echo "ERROR: necesitas keytool (JDK 17+) u openssl instalados." >&2
  exit 1
fi

# ---------------------------------------------------------------- autocomprobación del keystore
# Si esto falla, el CI también fallaría: mejor saberlo aquí.
if [ "$TOOL" = "keytool" ]; then
  keytool -list -keystore "$OUT" -storepass "$PASS" -alias "$ALIAS" >/dev/null
  FPR="$(keytool -list -v -keystore "$OUT" -storepass "$PASS" -alias "$ALIAS" \
    | awk -F': ' '/SHA256:/{print $2; exit}')"
else
  openssl pkcs12 -in "$OUT" -passin "pass:$PASS" -noout   # aborta si el archivo está corrupto
  FPR="$(openssl pkcs12 -in "$OUT" -passin "pass:$PASS" -nokeys -clcerts 2>/dev/null \
    | openssl x509 -noout -fingerprint -sha256 | sed 's/.*=//')"
fi
FPR_PLAIN="$(printf '%s' "$FPR" | tr -d ':' | tr 'A-F' 'a-f')"

B64="$(base64 < "$OUT" | tr -d '\n')"
B64_FILE="$OUT.b64"
printf '%s' "$B64" > "$B64_FILE"

ENV_FILE="$OUT_DIR/hyperisland-secrets.env"
umask 077
cat > "$ENV_FILE" <<EOF
HYPERISLAND_KEYSTORE_PASSWORD=$PASS
HYPERISLAND_KEY_ALIAS=$ALIAS
HYPERISLAND_KEY_PASSWORD=$PASS
EOF
umask 022

cat <<EOF

==============================================================================
 CLAVE CREADA ($TOOL)
==============================================================================
Keystore        : $OUT
Base64          : $B64_FILE
Variables       : $ENV_FILE   (chmod 600)
Huella SHA-256  : $FPR
  (forma que imprime el CI: $FPR_PLAIN)

CONTRASEÑA (guárdala AHORA en tu gestor de contraseñas):
  $PASS

------------------------------------------------------------------------------
 1) Subir los 4 secrets con gh (recomendado, sin copiar y pegar)
------------------------------------------------------------------------------
  pkg install gh          # solo Termux, si no lo tienes
  gh auth login           # HTTPS + login por navegador

  set -a; . $ENV_FILE; set +a
  gh secret set HYPERISLAND_KEYSTORE_BASE64 < $B64_FILE
  gh secret set HYPERISLAND_KEYSTORE_PASSWORD --body "\$HYPERISLAND_KEYSTORE_PASSWORD"
  gh secret set HYPERISLAND_KEY_ALIAS         --body "\$HYPERISLAND_KEY_ALIAS"
  gh secret set HYPERISLAND_KEY_PASSWORD      --body "\$HYPERISLAND_KEY_PASSWORD"
  gh secret list          # deben aparecer los 4

  rm -f $ENV_FILE         # ya no hace falta en el teléfono

------------------------------------------------------------------------------
 2) Sin gh: https://github.com/kevinho-spec/HyperIsland-Pro-Plus/settings/secrets/actions
    HYPERISLAND_KEYSTORE_BASE64   = contenido completo de $B64_FILE (una sola línea)
    HYPERISLAND_KEYSTORE_PASSWORD = $PASS
    HYPERISLAND_KEY_ALIAS         = $ALIAS
    HYPERISLAND_KEY_PASSWORD      = $PASS

------------------------------------------------------------------------------
 3) Comprobación final (el CI lo dirá, y tú puedes cotejarlo):
    releases/BUILD_VERIFICATION.txt debe mostrar
      Signing mode: repository-secret
      Signer #1 certificate SHA-256 digest: $FPR_PLAIN
    Si coincide, la clave que subiste es exactamente esta.

Guarda el archivo .p12 $OUT y la contraseña fuera del teléfono (backup + gestor).
==============================================================================
EOF
