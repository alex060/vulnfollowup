### Ficha T08: Importación JSON, errores y rollback
* **Identificador y objetivo:** Poder importar un lote JSON con 20 o más vulnerabilidades de golpe (`POST /api/imports/vulnerabilities`) y asegurar que, si falla cualquier registro, se deshace todo (rollback) y no quedan datos a medias.
* **Lleva / Revisa / Demuestra:** Adri / Pablo / Alex.
* **Dependencias:** T03 (tablas), T06 (vulnerabilidades) y T07 revisada (validador CVSS).
* **Pasos realizados:**
  1. Creados los archivos JSON de prueba en `data/`: `providers.json`, `assets.json`, `vulnerabilities_seed.json` (20 vulnerabilidades válidas con vectores CVSS 3.1) y `vulnerabilities_invalid.json` (lote con fallo CVSS intencionado).
  2. Creado el DTO `ImportResultResponse.java` para devolver cuántas vulnerabilidades se han importado.
  3. Creado `ImportService.java` con `@Transactional(rollbackFor = Exception.class)` para validar cada registro (reutilizando `CvssValidatorService` de T07, comprobando duplicados y activos existentes) y deshacer todo si algo falla.
  4. Creado `ImportController.java` con `POST /api/imports/vulnerabilities` (permitido solo para `ADMIN` y `ANALYST`).
  5. Creadas 3 pruebas automáticas en `ImportControllerTests.java`.
* **Comprobación normal y de error:**
  - Normal: importar un lote válido de 20 vulnerabilidades devuelve `201 Created` y guarda los 20 registros completos.
  - Error: si un registro tiene un fallo (ej. severidad incoherente), devuelve `400 Bad Request` indicando el número de registro (`Registro 2: ...`) y no se guarda nada (0 registros en base de datos). Si lo intenta `VIEWER` devuelve `403 Forbidden`.
* **Aportación de revisión (Pablo, 11/12/2026):** con el backend arrancado sobre PostgreSQL 18 (HTTPS en `localhost:8443`) y entrando como ANALYST, importé primero `data/vulnerabilities_invalid.json` y después `data/vulnerabilities_seed.json` (19:29), lanzando las peticiones con `curl` desde un script mío. Lote inválido: `HTTP 400` con `Registro 2: La severidad 'BAJA' no corresponde al score 9.8 (debe ser CRITICA)`; después `GET /api/vulnerabilities/VFU-0201` devolvió `404`, así que el primer registro, que era válido, no se guardó (rollback de todo el lote). Lote de 20: `HTTP 201` con `importedCount: 20` y `GET /api/vulnerabilities/VFU-0101` devolvió `200`. No probé el caso de VIEWER (`403`), que cubre `ImportControllerTests`. Captura en `docs/evidencias/PABLO_06_T08_revision.png`.
* **Evidencia:** Archivos en `data/`, código en `backend/` y ejecución de `./mvnw.cmd test` (28/28 OK).
* **Demostración (pendiente de Alex):** Alex ejecuta la importación y explica la diferencia entre validar antes y hacer rollback.
* **Tiempo real:** Adri: 50 min (archivos JSON, servicio transaccional, controlador y pruebas).
* **Estado y siguiente paso:** Entregada por Adri y revisada por Pablo (11/12/2026, 19:29); pendiente de la demostración de Alex.
