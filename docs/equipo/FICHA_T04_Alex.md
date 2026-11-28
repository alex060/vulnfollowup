### Ficha T04: Login y permisos de los tres perfiles
* **Identificador y objetivo:** Implementar autenticación mediante `POST /api/auth/login` con Spring Security, verificación de contraseñas BCrypt, emisión de token JWT Bearer y control de acceso por roles (`ADMIN`, `ANALYST`, `VIEWER`).
* **Lleva / Revisa / Demuestra:** Alex / Pablo / Adri.
* **Dependencias:** T03 entregada y revisada; backend de T02 arrancando.
* **Pasos realizados:**
  1. Añadido `spring-boot-starter-security`, `spring-boot-starter-security-test` y `h2` (solo en ámbito `test`) en `backend/pom.xml`.
  2. Creadas las entidades JPA `Role` y `User` mapeadas a `roles` y `users` de `database/schema.sql`, junto con `RoleRepository` y `UserRepository`.
  3. Implementado `TokenService` (firma HMAC-SHA256 y expiración temporal), `JwtAuthFilter` y `AppUserDetailsService` con `BCryptPasswordEncoder`.
  4. Configurado `SecurityConfig` sin estado (`STATELESS`) con matriz RBAC: lectura (`GET /api/**`) para los 3 roles, escritura de activos/vulnerabilidades/importaciones para `ADMIN` y `ANALYST`, y proveedores/informes exclusivos para `ADMIN`.
  5. Creados `AuthController` (`POST /api/auth/login`, `GET /api/auth/me`), `AuthService`, DTOs `LoginRequest`/`LoginResponse` y `GlobalExceptionHandler` para devolver `400`, `401` y `403` en JSON sin filtrar hashes ni tokens en logs.
  6. Creada batería de 9 pruebas automáticas en `backend/src/test/java/com/vulnfollowup/backend/AuthSecurityTests.java` usando los hashes BCrypt reales de `database/seed_data.sql`.
* **Comprobación normal y de error:**
  - Normal: `GET /api/health` público (200); login con `admin`, `analyst` y `viewer` devuelve token Bearer y rol sin exponer `passwordHash` (200); `GET /api/auth/me` reconoce el usuario autenticado.
  - Error: campos vacíos (400), contraseña errónea o usuario inactivo (401), petición protegida sin token o con token manipulado (401), escritura con `VIEWER` en `POST /api/assets`, `PATCH /api/vulnerabilities/VFU-0001/status` o `POST /api/providers` (403 Forbidden), e intento de `ANALYST` en `POST /api/providers` (403 Forbidden).
* **Aportación de revisión (pendiente de Pablo):** Pablo comprueba el código y ejecuta una petición de escritura con el perfil `VIEWER` (confirmando rechazo 403) y una operación válida con `ANALYST`.
* **Evidencia:** Código en `backend/src/main/java/com/vulnfollowup/backend/`, ejecución de `./mvnw.cmd test` (10 tests OK, 0 fallos) y contrato actualizado en `docs/api/README.md`.
* **Demostración (pendiente de Adri):** Adri arranca el backend con PostgreSQL cargado (`seed_data.sql`) y explica cómo funciona el filtro de seguridad, el BCrypt y la diferencia entre 401 y 403.
* **Tiempo real:** Alex: 60 min (implementación de seguridad, JWT, RBAC y pruebas automáticas).
* **Estado y siguiente paso:** Entregada por Alex (pendiente de revisión de Pablo y demostración de Adri). Adri puede continuar en paralelo con T05 (API de activos) integrando directamente el control de acceso ya activo.
