# Proceso de negocio: gestión de un proveedor TIC (T12)

Carriles: **ADMIN** (da de alta y revisa), **Sistema** (calcula el riesgo), **ANALYST** (gestiona las vulnerabilidades de los activos).

```mermaid
flowchart TD
    subgraph ADMIN
        A([Inicio: nuevo proveedor TIC]) --> B[Alta: nombre, servicio, contacto]
        B --> C{Criticidad<br/>BAJA / MEDIA / ALTA}
        C --> D[Registrar contrato<br/>y fecha de revisión]
        D --> E[Vincular activos<br/>que presta el proveedor]
        R[Revisión periódica<br/>actualizar última revisión]
    end
    subgraph Sistema
        E --> F[Consultar informe<br/>GET /providers/id/report]
        F --> G{Criticidad ALTA <b>y</b><br/>vulnerabilidad CRITICA<br/>ABIERTA o PENDIENTE?}
        G -- Sí --> H[[EN RIESGO]]
        G -- No --> I[Sin riesgo crítico]
        F --> J{Última revisión<br/>hace más de 12 meses?}
        J -- Sí --> K[[REVISIÓN PENDIENTE]]
        J -- No --> L[Revisión al día]
    end
    subgraph ANALYST
        H --> M[Remediar: asignar responsable<br/>y fecha objetivo]
        M --> N[Resolver con evidencia]
        N --> F
    end
    K --> R
    R --> F
    I --> Z([Fin / siguiente revisión])
    L --> Z
```

Cada paso tiene su endpoint: alta `POST /api/providers`, edición/revisión `PATCH /api/providers/{id}`, informe `GET /api/providers/{id}/report`, remediación `PATCH /api/vulnerabilities/{id}/status`.
