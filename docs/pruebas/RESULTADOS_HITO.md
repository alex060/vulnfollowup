# Pruebas sobre la versión integrada del hito

El 11 de diciembre de 2026 se ejecutó Newman 6.2.3 sobre el backend de `0c4ef0c` con los cambios de Alex integrados. Se usó HTTPS en el puerto 8443, el certificado local exportado y una base PostgreSQL de pruebas recién cargada con `schema.sql` y `seed_data.sql`.

| Resultado de Newman | Ejecutadas | Fallidas |
| --- | ---: | ---: |
| Peticiones | 71 | 0 |
| Comprobaciones | 99 | 0 |

El ADMIN pudo descargar el CSV con HTTP 200 y el ANALYST recibió HTTP 403 al intentarlo. El cliente web compiló y pasó ESLint. El login mediante el proxy de Vite devolvió 200 con rol ANALYST y token, y 401 al enviar una contraseña incorrecta.

Para repetirlo, arranca el backend sobre una base de pruebas nueva y ejecuta estos comandos desde la raíz en PowerShell:

```powershell
$env:NODE_EXTRA_CA_CERTS = (Resolve-Path backend/certs/vulnfollowup.crt).Path
npx --yes newman@6.2.3 run backend/tests/VulnFollowUp.postman_collection.json -e backend/tests/VulnFollowUp.postman_environment.json
```

Esta ejecución verifica la integración. Las demos y revisiones personales se anotan cuando cada integrante las ejecute.
