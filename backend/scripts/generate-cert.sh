#!/usr/bin/env bash
# Genera el certificado autofirmado de desarrollo (keystore PKCS12) para HTTPS.
# Uso:  ./scripts/generate-cert.sh [contrasena]      (desde backend/)
# Si no pasas contrasena, usa SSL_KEYSTORE_PASSWORD del entorno o del fichero ../.env
set -euo pipefail
cd "$(dirname "$0")/.."

PASS="${1:-${SSL_KEYSTORE_PASSWORD:-}}"
if [ -z "$PASS" ] && [ -f ../.env ]; then
  PASS="$(grep -E '^SSL_KEYSTORE_PASSWORD=' ../.env | head -1 | cut -d= -f2-)"
fi
if [ -z "$PASS" ]; then
  echo "Falta la contrasena: pasala como argumento o defínela en .env (SSL_KEYSTORE_PASSWORD)." >&2
  exit 1
fi

mkdir -p certs
rm -f certs/vulnfollowup.p12 certs/vulnfollowup.crt
keytool -genkeypair -alias vulnfollowup -keyalg RSA -keysize 2048 -validity 365 \
  -storetype PKCS12 -keystore certs/vulnfollowup.p12 -storepass "$PASS" -keypass "$PASS" \
  -dname "CN=localhost, OU=DAM2, O=VulnFollowUp, C=ES" \
  -ext "SAN=dns:localhost,ip:127.0.0.1"
keytool -exportcert -rfc -alias vulnfollowup -keystore certs/vulnfollowup.p12 \
  -storepass "$PASS" -file certs/vulnfollowup.crt
echo "Listo: backend/certs/vulnfollowup.p12 (servidor) y backend/certs/vulnfollowup.crt (certificado publico)."
