# Ficha T12: Proveedores, regla e informe

- **Lleva:** Pablo · **Revisa:** Adri · **Demuestra:** Alex.
- **Objetivo:** alta y edición de proveedores solo para ADMIN, consulta para los tres roles, regla de riesgo documentada e informe que no duplica vulnerabilidades compartidas.
- **Estado:** código y 8 tests escritos con apoyo de Claude (el 11/12/2026) y **pendientes de ejecutar** (`.\mvnw.cmd test`). Revisión de Adri y demo de Alex sin hacer.
- **Pasos:** `ProviderController`, `ProviderService`, DTOs `Provider*`, consultas en `ProviderRepository`, regla en `docs/sge/REGLA_RIESGO_PROVEEDORES.md`, contrato en `docs/api/README.md`.
- **Comprobación normal:** ADMIN crea y edita; el informe de un proveedor con dos activos y una vulnerabilidad compartida cuenta 1, no 2; al resolver la crítica `enRiesgo` pasa a `false`.
- **Comprobación de error:** ANALYST/VIEWER escribiendo → `403`; sin token → `401`; criticidad inventada → `400`; nombre repetido → `409`; id inexistente → `404`.
- **Evidencia:** `ProviderControllerTests.java` y la colección Postman (carpeta 06).
- **Límites conocidos:** no hay `DELETE` (los activos referencian al proveedor con `ON DELETE RESTRICT`); no se puede desactivar un proveedor desde la API; el vínculo proveedor-activo se hace al crear o editar el activo (`providerId`).
- **Aportación de revisión (Adri):** pendiente. Probar un proveedor sin activos, otro con revisión vencida y una vulnerabilidad compartida por dos activos.
- **Demostración (Alex):** pendiente. Crear un proveedor como ADMIN, vincularlo a un activo y abrir el informe.
- **Preguntas que los tres deben saber contestar:** ¿por qué aparece «En riesgo»?, ¿qué cambia al resolver una vulnerabilidad?, ¿por qué no se suman dos veces los problemas compartidos? (respuestas en `docs/sge/REGLA_RIESGO_PROVEEDORES.md`).
- **Tiempo real:** pendiente de anotar.
