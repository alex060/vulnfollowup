# Flujo de datos de VulnFollowUp - BORRADOR

```mermaid
flowchart LR
    A[Fuentes: fichero JSON, alta manual, datos de proveedores] --> B[API REST HTTPS: validación CVSS y permisos]
    B --> C[(PostgreSQL: activos, vulnerabilidades, auditoría)]
    C --> D[Informes: CSV en segundo plano, informe de proveedor]
    C --> E[Clientes web y Android]
    D --> F[Decisión: priorizar remediación y revisar proveedores]
    E --> F
    F --> B
```

Se exporta a imagen (`data_flow_diagram.png`) desde <https://mermaid.live> para la memoria.
