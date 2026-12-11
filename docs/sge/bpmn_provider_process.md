# Proceso de gestión de proveedores TIC - BORRADOR (para pasar a BPMN)

Mermaid como primer esquema; el BPMN final (`bpmn_provider_process.png` o `.pdf`) se dibuja en bpmn.io, Bizagi o draw.io con los mismos pasos y los carriles ADMIN / ANALYST / Sistema.

```mermaid
flowchart TD
    A([Inicio: se contrata un servicio TIC]) --> B[ADMIN da de alta el proveedor]
    B --> C[ADMIN evalúa la criticidad: BAJA, MEDIA o ALTA]
    C --> D[Registrar contrato, contacto y fecha de revisión]
    D --> E[ANALYST vincula los activos que presta el proveedor]
    E --> F[El sistema calcula el riesgo en cada consulta]
    F --> G{¿Criticidad ALTA y vulnerabilidad crítica pendiente?}
    G -- Sí --> H[Aviso EN RIESGO: priorizar remediación]
    H --> I[ANALYST gestiona la vulnerabilidad hasta RESUELTA]
    I --> F
    G -- No --> J{¿Revisión con más de 12 meses?}
    J -- Sí --> K[Aviso REVISIÓN PENDIENTE: ADMIN revisa y actualiza la fecha]
    K --> F
    J -- No --> L([Proveedor bajo control])
```
