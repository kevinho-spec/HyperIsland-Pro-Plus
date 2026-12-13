#!/usr/bin/env bash
# ---------------------------------------------------------------------------------------------
# HyperIsland Pro+ · crea la clave de firma ESTABLE del APK (D2 = keystore estable)
#
# Ejecuta este script TÚ, en tu ordenador (no en el sandbox del agente: allí no hay JDK).
# Genera un PKCS12 de 4096 bits válido para Android y muestra los 4 valores que hay que pegar
# como *Actions secrets* en GitHub.
#
#   Requisitos: JDK 17+ (keytool) o, en su defecto, openssl.
#
#   Uso:  bash tools/keystore/create-keystore.sh
#
# ⚠️ Guarda hyperisland-release.p12 y la contraseña en un lugar seguro: si los pierdes, no podrás
#    publicar actualizaciones que se instalen encima de la versión ya instalada.
# ---------------------------------------------------------------------------------------------
set -euo pipefail

OUT_DIR="${1:-.}"
ALIAS="hyperisland"
OUT="$OUT_DIR/hyperisland-release.p12"

if [ -f "$OUT" ]; then
  echo "ERROR: $OUT ya existe. Muévelo antes de continuar (no lo sobreescribo)." >&2
  exit 1
fi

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
  openssl req -x509 -newkey rsa:4096 -nodes -days 10000 \
    -subj "/CN=HyperIsland Pro Plus/OU=Android Native/O=HyperIsland/C=PA" \
    -keyout "$TMP/key.pem" -out "$TMP/cert.pem" >/dev/null 2>&1
  openssl pkcs12 -export -name "$ALIAS" \
    -inkey "$TMP/key.pem" -in "$TMP/cert.pem" \
    -out "$OUT" -passout "pass:$PASS"
  rm -rf "$TMP"
  TOOL="openssl"
else
  echo "ERROR: necesitas keytool (JDK 17+) o openssl instalados." >&2
  exit 1
fi

B64="$(base64 < "$OUT" | tr -d '\n')"
B64_FILE="$OUT.b64"
printf '%s' "$B64" > "$B64_FILE"

cat <<EOF

==============================================================================
 CLAVE CREADA ($TOOL)
==============================================================================
Archivo keystore : $OUT
Archivo base64   : $B64_FILE   (es lo que se pega en el secret)

Ve a  https://github.com/kevinho-spec/HyperIsland-Pro-Plus/settings/secrets/actions
y crea estos 4 "New repository secret":

  HYPERISLAND_KEYSTORE_BASE64   = (contenido completo de $B64_FILE)
  HYPERISLAND_KEYSTORE_PASSWORD = $PASS
  HYPERISLAND_KEY_ALIAS         = $ALIAS
  HYPERISLAND_KEY_PASSWORD      = $PASS

Guarda esta contraseña en tu gestor de contraseñas:
  $PASS

Cuando los 4 secrets existan, el siguiente build del CI firmará con esta clave
de forma estable y podrás instalar actualizaciones ENCIMA de la versión previa.
==============================================================================
EOF
