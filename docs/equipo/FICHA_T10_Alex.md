### Ficha T10: Edición simultánea y protección
* **Identificador y objetivo:** Demostrar que dos personas que editan la misma vulnerabilidad a la vez no se pisan los cambios en silencio: sin protección se pierde uno; con la versión de edición (`@Version`) una escritura se confirma y la otra recibe `409 Conflict` con un mensaje comprensible.
* **Lleva / Revisa / Demuestra:** Alex / Pablo / Adri.
* **Dependencias:** T09 entregada (`PATCH /api/vulnerabilities/{id}/status` con `versionActual`) y columna `version` de T03.
* **Pasos realizados:**
  1. Revisado el estado de partida: `Vulnerability` ya tenía `@Version` y T09 comparaba `versionActual` con la versión leída. Eso solo protege si las peticiones llegan una detrás de otra. Si dos pasan la comprobación a la vez, el fallo del `UPDATE ... WHERE version = ?` salía como **500**.
  2. `GlobalExceptionHandler`: nuevo manejo de `OptimisticLockingFailureException` que devuelve `409` con el mensaje «Otra persona ha modificado este registro. Actualiza y revisa tu cambio».
  3. `RemediationService`: el mensaje de la comprobación explícita de versión se alinea con el mismo texto (sigue indicando la versión actual).
  4. `ConcurrencyControllerTests` con dos pruebas, ambas con barrera (`CyclicBarrier`) para no depender de pulsar dos botones rápido:
     - **Sin protección** (SQL a mano que ignora la versión, solo en la prueba): dos transacciones leen la misma fila, esperan en la barrera y guardan; una pisa el cambio de la otra.
     - **Con protección** (endpoint real): dos peticiones HTTP leen la versión 0 y esperan en la barrera *antes* de comparar versiones, así que las dos pasan la comprobación explícita. Una devuelve `200` y la otra `409`.
  5. Contrato actualizado en `docs/api/README.md` (cuándo se devuelve `409` y qué debe hacer el cliente).
* **Comprobación normal y de error:**
  - Sin protección: Alex cambia el responsable, Adri cambia la fecha (cambios compatibles). Al final solo sobrevive uno y la versión no cambia, así que nadie recibe un aviso.
  - Con protección: una petición `200` (versión pasa a 1) y la otra `409` con el mensaje exacto del manejador. Queda 1 comentario y 1 evento de auditoría (el rechazado no deja rastro). El cambio aceptado sigue en la base.
  - Recuperación: la persona del `409` refresca, ve versión 1 y el cambio del otro, y repite conscientemente su siguiente paso con `versionActual: 1` (`RESUELTA` con evidencia). Resultado: versión 2, 2 comentarios y 2 eventos de auditoría.
* **Preguntas de la guía (11.3), para que las contestemos los tres sin ayuda:**
  1. *¿Qué dato se perdía?* El responsable de uno o la fecha del otro: la segunda escritura guarda la fila entera como la leyó y borra el cambio de la primera.
  2. *¿Cómo forzasteis que ocurriera?* Con una barrera de dos hilos justo después de leer y antes de escribir.
  3. *¿Qué significa el conflicto?* Que el registro cambió desde que lo leíste. No es un fallo del servidor y no se ha guardado nada de tu petición.
  4. *¿Qué hace la persona para guardar el segundo cambio?* Refresca, revisa el dato actual y, si su cambio sigue teniendo sentido, lo envía con la versión nueva. No se reintenta automáticamente.
* **Límites conocidos (no cubiertos por esta tarea):**
  - `POST /api/vulnerabilities/{id}/assessment` no usa versión: dos evaluaciones simultáneas, la última gana.
  - Dos altas simultáneas con el mismo id o dos primeras evaluaciones CVSS a la vez chocarían con una clave única y saldrían como `500`, no como `409`.
* **Aportación de revisión (Pablo, 11/12/2026):** ejecuté `ConcurrencyControllerTests` en mi equipo (18:44): 2 pruebas en verde. En la prueba sin protección me salió `[T10 sin proteccion] responsable=Original, fechaObjetivo=2026-12-22, version=1 -> se ha perdido el cambio de Alex` (en la ficha consta el de Adri): se pierde el cambio de quien guarda primero, y cuál sea depende de qué hilo termina el último. Para ver qué hace `@Version`, lo comenté temporalmente en `Vulnerability` y repetí la prueba: fallaron las dos en el `setUp` con `NULL not allowed for column "version"` (18:48). Sin `@Version`, JPA no rellena la versión inicial y la columna no admite nulos, así que `@Version` no solo detecta el conflicto, también inicializa y sube la versión en cada guardado. Lo restauré y la prueba volvió a pasar. Que el `409` no deja comentario ni auditoría lo cubre la propia prueba protegida de Alex (queda 1 comentario y 1 evento); no lo he comprobado aparte a mano. Capturas en `docs/evidencias/PABLO_03_T10_concurrencia_2_tests.png` y `PABLO_04_T10_sin_version_falla.png`.
* **Evidencia:** `ConcurrencyControllerTests.java` y `GlobalExceptionHandler.java`. Ejecutado `.\mvnw.cmd test` el 2026-12-11: `Tests run: 37, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS` (`ConcurrencyControllerTests` 2/2 OK). La prueba sin protección imprime en consola: `[T10 sin proteccion] responsable=Alex, fechaObjetivo=2026-12-15, version=1 -> se ha perdido el cambio de Adri`.
* **Demostración (Adri, 11/12/2026):** ejecuté `ConcurrencyControllerTests` y pasaron los dos tests. En Postman también comprobé que repetir una petición con una versión antigua devuelve 409. [Pruebas](../evidencias/ADRI_T10_concurrencia.png) y [conflicto](../evidencias/ADRI_T10_version_antigua.png).
* **Tiempo real:** aprox. 60 min (estimado por Alex).
* **Estado y siguiente paso:** Entregada por Alex con la suite completa en verde (pendiente de revisión de Pablo y de demostración de Adri). Siguiente: T13 (web) puede mostrar el mensaje del `409` y ofrecer «Actualizar».
