# Reglas de negocio de proveedores TIC (T12)

## Regla de riesgo

| Indicador | Se muestra cuando |
| :--- | :--- |
| **En riesgo** (`enRiesgo`) | la criticidad del proveedor es **ALTA** **y** (las dos a la vez) alguno de sus activos **ACTIVOS** tiene una vulnerabilidad de severidad **CRITICA** en estado **ABIERTA** o **PENDIENTE_REMEDIACION** |
| **Revisión pendiente** (`revisionPendiente`) | no hay fecha de última revisión, o han pasado más de 12 meses desde ella (`app.providers.review-months`) |

* Las condiciones de "En riesgo" se combinan con **Y**: un proveedor de criticidad MEDIA con una crítica abierta no está "En riesgo".
* "Revisión pendiente" aparece **además** de "En riesgo"; no la sustituye ni depende de ella.
* Una vulnerabilidad **RESUELTA** o **CERRADA** deja de contarse como pendiente (aunque aún no esté cerrada).
* Un activo INACTIVO no cuenta ni para los totales ni para el riesgo.
* `nivelRiesgoCalculado`: **ALTO** si está en riesgo; **MEDIO** si hay alguna pendiente o la revisión está vencida; **BAJO** en el resto.

## Cuándo se actualiza

Nunca se guarda un indicador: se **calcula en cada consulta** de `GET /api/providers/{id}/report` a partir de los datos actuales. Por eso, al pasar una vulnerabilidad a RESUELTA, el proveedor deja de estar "En riesgo" en la siguiente consulta, sin ningún proceso de recálculo.

## Sin duplicados

La consulta usa `DISTINCT` sobre la vulnerabilidad: si VFU-0001 afecta a dos activos del mismo proveedor, aparece **una vez** en `pendientes` (con los dos activos en `activosAfectados`) y suma **1** en `totalVulnerabilidadesPendientes`.

## Permisos

| Acción | ADMIN | ANALYST | VIEWER |
| :--- | :---: | :---: | :---: |
| Consultar proveedores e informe | Sí | Sí | Sí |
| Crear o editar proveedores | Sí | No (403) | No (403) |

La restricción se aplica en el servidor (`SecurityConfig`), no solo ocultando botones. Las altas y ediciones quedan en `audit_events` (`PROVIDER`).
