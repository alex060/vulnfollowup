# Casos de uso y diagramas de flujo (VulnFollowUp)

Los diagramas están en Mermaid: se ven en GitHub, en VS Code (extensión Mermaid) o pegándolos en <https://mermaid.live>.
Para la memoria PDF, exportad cada uno como imagen desde mermaid.live.

## 1. Actores

| Actor | Quién es | Qué puede hacer |
| --- | --- | --- |
| **ADMIN** | Responsable de seguridad | Todo lo de ANALYST + lanzar y descargar informes (`/api/reports`, `/api/jobs`). Las rutas `/api/providers/**` de escritura están reservadas a ADMIN en la configuración de seguridad (el CRUD de proveedores está implementado en T12). |
| **ANALYST** | Analista de vulnerabilidades | Leer; crear/editar activos y vulnerabilidades; valorar CVSS; cambiar estado; comentar; importar JSON. **No** gestiona proveedores ni informes. |
| **VIEWER** | Consulta / auditoría | Solo lectura (GET). Cualquier escritura devuelve `403`. |
| **Sistema (hilo de fondo)** | `ExecutorService` del backend | Genera los informes CSV sin bloquear la petición. |

## 2. Diagrama general de casos de uso

```mermaid
flowchart LR
    V([VIEWER])
    A([ANALYST])
    D([ADMIN])
    subgraph Sistema VulnFollowUp
        CU01(CU-01 Iniciar sesión)
        CU07(CU-07 Consultar y filtrar vulnerabilidades)
        CU02(CU-02 Registrar activo)
        CU03(CU-03 Registrar vulnerabilidad y valorar CVSS)
        CU04(CU-04 Cambiar estado de remediación)
        CU05(CU-05 Importar vulnerabilidades JSON)
        CU06(CU-06 Generar informe CSV en segundo plano)
    end
    V --- CU01
    V --- CU07
    A --- CU01
    A --- CU07
    A --- CU02
    A --- CU03
    A --- CU04
    A --- CU05
    D --- CU01
    D --- CU07
    D --- CU02
    D --- CU03
    D --- CU04
    D --- CU05
    D --- CU06
```

## 3. Especificación de los casos de uso

### CU-01 Iniciar sesión
- **Actores:** ADMIN, ANALYST, VIEWER.
- **Precondiciones:** el usuario existe en la tabla `users` y está activo; el backend está arrancado por HTTPS.
- **Flujo principal:**
  1. El cliente envía `POST /api/auth/login` con `username` y `password`.
  2. El backend busca el usuario y compara la contraseña con su hash BCrypt.
  3. El backend genera un JWT (HS256, 8 h) con el rol y lo devuelve junto al rol.
  4. El cliente guarda el token y lo manda en `Authorization: Bearer <token>` en las siguientes peticiones.
- **Flujos alternativos:**
  - A1. Usuario o contraseña incorrectos → `401 Unauthorized`.
  - A2. Falta `username` o `password` → `400 Bad Request`.
  - A3. Token caducado o manipulado en una petición posterior → `401`.
  - A4. Token válido pero rol sin permiso para la operación → `403 Forbidden`.
- **Postcondiciones:** el cliente dispone de un token válido; el servidor no guarda sesión (stateless).

### CU-02 Registrar activo
- **Actores:** ANALYST, ADMIN.
- **Precondiciones:** sesión iniciada con rol ANALYST o ADMIN.
- **Flujo principal:**
  1. El actor envía `POST /api/assets` con nombre, tipo, responsable, entorno y (opcional) proveedor.
  2. El backend valida campos obligatorios y que tipo y entorno estén en las listas permitidas.
  3. Comprueba que no exista otro activo con el mismo nombre y entorno.
  4. Guarda el activo con estado `ACTIVO` y devuelve `201 Created`.
- **Flujos alternativos:**
  - A1. Campo obligatorio vacío o tipo/entorno no válido → `400`.
  - A2. Ya existe (mismo nombre + entorno) → `409 Conflict`.
  - A3. Rol VIEWER → `403`.
- **Postcondiciones:** el activo existe y puede asociarse a vulnerabilidades.

### CU-03 Registrar vulnerabilidad y valorar CVSS
- **Actores:** ANALYST, ADMIN.
- **Precondiciones:** sesión con rol ANALYST/ADMIN; existen los activos afectados.
- **Flujo principal:**
  1. El actor envía `POST /api/vulnerabilities` con id (`VFU-0001` o `CVE-AAAA-NNNN`), título, vector CVSS 3.1, score, severidad y `assetIds`.
  2. El backend valida el formato del id y que **versión, vector, score y severidad sean coherentes** (se recalcula el score del vector).
  3. Comprueba que el id no exista y que todos los activos existan.
  4. Guarda la vulnerabilidad en estado `ABIERTA`, versión 0, junto a su valoración CVSS, y devuelve `201`.
  5. Más tarde `POST /api/vulnerabilities/{id}/assessment` permite actualizar la valoración con las mismas validaciones.
- **Flujos alternativos:**
  - A1. Vector inválido, score que no corresponde al vector, severidad incompatible, versión distinta de 3.1 o score fuera de 0–10 → `400`.
  - A2. Id ya existente → `409`.
  - A3. Algún activo no existe → `404`.
  - A4. Rol VIEWER → `403`.
- **Postcondiciones:** la vulnerabilidad queda `ABIERTA`, vinculada a ≥1 activo y con CVSS válido.

### CU-04 Cambiar estado de remediación (con control de concurrencia)
- **Actores:** ANALYST, ADMIN.
- **Precondiciones:** la vulnerabilidad existe; el cliente conoce su `version` actual (la leyó antes).
- **Flujo principal:**
  1. El actor envía `PATCH /api/vulnerabilities/{id}/status` con `nuevoEstado`, datos exigidos por la transición y `versionActual`.
  2. El backend abre una transacción y lee la vulnerabilidad.
  3. Comprueba que `versionActual` coincide con la versión guardada.
  4. Comprueba que la transición es válida: `ABIERTA → PENDIENTE_REMEDIACION` (exige responsable y fecha objetivo), `PENDIENTE_REMEDIACION → RESUELTA` (exige evidencia), `RESUELTA → CERRADA` o `RESUELTA → PENDIENTE_REMEDIACION` (reapertura).
  5. En la **misma transacción** guarda el nuevo estado, un comentario con la evidencia y un evento de auditoría.
  6. Devuelve `200` con la vulnerabilidad y `version + 1`.
- **Flujos alternativos:**
  - A1. `versionActual` distinta de la guardada → `409` «Otra persona ha modificado este registro…». No se guarda nada.
  - A2. Dos peticiones leen la misma versión a la vez (T10): `@Version` de JPA deja pasar a la primera; la segunda recibe `409` (`OptimisticLockingFailureException`) y no deja estado, comentario ni auditoría.
  - A3. Transición no permitida o falta responsable/fecha/evidencia → `400`.
  - A4. La vulnerabilidad no existe → `404`.
  - A5. Rol VIEWER → `403`.
- **Postcondiciones:** o bien se guardan las tres cosas (estado + comentario + auditoría) con `version + 1`, o no se guarda nada.

### CU-05 Importar vulnerabilidades desde JSON
- **Actores:** ANALYST, ADMIN.
- **Precondiciones:** sesión con rol ANALYST/ADMIN; el lote es una lista JSON de vulnerabilidades (≥20 en el ejemplo `data/vulnerabilities_seed.json`); los activos referenciados existen.
- **Flujo principal:**
  1. El actor envía `POST /api/imports/vulnerabilities` con el array JSON.
  2. El backend abre **una sola transacción** para todo el lote.
  3. Para cada registro: comprueba duplicados dentro del lote y en la base de datos, valida el CVSS y los activos, y lo guarda.
  4. Si todos son válidos, confirma la transacción y devuelve `201` con `importedCount`.
- **Flujos alternativos:**
  - A1. Un registro falla (CVSS incoherente → `400`, id duplicado → `409`, activo inexistente → `404`): se hace **rollback de todo el lote** y el mensaje indica el número de registro culpable («Registro 2: …»).
  - A2. Lote vacío → `400`.
  - A3. Rol VIEWER → `403`; sin token → `401`.
- **Postcondiciones:** se importan todos los registros o ninguno.

### CU-06 Generar informe CSV en segundo plano
- **Actores:** ADMIN (y el hilo de fondo del sistema).
- **Precondiciones:** sesión con rol ADMIN.
- **Flujo principal:**
  1. El ADMIN envía `POST /api/reports`.
  2. El backend crea un trabajo `PENDING` en la tabla `jobs` y lo entrega al `ExecutorService` (1 hilo, cola de 8).
  3. Responde enseguida `202 Accepted` con cabecera `Location: /api/jobs/{id}`.
  4. El hilo de fondo pasa el trabajo a `RUNNING`, genera el CSV de vulnerabilidades pendientes y lo marca `COMPLETED`.
  5. El ADMIN consulta `GET /api/jobs/{id}` y, cuando está `COMPLETED`, descarga `GET /api/reports/{id}/download`.
- **Flujos alternativos:**
  - A1. Cola llena → el trabajo queda `FAILED` con mensaje para reintentar.
  - A2. Fallo o tiempo agotado al generar → `FAILED` con mensaje.
  - A3. Descarga antes de terminar → `409`; trabajo de otro usuario o inexistente → `404`.
  - A4. Rol ANALYST o VIEWER → `403`.
- **Postcondiciones:** existe un fichero `pendientes-{id}.csv` y el trabajo refleja su estado final.

### CU-07 Consultar y filtrar vulnerabilidades
- **Actores:** ADMIN, ANALYST, VIEWER.
- **Precondiciones:** sesión iniciada.
- **Flujo principal:** el actor envía `GET /api/vulnerabilities` con filtros opcionales `severidad`, `estado`, `assetId`; el backend devuelve la lista con score, severidad, estado, versión y activos afectados (`200`).
- **Flujos alternativos:** sin token → `401`; id inexistente en el detalle → `404`.
- **Postcondiciones:** ninguna (solo lectura).

## 4. Diagramas de secuencia

### 4.1 Inicio de sesión y petición protegida
```mermaid
sequenceDiagram
    actor U as Usuario
    participant C as Cliente
    participant F as JwtAuthFilter
    participant A as AuthController/Service
    participant DB as PostgreSQL
    U->>C: usuario + contraseña
    C->>A: POST /api/auth/login (HTTPS)
    A->>DB: buscar usuario
    DB-->>A: usuario + hash BCrypt
    alt contraseña correcta
        A-->>C: 200 {token, role}
        C->>F: GET /api/assets + Bearer token
        F->>F: validar firma, caducidad y rol
        F-->>C: 200 lista de activos
    else contraseña incorrecta
        A-->>C: 401
    end
```

### 4.2 Cambio de estado con dos usuarios a la vez (T10)
```mermaid
sequenceDiagram
    actor A as Analista 1
    actor B as Analista 2
    participant S as RemediationService
    participant DB as PostgreSQL
    A->>S: PATCH status (versionActual = 0)
    B->>S: PATCH status (versionActual = 0)
    S->>DB: leer vulnerabilidad (version 0) [petición A]
    S->>DB: leer vulnerabilidad (version 0) [petición B]
    S->>DB: UPDATE ... WHERE version = 0 [A]
    DB-->>S: 1 fila actualizada, version = 1
    S-->>A: 200 OK
    S->>DB: UPDATE ... WHERE version = 0 [B]
    DB-->>S: 0 filas (la versión ya es 1)
    S-->>B: 409 "Otra persona ha modificado este registro"
    Note over B,DB: rollback: no queda estado, comentario ni auditoría de B
```

### 4.3 Importación con rollback
```mermaid
sequenceDiagram
    actor A as Analista
    participant I as ImportService (@Transactional)
    participant DB as PostgreSQL
    A->>I: POST /api/imports/vulnerabilities (lote de N registros)
    I->>DB: BEGIN
    loop cada registro
        I->>I: validar duplicados y CVSS
        I->>DB: INSERT vulnerabilidad + valoración + activos
    end
    alt todos válidos
        I->>DB: COMMIT
        I-->>A: 201 importedCount = N
    else falla el registro k
        I->>DB: ROLLBACK (todo el lote)
        I-->>A: 400/409/404 "Registro k: motivo"
    end
```

### 4.4 Informe asíncrono
```mermaid
sequenceDiagram
    actor D as ADMIN
    participant R as ReportService
    participant E as ExecutorService (1 hilo)
    participant DB as PostgreSQL
    D->>R: POST /api/reports
    R->>DB: INSERT job (PENDING)
    R->>E: submit(tarea)
    R-->>D: 202 Accepted + Location /api/jobs/{id}
    E->>DB: job RUNNING
    E->>E: generar pendientes-{id}.csv
    E->>DB: job COMPLETED (recordsProcessed)
    D->>R: GET /api/jobs/{id}
    R-->>D: 200 {status: COMPLETED}
    D->>R: GET /api/reports/{id}/download
    R-->>D: 200 CSV adjunto
```

## 5. Diagrama de actividad: ciclo de vida de una vulnerabilidad

```mermaid
flowchart TD
    Inicio([Alta o importación]) --> AB[ABIERTA]
    AB -->|asignar responsable y fecha objetivo| PE[PENDIENTE_REMEDIACION]
    PE -->|aportar evidencia| RE[RESUELTA]
    RE -->|validar la corrección| CE[CERRADA]
    RE -->|la corrección no vale: reabrir| PE
    CE --> Fin([Fin: estado final])
    AB -.->|cualquier otro salto| X[400 Transición no permitida]
    PE -.->|cualquier otro salto| X
```

## 6. Diagrama de actividad: importación del lote
```mermaid
flowchart TD
    S([Recibir lote JSON]) --> V{¿Lote vacío?}
    V -- sí --> E400[400 Lote vacío]
    V -- no --> T[Abrir transacción]
    T --> R[Siguiente registro]
    R --> D{¿Id duplicado?}
    D -- sí --> RB[Rollback de todo el lote]
    D -- no --> C{¿CVSS y activos válidos?}
    C -- no --> RB
    C -- sí --> G[Guardar registro]
    G --> M{¿Quedan registros?}
    M -- sí --> R
    M -- no --> OK[Commit] --> R201[201 importedCount = N]
    RB --> RE[Respuesta con el nº de registro que falló]
```
