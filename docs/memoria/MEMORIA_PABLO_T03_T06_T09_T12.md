# Memoria: apartados de Pablo (T03, T06, T09 y T12)

Texto y diagramas para pasar a la memoria PDF común. Los diagramas están en Mermaid (se ven en GitHub); para el PDF se exportan como imagen con <https://mermaid.live>.

## 1. Arquitectura y datos (T03)

### 1.1. Justificación del modelo Entidad-Relación

El diagrama completo está en `database/ER_diagrama.md`. Decisiones y motivo:

| Decisión | Motivo |
| :--- | :--- |
| **PostgreSQL** | Soporta transacciones, `CHECK` y claves foráneas, que necesitan el rollback de la importación y las reglas de estado. Decisión ratificada por el equipo en T03. |
| `roles` y `users` separados, `password_hash` | Los permisos viven en una tabla de roles (ADMIN, ANALYST, VIEWER) y la contraseña nunca se guarda en claro (BCrypt). |
| `vulnerability_assets` (N:M) | Una vulnerabilidad puede afectar a varios activos y un activo tiene varias vulnerabilidades. La clave primaria compuesta impide el vínculo duplicado. |
| `cvss_assessments` 1:1 con la vulnerabilidad | Una valoración CVSS actual por vulnerabilidad (`UNIQUE vulnerability_id`); un `CHECK` ata puntuación y severidad (9.8 solo puede ser CRITICA). |
| `vulnerabilities.version` | Control de concurrencia optimista (`@Version` en JPA): dos ediciones sobre la misma versión no se pisan. |
| `CHECK` de estado y responsable | Fuera de `ABIERTA` la base exige responsable y fecha objetivo: la base protege la regla aunque falle la API. |
| `audit_events` **sin** clave foránea a la entidad | El historial sobrevive aunque se desactive o se retire lo auditado. |
| `assets.provider_id` opcional, `ON DELETE RESTRICT` | Un activo puede no tener proveedor (un portátil), pero no se puede borrar un proveedor con activos. |
| `jobs` | Seguimiento común de importaciones e informes en segundo plano (T08 y T11). |

### 1.2. Separación por capas

```mermaid
flowchart LR
    C[Cliente<br/>Web / Android / Postman] -->|HTTP + JWT| SEC[Seguridad<br/>JwtAuthFilter + SecurityConfig<br/>RBAC]
    SEC --> CT[Controladores REST<br/>validan formato, devuelven DTO]
    CT --> SV[Servicios de negocio<br/>reglas, transacciones, auditoría]
    SV --> RP[Repositorios JPA<br/>Spring Data]
    SV --> JD[JdbcTemplate<br/>consultas del informe CSV]
    RP --> DB[(PostgreSQL)]
    JD --> DB
    CT -. usa .-> DTO[DTOs<br/>entrada y salida]
    SV -. usa .-> EN[Entidades JPA<br/>model/]
```

| Capa | Paquete | Responsabilidad |
| :--- | :--- | :--- |
| Controladores | `controller/` | Reciben la petición, validan el formato (`@Valid`) y devuelven el DTO. No contienen reglas. |
| Servicios | `service/` | Reglas de negocio (transiciones, validación CVSS, regla de riesgo), `@Transactional` y auditoría. |
| Repositorios | `repository/` | Acceso a datos con Spring Data JPA; `JdbcTemplate` para la consulta del informe. |
| Entidades / DTOs | `model/`, `dto/` | Las entidades reflejan las tablas; los DTO fijan el contrato JSON (`nombre`, `estado`...) y no exponen las entidades. |

## 2. Casos de uso (T06, T09, T12)

### CU-04: Alta de vulnerabilidad con sus activos (T06)

| Campo | Contenido |
| :--- | :--- |
| **Actores** | ANALYST, ADMIN (VIEWER solo consulta) |
| **Precondiciones** | Usuario autenticado con rol ANALYST o ADMIN; los activos afectados existen |
| **Flujo principal** | 1. El actor envía `POST /api/vulnerabilities` con id, título, CVSS (versión, vector, score, severidad) y lista de activos. 2. El sistema valida el formato. 3. Comprueba que el id no existe. 4. Valida la coherencia CVSS (vector, score, severidad). 5. Comprueba que los activos existen y no están repetidos. 6. Guarda la vulnerabilidad en estado `ABIERTA`, sus vínculos con los activos y la valoración. 7. Responde `201` con la vulnerabilidad y sus activos. |
| **Flujos alternativos** | 2a. Campo obligatorio vacío o id con formato incorrecto: `400`. 3a. Id repetido: `409`. 4a. CVSS incoherente (score fuera de 0-10, 9.8 con severidad BAJA, versión 4.0 con vector 3.1): `400`. 5a. Lista de activos vacía o con repetidos: `400`; activo inexistente: `404`. 0a. Sin token: `401`; VIEWER: `403`. |
| **Postcondiciones** | Si todo va bien: una vulnerabilidad `ABIERTA` versión 0 con N vínculos y una valoración. Si falla algo: no se guarda nada (una transacción). |

```mermaid
flowchart TD
    A([POST /api/vulnerabilities]) --> B{Token válido?}
    B -- No --> E1[401]
    B -- Sí --> C{Rol ADMIN o ANALYST?}
    C -- No --> E2[403]
    C -- Sí --> D{Formato válido?<br/>id VFU-0001, campos obligatorios}
    D -- No --> E3[400]
    D -- Sí --> F{Id ya existe?}
    F -- Sí --> E4[409]
    F -- No --> G{CVSS coherente?<br/>versión, vector, score 0-10, severidad}
    G -- No --> E3
    G -- Sí --> H{Activos: lista no vacía<br/>y sin repetidos?}
    H -- No --> E3
    H -- Sí --> I{Todos existen?}
    I -- No --> E5[404]
    I -- Sí --> J[Guardar vulnerabilidad ABIERTA<br/>+ vínculos + valoración<br/>en una transacción]
    J --> K([201 Created])
```

### CU-05: Cambio de estado con evidencia y auditoría (T09)

| Campo | Contenido |
| :--- | :--- |
| **Actores** | ANALYST, ADMIN |
| **Precondiciones** | La vulnerabilidad existe; el actor conoce su `version` actual |
| **Flujo principal** | 1. El actor envía `PATCH /api/vulnerabilities/{id}/status` con `nuevoEstado`, `versionActual` y, según el caso, responsable, fecha objetivo o evidencia. 2. El sistema comprueba que `versionActual` coincide con la guardada. 3. Comprueba que la transición está permitida. 4. Comprueba las condiciones del estado destino. 5. En una sola transacción guarda el nuevo estado (la versión sube), un comentario con la evidencia y un evento de auditoría con valor anterior y nuevo. 6. Responde `200`. |
| **Flujos alternativos** | 2a. Versión distinta: `409` (alguien cambió antes; hay que refrescar). 3a. Transición no permitida (p. ej. ABIERTA a RESUELTA, o salir de CERRADA): `400`. 4a. A PENDIENTE sin responsable o sin fecha: `400`. 4b. A RESUELTA sin evidencia: `400`. 0a. VIEWER: `403`. |
| **Postcondiciones** | Éxito: estado nuevo, versión +1, un comentario y un evento de auditoría. Error: sin cambios, comentarios ni auditoría. |

Transiciones permitidas:

```mermaid
stateDiagram-v2
    [*] --> ABIERTA
    ABIERTA --> PENDIENTE_REMEDIACION: responsable + fecha objetivo
    PENDIENTE_REMEDIACION --> RESUELTA: evidencia obligatoria
    RESUELTA --> CERRADA
    RESUELTA --> PENDIENTE_REMEDIACION: reapertura
    CERRADA --> [*]
```

```mermaid
flowchart TD
    A([PATCH /api/vulnerabilities/id/status]) --> B{Rol ADMIN o ANALYST?}
    B -- No --> E1[403]
    B -- Sí --> C{Existe la vulnerabilidad?}
    C -- No --> E2[404]
    C -- Sí --> D{versionActual = versión guardada?}
    D -- No --> E3[409 conflicto]
    D -- Sí --> F{Transición permitida<br/>desde el estado actual?}
    F -- No --> E4[400 sin rastro]
    F -- Sí --> G{Destino PENDIENTE y falta<br/>responsable o fecha?}
    G -- Sí --> E4
    G -- No --> H{Destino RESUELTA y<br/>falta evidencia?}
    H -- Sí --> E4
    H -- No --> I[Transacción: estado + versión+1<br/>+ comentario con evidencia<br/>+ evento de auditoría]
    I --> J([200 OK])
```

### CU-07: Gestión de proveedores e informe de riesgo (T12)

| Campo | Contenido |
| :--- | :--- |
| **Actores** | ADMIN (alta y edición); ANALYST y VIEWER (consulta) |
| **Precondiciones** | Usuario autenticado |
| **Flujo principal** | 1. ADMIN da de alta un proveedor (`POST /api/providers`) con servicio, criticidad, contrato y revisión. 2. Se vinculan activos a él (campo `providerId` del activo). 3. Cualquier rol consulta `GET /api/providers/{id}/report`. 4. El sistema calcula en ese momento activos, pendientes sin duplicar, críticas, "En riesgo" y "Revisión pendiente". |
| **Flujos alternativos** | 1a. ANALYST o VIEWER intentan crear o editar: `403`. 1b. Criticidad inválida: `400`; nombre repetido: `409`. 3a. Proveedor inexistente: `404`. |
| **Postcondiciones** | Alta y ediciones auditadas (`PROVIDER`). El informe no guarda nada. |

```mermaid
flowchart TD
    A([GET /api/providers/id/report]) --> B{Existe?}
    B -- No --> E[404]
    B -- Sí --> C[Activos ACTIVOS del proveedor]
    C --> D[Vulnerabilidades ABIERTA o PENDIENTE<br/>de esos activos, con DISTINCT]
    D --> F{Criticidad ALTA <b>y</b><br/>alguna CRITICA?}
    F -- Sí --> G[enRiesgo = true, nivel ALTO]
    F -- No --> H{Hay pendientes o<br/>revisión vencida?}
    H -- Sí --> I[nivel MEDIO]
    H -- No --> J[nivel BAJO]
    G --> K{Última revisión hace<br/>más de 12 meses?}
    I --> K
    J --> K
    K -- Sí --> L[revisionPendiente = true]
    K -- No --> M[revisionPendiente = false]
    L --> N([200 con el informe])
    M --> N
```

## 3. Seguridad por rol (resumen de lo verificado)

| Operación | ADMIN | ANALYST | VIEWER |
| :--- | :---: | :---: | :---: |
| Consultar activos, vulnerabilidades, proveedores e informe | Sí | Sí | Sí |
| Crear o editar activos, vulnerabilidades, importar, cambiar estado | Sí | Sí | No (403) |
| Crear o editar **proveedores** | Sí | **No (403)** | No (403) |
| Lanzar y descargar informes CSV | Sí | No (403) | No (403) |

Se comprueba en el servidor (`SecurityConfig`) y lo cubren las pruebas automáticas y la carpeta 06 de la colección de Postman.
