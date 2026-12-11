# Pruebas de la API (T18)

Ficheros:

* `VulnFollowUp.postman_collection.json`: 71 peticiones agrupadas en 8 carpetas (00 a 07), cada una con sus `pm.test`.
* `VulnFollowUp.postman_environment.json`: `baseUrl` y los tres usuarios de prueba (`admin`, `analyst`, `viewer`).

## Requisitos

1. Base de datos creada con `database/schema.sql` y `database/seed_data.sql` (los activos 1-6 y el proveedor 1 deben existir).
2. Backend arrancado (`cd backend && ./mvnw spring-boot:run`). Por defecto `https://localhost:8443` (HTTPS con certificado autofirmado; si arrancas con `SSL_ENABLED=false` usa `http://localhost:8080` en `baseUrl`). Desactiva la verificacion de certificados autofirmados (Postman: *Settings > SSL certificate verification: OFF*; Newman: `--insecure`).

## Postman

1. *Import* de los dos ficheros.
2. Selecciona el entorno **VulnFollowUp local**.
3. *Run collection* con todas las carpetas, en orden. Las carpetas dependen de las anteriores (tokens e identificadores se guardan en variables de la coleccion).

## Newman (linea de comandos)

```bash
npx newman run backend/tests/VulnFollowUp.postman_collection.json \
  -e backend/tests/VulnFollowUp.postman_environment.json
# con HTTPS autofirmado: anadir --insecure
```

## Que cubre

| Carpeta | Prueba del plan (`docs/pruebas/PRUEBAS_INTEGRADAS_T18.md`) |
| :--- | :--- |
| 00 Salud | P01 |
| 01 Autenticacion y roles | P02 (login con los tres roles, 401, 400, token manipulado) |
| 02 Activos | P03 |
| 03 Vulnerabilidades, CVSS y filtros | P04, P05, P08 |
| 04 Ciclo de vida y auditoria | P09 y el 409 de version (la base de P10) |
| 05 Importacion JSON | P06 (20 validas) y P07 (rollback total) |
| 06 Proveedores | P12 (solo ADMIN escribe) |
| 07 Informe en segundo plano | P11 |

La coleccion es **repetible**: cada ejecucion crea activos, proveedores y vulnerabilidades con nombres e identificadores nuevos, asi que no hace falta reiniciar la base entre ejecuciones.
