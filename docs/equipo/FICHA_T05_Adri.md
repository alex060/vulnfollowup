### Ficha T05: API de alta, consulta y edición de activos
* **Identificador y objetivo:** Crear los endpoints de la API para poder listar, crear, editar y desactivar activos (`/api/assets`), conectando el backend con la tabla `assets` y `providers` de PostgreSQL y respetando los permisos de cada rol.
* **Lleva / Revisa / Demuestra:** Adri / Alex / Pablo.
* **Dependencias:** T03 revisada (tablas en PostgreSQL) y T04 entregada (login y permisos activos).
* **Pasos realizados:**
  1. Creadas las entidades JPA `Provider` y `Asset` en `backend/src/main/java/com/vulnfollowup/backend/model/`, cuadrando sus columnas con `database/schema.sql`.
  2. Creados los DTOs `AssetCreateRequest`, `AssetUpdateRequest` y `AssetResponse` en `dto/` para traducir los nombres del JSON (`nombre`, `tipo`, `estado`, `providerId`, `providerNombre`) y validar los campos obligatorios.
  3. Creados los repositorios `AssetRepository` y `ProviderRepository` en `repository/`.
  4. Creado `AssetService` en `service/` con las reglas de negocio: comprobar tipos y entornos válidos, evitar activos duplicados (mismo nombre y entorno -> error `409`), buscar el proveedor si se indica (`404` si no existe) y permitir desactivar (`INACTIVO`) sin borrar historial.
  5. Creado `AssetController` (`GET /api/assets`, `POST /api/assets`, `PATCH /api/assets/{id}`) y añadido el manejo de `ResponseStatusException` en `GlobalExceptionHandler`.
  6. Creadas 3 pruebas automáticas en `AssetControllerTests.java`.
* **Comprobación normal y de error:**
  - Normal: `ANALYST` crea un activo asociado a `HostingSur` (`201 Created`), lista los activos (`200 OK`) y lo desactiva con `PATCH` (`200 OK`).
  - Error: si se intenta crear un activo repetido con el mismo nombre y entorno devuelve `409 Conflict`; si `VIEWER` intenta crear un activo recibe `403 Forbidden`.
* **Aportación de revisión (Alex):**
  - Revisados `AssetController`, `AssetService`, `AssetRepository`, `Asset`, `Provider` y DTOs comprobando alineación con `database/schema.sql` y `docs/api/README.md`.
  - Verificadas las pruebas existentes (`3/3 OK`) y añadidas comprobaciones adicionales en `AssetControllerTests.java`: rechazo `404` cuando `providerId` no existe, `400` ante tipo de activo inválido, `403` si `VIEWER` intenta `PATCH /api/assets/{id}` y `404` al editar un activo inexistente (`4/4 OK` tras revisión).
  - Limpiada la llamada obsoleta `.asText()` por `.asString()` para Jackson 3 en `AssetControllerTests.java`.
* **Evidencia:** Código en `backend/src/main/java/com/vulnfollowup/backend/` y ejecución de `AssetControllerTests` (4/4 OK).
* **Demostración (pendiente de Pablo):** Pablo arranca el proyecto y prueba el flujo de activos.
* **Tiempo real:** Adri: 60 min (entidades, DTOs, servicio, controlador y pruebas) | Alex: 20 min (revisión de código y ampliación de pruebas de error).
* **Estado y siguiente paso:** Revisada por Alex (pendiente de demostración de Pablo). T06 (Pablo) puede cerrarse cuando T05 quede demostrada.
