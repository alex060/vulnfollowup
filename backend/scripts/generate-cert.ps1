# Genera el certificado autofirmado de desarrollo (keystore PKCS12) para HTTPS.
# Uso (desde backend/):  .\scripts\generate-cert.ps1 [-Password "tu-contrasena"]
# Si no pasas -Password, usa SSL_KEYSTORE_PASSWORD del entorno o del fichero ..\.env
param([string]$Password = $env:SSL_KEYSTORE_PASSWORD)
$ErrorActionPreference = "Stop"
Set-Location (Join-Path $PSScriptRoot "..")

if (-not $Password -and (Test-Path "..\.env")) {
    $line = Select-String -Path "..\.env" -Pattern '^SSL_KEYSTORE_PASSWORD=' | Select-Object -First 1
    if ($line) { $Password = $line.Line.Substring($line.Line.IndexOf('=') + 1).Trim() }
}
if (-not $Password) { throw "Falta la contrasena: usa -Password o define SSL_KEYSTORE_PASSWORD en .env" }

New-Item -ItemType Directory -Force -Path certs | Out-Null
Remove-Item -ErrorAction SilentlyContinue certs\vulnfollowup.p12, certs\vulnfollowup.crt
keytool -genkeypair -alias vulnfollowup -keyalg RSA -keysize 2048 -validity 365 `
  -storetype PKCS12 -keystore certs\vulnfollowup.p12 -storepass $Password -keypass $Password `
  -dname "CN=localhost, OU=DAM2, O=VulnFollowUp, C=ES" `
  -ext "SAN=dns:localhost,ip:127.0.0.1"
keytool -exportcert -rfc -alias vulnfollowup -keystore certs\vulnfollowup.p12 `
  -storepass $Password -file certs\vulnfollowup.crt
Write-Host "Listo: backend\certs\vulnfollowup.p12 (servidor) y backend\certs\vulnfollowup.crt (certificado publico)."
