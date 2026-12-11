# Anexo — Evidencias de pruebas (T03 – T09 – T11)

Registro de ejecuciones reales sobre PostgreSQL 16 (`vulnfollowup-db-1`), backend Spring Boot (`http://localhost:8088/api`) y suite de pruebas Maven. No se incluyen contraseñas ni tokens completos.

---

## 1. `database/tests.sql` en PostgreSQL (31/31 OK — T03)

Comando ejecutado:
```powershell
Get-Content database/tests.sql | docker exec -i vulnfollowup-db-1 psql -U postgres -d vulnfollowup_db
```

Resultado obtenido (31 pruebas `OK`, 0 `FALLO`):
```text
NOTICE:  OK    | Relacion invalida: activo inexistente -> rechazado
NOTICE:  OK    | Relacion invalida: vulnerabilidad inexistente -> rechazado
NOTICE:  OK    | Asociacion duplicada (VFU-0001, activo 1) -> rechazado
NOTICE:  OK    | Activo con proveedor inexistente -> rechazado
NOTICE:  OK    | Borrar proveedor que tiene activos -> rechazado
NOTICE:  OK    | Borrar activo con vulnerabilidades asociadas -> rechazado
NOTICE:  OK    | Usuario duplicado -> rechazado
NOTICE:  OK    | Activo duplicado (mismo nombre y entorno) -> rechazado
NOTICE:  OK    | Segunda valoracion CVSS para la misma vulnerabilidad -> rechazado
NOTICE:  OK    | Rol inexistente -> rechazado
NOTICE:  OK    | Identificador con formato invalido -> rechazado
NOTICE:  OK    | Estado inexistente -> rechazado
NOTICE:  OK    | Pasar a PENDIENTE sin responsable ni fecha -> rechazado
NOTICE:  OK    | Version negativa -> rechazado
NOTICE:  OK    | Comentario vacio -> rechazado
NOTICE:  OK    | CVSS: vector mal formado -> rechazado
NOTICE:  OK    | CVSS: version 4.0 (no soportada en esta fase) -> rechazado
NOTICE:  OK    | CVSS: score mayor de 10 -> rechazado
NOTICE:  OK    | CVSS: score negativo -> rechazado
NOTICE:  OK    | CVSS: severidad incoherente con el score (9,8 como BAJA) -> rechazado
NOTICE:  OK    | Vulnerabilidades cargadas -> 8
NOTICE:  OK    | Asociaciones cargadas -> 11
NOTICE:  OK    | Cuentas de prueba (admin, analyst, viewer) -> 3
NOTICE:  OK    | Hashes BCrypt (ninguna clave en texto plano) -> 0
NOTICE:  OK    | VFU-0001 afecta a 2 activos -> 2
NOTICE:  OK    | HostingSur: filas del join (inflado) -> 4
NOTICE:  OK    | HostingSur: pendientes sin duplicar (VFU-0001, 0002, 0007) -> 3
NOTICE:  OK    | Alta de activo nuevo -> aceptado correctamente
NOTICE:  OK    | Alta de vulnerabilidad + valoracion CVSS + activo afectado -> aceptado correctamente
NOTICE:  OK    | Cambio de estado valido: ABIERTA -> PENDIENTE con responsable y fecha, version +1 -> aceptado correctamente
NOTICE:  OK    | Desactivar un activo en lugar de borrarlo -> aceptado correctamente
```

---

## 2. Suite completa `./mvnw.cmd test` (35/35 OK — cierre T09)

Comando ejecutado en `backend/`:
```powershell
.\mvnw.cmd test
```

Resultado obtenido:
```text
[INFO] Results:
[INFO]
[INFO] Tests run: 35, Failures: 0, Errors: 0, Skipped: 0
[INFO]
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
[INFO] Total time:  30.947 s
```

---

## 3. Cambio de estado válido en Postman (`ABIERTA` -> `PENDIENTE_REMEDIACION`)

* **Login previo:** `POST http://localhost:8088/api/auth/login` (usuario `analyst`) -> usar el `token` devuelto en *Authorization -> Bearer Token*.
* **Endpoint:** `PATCH http://localhost:8088/api/vulnerabilities/VFU-0006/status`

**Body:**
```json
{
  "nuevoEstado": "PENDIENTE_REMEDIACION",
  "responsable": "Equipo Sistemas",
  "fechaObjetivo": "2026-12-20",
  "evidencia": "Asignado en revision de seguridad",
  "versionActual": 0
}
```

**Respuesta (`200 OK`):**
```json
{
  "id": "VFU-0006",
  "titulo": "Fuga de informacion en logs del portatil de administracion",
  "descripcion": "Los registros locales incluyen datos de sesion.",
  "estado": "PENDIENTE_REMEDIACION",
  "cvssVersion": "3.1",
  "cvssVector": "CVSS:3.1/AV:L/AC:H/PR:L/UI:R/S:U/C:L/I:N/A:N",
  "score": 2.2,
  "severidad": "BAJA",
  "responsable": "Equipo Sistemas",
  "fechaObjetivo": "2026-12-20",
  "version": 1,
  "activosAfectados": [
    { "id": 6, "nombre": "Portatil de administracion" }
  ]
}
```

*(Para repetir la captura en Postman sobre otra vulnerabilidad abierta, usar `VFU-0005` con `"versionActual": 0`).*

---

## 4. Salto de estado prohibido en Postman (`ABIERTA` -> `RESUELTA`)

* **Endpoint:** `PATCH http://localhost:8088/api/vulnerabilities/VFU-0005/status`

**Body:**
```json
{
  "nuevoEstado": "RESUELTA",
  "responsable": "Equipo Pasarela",
  "fechaObjetivo": "2026-12-20",
  "evidencia": "Intento de salto directo",
  "versionActual": 0
}
```

**Respuesta (`400 Bad Request`):**
```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Transicion no permitida: ABIERTA -> RESUELTA. Desde ABIERTA solo se puede pasar a [PENDIENTE_REMEDIACION]"
}
```

---

## 5. Historial de auditoría (`GET .../history`)

* **Endpoint:** `GET http://localhost:8088/api/vulnerabilities/VFU-0006/history`

**Respuesta (`200 OK`):**
```json
[
  {
    "id": 8,
    "accion": "STATUS_CHANGE",
    "valorAnterior": "estado=ABIERTA; responsable=null; fechaObjetivo=null",
    "valorNuevo": "estado=PENDIENTE_REMEDIACION; responsable=Equipo Sistemas; fechaObjetivo=2026-12-20",
    "usuario": "analyst",
    "fecha": "2026-12-11T09:03:03.539564Z"
  }
]
```

---

## 6. Diagrama Entidad-Relación (T03)

El diagrama Mermaid está en `database/ER_diagrama.md` y se renderiza directamente en GitHub o en `https://mermaid.live`.
