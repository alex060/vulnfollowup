### Ficha T06: API de vulnerabilidades y relaciones con activos
* **Identificador y objetivo:** Crear y consultar vulnerabilidades (`/api/vulnerabilities`) y relacionarlas con uno o varios activos sin pares repetidos, con su valoración CVSS 3.1 guardada.
* **Lleva / Revisa / Demuestra:** Pablo / Adri / Alex.
* **Dependencias:** T05 entregada (activos) y T04 (permisos).
* **Pasos realizados:**
  1. Entidades `Vulnerability` (con `@Version` y relación N:M `vulnerability_assets`) y `CvssAssessment`, cuadradas con `database/schema.sql`.
  2. Repositorios `VulnerabilityRepository` y `CvssAssessmentRepository`.
  3. DTOs `VulnerabilityCreateRequest` y `VulnerabilityResponse` según `docs/api/README.md` (2.4).
  4. `VulnerabilityService`: id único (409), activos existentes (404), sin activos repetidos ni lista vacía (400), todo en una transacción (si algo falla no queda nada a medias).
  5. `VulnerabilityController`: `GET /api/vulnerabilities` (filtros `severidad`, `estado`, `assetId`), `GET /api/vulnerabilities/{id}` y `POST /api/vulnerabilities`.
  6. `VulnerabilityControllerTests` con 7 pruebas.
* **Validación CVSS provisional (acordar con Alex):** solo versión 3.1, vector con las 8 métricas, score 0-10 con un decimal y severidad coherente con el score. Lo sustituye el validador de T07 antes de cerrar. **Ya sustituida:** `VulnerabilityService` usa `CvssValidatorService` (T07) y la validación provisional se eliminó.
* **Comprobación normal y de error:**
  - Normal: ANALYST crea una vulnerabilidad con 2 activos (201, estado ABIERTA, versión 0), la consulta por id y por filtros.
  - Error: id duplicado (409), activo inexistente (404), activo repetido o sin activos (400), versión 4.0 / vector 4.0 / métrica ausente / score 11 / severidad incoherente (400), VIEWER escribiendo (403), sin token (401).
* **Aportación de revisión (pendiente de Adri):** prueba una vulnerabilidad con 2 activos sin duplicados. Según `docs/equipo/CONOCIMIENTO.md`, Adri ya ejecutó los 7 tests de `VulnerabilityControllerTests` el 09/12/2026 (7/7 OK); falta que anote aquí su aportación propia.
* **Evidencia:** `VulnerabilityControllerTests.java` (7/7 OK). Suite completa del backend: 20 pruebas, 0 fallos (`./mvnw.cmd test`, BUILD SUCCESS). Se ajustó una línea de `AuthSecurityTests` (la prueba esperaba 404 en `/api/assets` y desde T05 devuelve 400). A 11/12/2026 la suite completa tiene 43 pruebas y Pablo la ejecutó a las 18:41 sin fallos (`docs/evidencias/PABLO_01_suite_43_tests.png`).
* **Demostración (pendiente de Alex).**
* **Tiempo real:** Pablo: 70 min (indicado por Pablo).
* **Estado y siguiente paso:** Entregada por Pablo (pendiente de la aportación de revisión de Adri y de la demostración de Alex). T05, de la que depende, ya está revisada por Alex y demostrada por Pablo (11/12/2026), así que T06 se cierra cuando Adri y Alex hagan lo suyo.
