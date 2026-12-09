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
* **Aportación de revisión (pendiente de Pablo):** Pablo prueba importar el lote inválido y luego el válido de 20 registros.
* **Evidencia:** Archivos en `data/`, código en `backend/` y ejecución de `./mvnw.cmd test` (28/28 OK).
* **Demostración (pendiente de Alex):** Alex ejecuta la importación y explica la diferencia entre validar antes y hacer rollback.
* **Tiempo real:** Adri: 50 min (archivos JSON, servicio transaccional, controlador y pruebas).
* **Estado y siguiente paso:** Entregada por Adri (pendiente de revisión de Pablo).
