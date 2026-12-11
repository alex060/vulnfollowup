### Ficha T09: Remediación, responsables, evidencia y auditoría
* **Identificador y objetivo:** Seguir la resolución de una vulnerabilidad con los cuatro estados (`ABIERTA`, `PENDIENTE_REMEDIACION`, `RESUELTA`, `CERRADA`), rechazar los saltos no permitidos, guardar comentarios con evidencia y dejar auditoría de quién cambió qué y cuándo.
* **Lleva / Revisa / Demuestra:** Pablo / Alex / Adri.
* **Dependencias:** T06 entregada (vulnerabilidades), T04 (permisos) y tablas `comments` y `audit_events` de T03.
* **Transiciones permitidas (regla propuesta, escrita antes del código):**

  | Desde | Hacia | Condición |
  | --- | --- | --- |
  | `ABIERTA` | `PENDIENTE_REMEDIACION` | Responsable y fecha objetivo obligatorios |
  | `PENDIENTE_REMEDIACION` | `RESUELTA` | Evidencia obligatoria |
  | `RESUELTA` | `CERRADA` | Ninguna |
  | `RESUELTA` | `PENDIENTE_REMEDIACION` | Reapertura si la corrección no era buena; reutiliza responsable y fecha si no se envían otros |
  | `CERRADA` | (ninguna) | Estado final |

  Cualquier otro salto (por ejemplo `ABIERTA` a `RESUELTA`) devuelve `400` y no deja comentario ni auditoría.
* **Pasos realizados:**
  1. Entidades `Comment` y `AuditEvent` y sus repositorios, cuadrados con `database/schema.sql`.
  2. DTOs `StatusChangeRequest`, `CommentCreateRequest`, `CommentResponse` y `AuditEventResponse`.
  3. `RemediationService.changeStatus(...)`: comprueba versión, valida la transición y sus condiciones, y guarda estado + comentario con evidencia + evento de auditoría en **una sola transacción**. Si algo falla no queda nada a medias.
  4. `RemediationController`: `PATCH /api/vulnerabilities/{id}/status`, `GET` y `POST /api/vulnerabilities/{id}/comments` y `GET /api/vulnerabilities/{id}/history`. Escritura para `ADMIN` y `ANALYST`; lectura para los tres perfiles (la configuración de seguridad ya lo cubría).
  5. `RemediationControllerTests` con 7 pruebas. Contrato actualizado en `docs/api/README.md`.
* **Comprobación normal y de error:**
  - Normal: VFU-0001 pasa a PENDIENTE con responsable y fecha, luego a RESUELTA con evidencia y luego a CERRADA. La versión sube 0, 1, 2, 3, quedan 3 comentarios y 3 eventos de auditoría con usuario, valor anterior y valor nuevo.
  - Error: salto prohibido (400, sin rastro), PENDIENTE sin responsable o sin fecha (400), RESUELTA sin evidencia (400), versión antigua (409), CERRADA no se puede mover (400), VIEWER escribiendo (403), sin token (401).
* **Auditoría:** `old_value` y `new_value` guardan texto del tipo `estado=ABIERTA; responsable=null; fechaObjetivo=null`.
* **Qué NO hace esta tarea (es de T10, Alex):** la prueba de dos usuarios a la vez con barrera. Aquí solo se compara `versionActual` con la versión guardada y se devuelve 409. Si dos peticiones pasan la comprobación a la vez, la protección real es el `@Version` de JPA, que T10 tiene que probar y traducir a 409 (ahora saldría como error 500).
* **Aportación de revisión (pendiente de Alex):** intenta saltar un paso prohibido (por ejemplo `ABIERTA` a `RESUELTA`) y comprueba el error.
* **Evidencia:** `RemediationControllerTests.java`. La suite completa (`./mvnw test`) se ha ejecutado y pasa (ejecución de Alex, 11/12/2026). Pablo la repitió el 11/12/2026 a las 18:41: 43 pruebas, 0 fallos (`docs/evidencias/PABLO_01_suite_43_tests.png`).
* **Demostración (Adri, 11/12/2026):** hice el recorrido completo de VFU-0006 en Postman. El historial mostró tres cambios de `analyst` y los comentarios conservaron la evidencia de la resolución. [Historial](../evidencias/ADRI_T09_remediacion.png) y [comentarios](../evidencias/ADRI_T09_comentarios.png).
* **Pregunta clave:** ¿qué diferencia hay entre comentar «está arreglado» y guardar una transición válida con evidencia y auditoría? Respuesta: el comentario solo es texto; la transición se valida (orden, responsable, evidencia), cambia el estado y deja un evento de auditoría con usuario y fecha en la misma transacción.
* **Pendiente de la guía (paso 7 de 10.2):** mostrar estado, comentarios e historial en el detalle de web (T13) y móvil (T15). Los endpoints ya existen.
* **Tiempo real:** Pablo: aprox. 60 min (estimado por Pablo).
* **Estado y siguiente paso:** Entregada por Pablo, suite ejecutada y en verde (demostrada por Adri el 11/12/2026, pendiente de la revisión de Alex). Se cierra cuando T06 esté terminada.
