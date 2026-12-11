### Ficha T12: Proveedores TIC, regla de riesgo e informe
* **Identificador y objetivo:** Dar de alta y editar proveedores (solo ADMIN), consultarlos con los tres roles y obtener un informe de pendientes por proveedor con una regla de riesgo documentada.
* **Lleva / Revisa / Demuestra:** Pablo / Adri / Alex.
* **Dependencias:** T04, T05 y T09 entregadas.
* **Pasos realizados:**
  1. Proceso de negocio en `docs/sge/bpmn_provider_process.md` (alta, criticidad, contrato, activos, revisión, acción si hay riesgo).
  2. Regla de riesgo escrita en `docs/sge/provider_business_rules.md` (condiciones con **Y**, "Revisión pendiente" aparte, se calcula en cada consulta).
  3. `ProviderController` (`GET/POST/PATCH /api/providers`, `GET /api/providers/{id}`, `GET /api/providers/{id}/report`), `ProviderService`, DTOs `Provider*` y consultas `findPendingByProvider` / `findByProviderIdAndStatusOrderByIdAsc`.
  4. Permisos en `SecurityConfig` (ya existentes): lectura para los tres roles, escritura solo ADMIN. Altas y ediciones auditadas (`PROVIDER`).
  5. `ProviderControllerTests` (6 pruebas: alta/edición y consulta, permisos ANALYST/VIEWER, validaciones, informe sin duplicar vulnerabilidades compartidas, resolver quita el riesgo y proveedor sin activos o con revisión vencida).
  6. Contrato actualizado en `docs/api/README.md`.
* **Comprobación normal y de error:**
  - Normal: ADMIN crea HostingSur (`201`), lo vincula a activos y abre el informe: `enRiesgo=true` si hay una crítica abierta.
  - Error: ANALYST o VIEWER intentan `POST`/`PATCH` -> `403`; criticidad inválida -> `400`; nombre repetido -> `409`; proveedor inexistente -> `404`.
* **Preguntas de los tres (respuestas):**
  - ¿Por qué aparece "En riesgo"? Criticidad ALTA y al menos una vulnerabilidad CRITICA abierta o pendiente en un activo activo.
  - ¿Qué cambia al resolver una vulnerabilidad? Deja de contar como pendiente y el indicador desaparece en la siguiente consulta (no se guarda).
  - ¿Por qué no se suma dos veces un problema compartido? La consulta usa `DISTINCT` por vulnerabilidad.
* **Aportación de revisión (Adri, 11/12/2026):** SoporteLocal tiene cero activos, PagoSeguro tiene la revisión pendiente y HostingSur muestra VFU-0001 una vez con dos activos. Probé a editar HostingSur como ANALYST y recibí 403. [Captura del rechazo](../evidencias/ADRI_T12_403.png).
* **Demostración (pendiente de Alex):** crea un proveedor como ADMIN, lo vincula a un activo, abre el informe y comprueba que ANALYST no puede editar.
* **Tiempo real:** Pablo: aprox. 60 min (estimado por Pablo).
* **Estado y siguiente paso:** Entregada por Pablo (pendiente de revisión de Adri y demo de Alex). Se cierra cuando T09 esté terminada.
