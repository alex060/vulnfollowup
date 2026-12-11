# Especificación del Contrato Inicial de la API REST (T01)

* **Versión:** 1.0.0 (Borrador inicial acordado por Alex para T01)
* **Base URL:** `https://localhost:8443/api` (certificado local autofirmado)
* **Formato de intercambio:** `application/json;charset=UTF-8`

---

## 1. Códigos de Estado HTTP Estándar

* `200 OK`: Consulta o actualización realizada correctamente.
* `201 Created`: Recurso creado con éxito (devuelve el objeto creado con su ID generado).
* `400 Bad Request`: Error de validación en los datos de entrada (campos obligatorios vacíos, score fuera de rango 0-10, etc.).
* `401 Unauthorized`: No se ha enviado credencial o las credenciales son incorrectas.
* `403 Forbidden`: El usuario autenticado no tiene permisos para esta acción (ej. `VIEWER` intentando crear un activo).
* `404 Not Found`: El recurso solicitado no existe (ID inexistente).
* `409 Conflict`: Conflicto de concurrencia optimista (versión desactualizada) o clave única duplicada.

---

## 2. Endpoints y Payloads de Datos

### 2.1. Comprobación de Salud (Público)
* **Endpoint:** `GET /api/health` o `GET /hola`
* **Acceso:** Público (sin autenticación).
* **Respuesta (`200 OK`):**
```json
{
  "status": "UP",
  "service": "VulnFollowUp API",
  "timestamp": "2026-11-15T16:00:00Z"
}
```

---

### 2.2. Autenticación (`POST /api/auth/login`)
* **Acceso:** Público.
* **Request Body:**
```json
{
  "username": "analyst",
  "password": "Analyst123!"
}
```
* **Respuesta (`200 OK`):**
```json
{
  "username": "analyst",
  "role": "ANALYST",
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "type": "Bearer",
  "authenticated": true
}
```
* **Uso en peticiones protegidas:** Enviar cabecera `Authorization: Bearer <token>`.
* **Endpoint de sesión actual (`GET /api/auth/me`):** Requiere token válido; devuelve `username`, `role` y `authenticated`.

---

### 2.3. Gestión de Activos (`/api/assets`)

#### `GET /api/assets`
* **Acceso:** `ADMIN`, `ANALYST`, `VIEWER`.
* **Respuesta (`200 OK`):**
```json
[
  {
    "id": 1,
    "nombre": "API de pagos",
    "tipo": "SERVICIO_WEB",
    "responsable": "Equipo Pasarela",
    "entorno": "PRODUCCION",
    "estado": "ACTIVO",
    "providerId": 1,
    "providerNombre": "HostingSur"
  }
]
```

#### `POST /api/assets`
* **Acceso:** `ADMIN`, `ANALYST`.
* **Request Body:**
```json
{
  "nombre": "Servidor de Base de Datos Principal",
  "tipo": "INFRAESTRUCTURA",
  "responsable": "Equipo DBA",
  "entorno": "PRODUCCION",
  "providerId": 1
}
```
* **Respuesta (`201 Created`):** Devuelve el objeto creado con su `id` asignado.

---

### 2.4. Gestión de Vulnerabilidades (`/api/vulnerabilities`)

#### `GET /api/vulnerabilities`
* **Acceso:** `ADMIN`, `ANALYST`, `VIEWER`.
* **Filtros opcionales por query params:** `?severidad=CRITICA&estado=ABIERTA&assetId=1`
* **Respuesta (`200 OK`):**
```json
[
  {
    "id": "VFU-0001",
    "titulo": "Inyección SQL en endpoint de autenticación",
    "descripcion": "Fallo de sanitización que permite bypass de login.",
    "estado": "ABIERTA",
    "score": 9.8,
    "severidad": "CRITICA",
    "responsable": "Alex",
    "fechaObjetivo": "2026-12-01",
    "version": 0,
    "activosAfectados": [
      { "id": 1, "nombre": "API de pagos" }
    ]
  }
]
```

#### `POST /api/vulnerabilities`
* **Acceso:** `ADMIN`, `ANALYST`.
* **Request Body:**
```json
{
  "id": "VFU-0001",
  "titulo": "Inyección SQL en endpoint de autenticación",
  "descripcion": "Fallo de sanitización que permite bypass de login.",
  "cvssVersion": "3.1",
  "cvssVector": "CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H",
  "score": 9.8,
  "severidad": "CRITICA",
  "assetIds": [1]
}
```
* **Respuesta (`201 Created`):** Devuelve el registro creado con estado `ABIERTA` por defecto.

#### `PATCH /api/vulnerabilities/{id}/status`
* **Acceso:** `ADMIN`, `ANALYST`.
* **Propósito:** Cambio de fase en el flujo de remediación con evidencia y control de versión optimista.
* **Request Body:**
```json
{
  "nuevoEstado": "RESUELTA",
  "responsable": "Alex",
  "fechaObjetivo": "2026-12-01",
  "evidencia": "Se parametrizó la consulta con PreparedStatement en Commit #a1b2c3d.",
  "versionActual": 0
}
```
* **Respuesta (`200 OK`):** Devuelve el objeto actualizado con `version: 1`.
* **Respuesta (`409 Conflict`):** Si `versionActual` no coincide con la versión en base de datos. También si dos peticiones leyeron la misma versión y llegan a la vez (T10): la primera en guardar gana y la otra recibe `409` con el mensaje «Otra persona ha modificado este registro. Actualiza y revisa tu cambio». De la rechazada no queda estado, comentario ni auditoría. El cliente debe refrescar (`GET /api/vulnerabilities/{id}`), revisar el dato actual y decidir si repite su cambio; no se reintenta automáticamente.
* **Transiciones permitidas:** `ABIERTA` a `PENDIENTE_REMEDIACION` (exige `responsable` y `fechaObjetivo`), `PENDIENTE_REMEDIACION` a `RESUELTA` (exige `evidencia`), `RESUELTA` a `CERRADA` y `RESUELTA` a `PENDIENTE_REMEDIACION` (reapertura). `CERRADA` es final.
* **Respuesta (`400 Bad Request`):** Estado inválido, transición no permitida o falta responsable, fecha o evidencia. No se guarda nada.
* Cada cambio válido guarda en la misma transacción el estado, un comentario con la evidencia y un evento de auditoría.

#### `GET /api/vulnerabilities/{id}/comments` y `POST /api/vulnerabilities/{id}/comments`
* **Acceso:** `GET` para `ADMIN`, `ANALYST`, `VIEWER`; `POST` para `ADMIN`, `ANALYST`.
* **Request Body (`POST`):** `{ "texto": "Reproducido en pruebas", "evidencia": "captura-123.png" }` (`evidencia` opcional).
* **Respuesta:** `201 Created` (`POST`) o `200 OK` (`GET`, orden cronológico) con `{ "id", "autor", "fecha", "texto", "evidencia" }`. `404` si la vulnerabilidad no existe.

#### `GET /api/vulnerabilities/{id}/history`
* **Acceso:** `ADMIN`, `ANALYST`, `VIEWER`.
* **Respuesta (`200 OK`):** Eventos de auditoría en orden cronológico: `{ "id", "accion": "STATUS_CHANGE", "valorAnterior", "valorNuevo", "usuario", "fecha" }`.

#### `POST /api/vulnerabilities/{id}/assessment`
* **Acceso:** `ADMIN`, `ANALYST`.
* **Propósito:** Registrar o actualizar la valoración CVSS 3.1 Base validando correspondencia exacta entre versión, vector, score y severidad.
* **Request Body:**
```json
{
  "cvssVersion": "3.1",
  "cvssVector": "CVSS:3.1/AV:N/AC:L/PR:L/UI:N/S:U/C:H/I:N/A:N",
  "score": 6.5,
  "severidad": "MEDIA"
}
```
* **Respuesta (`200 OK`):** Devuelve la vulnerabilidad actualizada con los campos CVSS validados (`severidad` se calcula automáticamente en backend si se omite).
* **Respuesta (`400 Bad Request`):** Si la versión no es `3.1`, falta alguna métrica, el score no corresponde al vector o la severidad es incompatible.

---

### 2.5. Gestión de Proveedores TIC (`/api/providers`)

#### `GET /api/providers`
* **Acceso:** `ADMIN`, `ANALYST`, `VIEWER`.
* **Respuesta (`200 OK`):**
```json
[
  {
    "id": 1,
    "nombre": "HostingSur",
    "servicio": "Hosting Cloud e Infraestructura",
    "criticidad": "ALTA",
    "contratoReferencia": "CONT-2026-091",
    "contacto": "soporte@hostingsur.ejemplo.es",
    "ultimaRevision": "2026-10-15"
  }
]
```

#### `GET /api/providers/{id}`
* **Acceso:** `ADMIN`, `ANALYST`, `VIEWER`. `404` si no existe.

#### `POST /api/providers`
* **Acceso:** solo `ADMIN` (`ANALYST` y `VIEWER` reciben `403`).
* **Request Body:** `{ "nombre": "HostingSur", "servicio": "Hosting Cloud", "criticidad": "ALTA", "contratoReferencia": "CONT-2026-091", "contacto": "soporte@hostingsur.ejemplo.es", "ultimaRevision": "2026-10-15" }`. Obligatorios: `nombre`, `servicio`, `criticidad` (`BAJA`, `MEDIA` o `ALTA`).
* **Respuestas:** `201 Created` con el proveedor; `400` si falta un campo o la criticidad no es válida; `409` si ya existe un proveedor con ese nombre (sin distinguir mayúsculas).

#### `PATCH /api/providers/{id}`
* **Acceso:** solo `ADMIN`. Solo se cambian los campos que vengan informados. `200`, `400`, `404` o `409` (nombre repetido).

#### `GET /api/providers/{id}/report`
* **Acceso:** `ADMIN`, `ANALYST`, `VIEWER`.
* **Propósito:** Resumen de riesgo del proveedor. Una vulnerabilidad que afecte a varios activos del mismo proveedor se cuenta **una sola vez**.
* **Regla de riesgo** (detalle en `docs/sge/REGLA_RIESGO_PROVEEDORES.md`): pendiente = `ABIERTA` o `PENDIENTE_REMEDIACION`; `enRiesgo` = criticidad `ALTA` **y** alguna pendiente `CRITICA`; `revisionPendiente` = sin fecha de revisión o con más de 12 meses; nivel `ALTO` si `enRiesgo`, `MEDIO` si hay pendientes o revisión pendiente, `BAJO` en otro caso. Se calcula en cada consulta.
* **Respuesta (`200 OK`):**
```json
{
  "providerId": 1,
  "nombre": "HostingSur",
  "criticidad": "ALTA",
  "totalActivos": 3,
  "totalVulnerabilidadesPendientes": 2,
  "vulnerabilidadesCriticas": 1,
  "enRiesgo": true,
  "revisionPendiente": false,
  "nivelRiesgoCalculado": "ALTO",
  "vulnerabilidadesPendientes": [
    { "id": "VFU-0001", "titulo": "Inyección SQL", "severidad": "CRITICA", "estado": "ABIERTA", "fechaObjetivo": null }
  ]
}
```

---

### 2.6. Resumen de Dashboard (`GET /api/dashboard/summary`)
* **Acceso:** `ADMIN`, `ANALYST`, `VIEWER`.
* **Respuesta (`200 OK`):**
```json
{
  "totalActivos": 12,
  "totalVulnerabilidades": 25,
  "porSeveridad": {
    "CRITICA": 4,
    "ALTA": 8,
    "MEDIA": 10,
    "BAJA": 3
  },
  "porEstado": {
    "ABIERTA": 5,
    "PENDIENTE_REMEDIACION": 12,
    "RESUELTA": 6,
    "CERRADA": 2
  }
}
```

## T11. Informes CSV de vulnerabilidades pendientes

Las tres operaciones requieren JWT con rol `ADMIN`. Cada administrador consulta y descarga sus propios informes.

| Método y ruta | Respuesta |
| --- | --- |
| `POST /api/reports` | `202 Accepted` con el trabajo y la cabecera `Location: /api/jobs/{id}`. Sin cuerpo de entrada. |
| `GET /api/jobs/{id}` | `200 OK` con `id`, `status`, `createdAt`, `finishedAt`, `recordsProcessed` y `message`. |
| `GET /api/reports/{id}/download` | `200 OK` con un adjunto `pendientes-{id}.csv` en UTF-8. Devuelve `409` mientras el trabajo carezca de un resultado completado. |

El estado pasa de `PENDING` a `RUNNING` y acaba en `COMPLETED` o `FAILED`. Si la cola está llena, el trabajo queda en `FAILED` con un mensaje para reintentar. Un ID desconocido o de otro usuario devuelve `404`. Una descarga cuyo archivo ya no exista también devuelve `404`.
