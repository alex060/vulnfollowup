### Ficha T07: Validación CVSS y clasificación de severidad
* **Identificador y objetivo:** Sustituir la validación provisional de T06 por validación estricta CVSS 3.1 Base verificando correspondencia real entre vector, puntuación y severidad, y habilitar `POST /api/vulnerabilities/{id}/assessment`.
* **Lleva / Revisa / Demuestra:** Alex / Adri / Pablo.
* **Dependencias:** T01 (CVSS 3.1 Base), T06 entregada (`VulnerabilityService`).
* **Pasos realizados:**
  1. Añadida la librería `us.springett:cvss-calculator:1.5.1` en `backend/pom.xml` para calcular el Base Score oficial sin reimplementar la fórmula a mano.
  2. Creado `CvssValidatorService` (`backend/src/main/java/com/vulnfollowup/backend/service/CvssValidatorService.java`): valida versión `3.1`, formato estricto con las 8 métricas Base sin ausencias ni duplicados, rango `0.0 - 10.0` (1 decimal), coincidencia exacta con el score calculado del vector y coherencia de la severidad (`INFORMATIVA`, `BAJA`, `MEDIA`, `ALTA`, `CRITICA`).
  3. Integrado `CvssValidatorService` en `VulnerabilityService.create(...)` (reemplazando `validateCvssProvisional`) y creado `assess(...)` reutilizando la misma validación (lista para reutilizar también en la importación JSON de T08).
  4. Creado `CvssAssessmentRequest` y el endpoint `POST /api/vulnerabilities/{id}/assessment` en `VulnerabilityController`.
  5. Actualizados los vectores frontera en `VulnerabilityControllerTests.java` con vectores reales verificados y creada la batería `CvssValidatorTests.java` (ejemplos de `seed_data.sql`, fronteras `3.9/4.0`, `6.9/7.0`, `8.9/9.0`, casos inválidos y pruebas de endpoint).
* **Comprobación normal y de error:**
  - Normal: los 8 vectores de `database/seed_data.sql` (incluyendo `9.8 CRITICA`, `10.0 CRITICA`, `0.0 INFORMATIVA`) y las fronteras exactas (`3.9 BAJA`, `4.0 MEDIA`, `6.9 MEDIA`, `7.0 ALTA`, `8.9 ALTA`, `9.0 CRITICA`) coinciden con la calculadora FIRST; `POST /api/vulnerabilities/{id}/assessment` recalcula severidad si el cliente la omite.
  - Error: versión `4.0` con vector `3.1`, vector `4.0`, score negativo o mayor que `10`, métrica ausente o repetida, vector válido con score manipulado y severidad `BAJA` con score `9.8` devuelven `400 Bad Request`; `VIEWER` en `/assessment` recibe `403 Forbidden`; vulnerabilidad inexistente devuelve `404 Not Found`.
* **Aportación de revisión (pendiente de Adri):** Adri prueba versión `4.0` con vector `3.1`, score mayor de `10`, métrica ausente y coherencia vector-score, y deja su aportación aquí.
* **Evidencia:** `CvssValidatorService.java`, `CvssValidatorTests.java` (4/4 OK), `VulnerabilityControllerTests.java` (7/7 OK) y suite completa `./mvnw.cmd test` (`25/25 OK`, `BUILD SUCCESS`).
* **Demostración (Pablo, 11/12/2026):** (texto redactado con ayuda de Claude)
  * **Qué es el vector.** Es la cadena que sale en cada vulnerabilidad, por ejemplo `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H`. Cada trocito es una métrica: si se puede atacar desde internet, si es difícil, si hace falta usuario o permisos y cuánto daño hace a la confidencialidad, la integridad y la disponibilidad.
  * **Cómo sale la severidad.** Con el vector y la fórmula oficial de CVSS 3.1 se calcula una nota de 0 a 10, y según la nota la severidad es: informativa (0), baja (hasta 3.9), media (4.0 a 6.9), alta (7.0 a 8.9) o crítica (9.0 o más).
  * **Qué datos se rechazan.** La API devuelve `400` si la versión es 4.0 con un vector 3.1, si la nota es negativa o mayor de 10, si falta una métrica o está repetida, si la nota no coincide con la que sale del vector o si la severidad no cuadra con la nota. Un ejemplo que vi yo en T08: un registro con nota 9.8 y severidad `BAJA` dio error, porque con 9.8 tiene que ser crítica.
  * **Por qué una biblioteca.** Se usa una biblioteca ya comprobada (`cvss-calculator`) en vez de hacer la fórmula a mano, porque si te equivocas en un redondeo en los límites (3.9 y 4.0, 6.9 y 7.0, 8.9 y 9.0) te sale una severidad mal y no te das cuenta.
* **Tiempo real:** Alex: 55 min (librería CVSS, validador, endpoint `/assessment`, vectores frontera verificados y tests).
* **Estado y siguiente paso:** Entregada por Alex (pendiente de revisión de Adri). Adri puede reutilizar `CvssValidatorService` en T08 (Importación JSON).
