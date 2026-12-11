# Memoria del hito de seguimiento (60-70%) - VulnFollowUp


**Integrantes:** Alex, Adri, Pablo · **Centro:** Instituto Nebrija FP · **Curso:** 2026-2027 · **Entrega:** 11/12/2026

## 1. Stack tecnológico y versiones

| Componente | Tecnología / versión | Fuente |
| --- | --- | --- |
| JDK | Java 21 (destino de compilación; las pruebas se han ejecutado también con JDK 24.0.2) | `pom.xml` (`java.version` 21) |
| Maven | Maven Wrapper con Apache Maven 3.10.1 | `backend/.mvn/wrapper/maven-wrapper.properties` |
| Spring Boot | 4.1.2 (Spring Framework 7, Hibernate 7.4.13): `starter-webmvc`, `data-jpa`, `validation`, `security` | `pom.xml` |
| Seguridad | Spring Security + JWT HS256 propio, BCrypt, RBAC por rol | `security/` |
| CVSS | `us.springett:cvss-calculator` 1.5.1 (solo CVSS 3.1) | `pom.xml` |
| Base de datos | PostgreSQL 16 (ejecución) · driver JDBC `org.postgresql.Driver` · H2 en modo PostgreSQL solo para tests | `application.properties`, `src/test/resources` |
| Infraestructura | API HTTPS en el puerto **8443**, certificado autofirmado PKCS12 generado con `keytool` (`backend/scripts/generate-cert.*`); PostgreSQL en 5432; web de desarrollo en 5173 | README |
| Cliente web | React 19.3 + Vite 8.3 + TypeScript 6.0 (Node 18+) | `desktop-client/package.json` |
| Cliente Android | Kotlin 2.2.10, Android Gradle Plugin 9.5.1, `minSdk` 26, `targetSdk` 37 | `android-app/` |
| Pruebas | JUnit 5 + MockMvc (43 tests en verde: 37 anteriores + 6 de proveedores de Pablo), Postman colección de 71 peticiones en 8 carpetas; Newman (CLI de Postman) para ejecutarla por consola | `backend/src/test`, `backend/tests` |
| Contenedores (opcional) | Docker Compose: postgres:16 + backend + web (nginx) | `docker-compose.yml` |

## 2. Arquitectura y datos

- **Capas del backend:** `controller` (REST y validación de entrada) → `service` (reglas de negocio, transacciones) → `repository` (Spring Data JPA) → PostgreSQL. `dto` separa lo que viaja por la red de las entidades de `model`. El informe CSV usa JDBC (`JdbcTemplate`) en `ReportService`.
- **Diagrama ER:** `database/ER_diagrama.md` (fuente Mermaid) y figura siguiente.

![Diagrama entidad-relación](../diagramas/er.png)

- **Justificación del modelo:** relación N:M `vulnerabilities` ↔ `assets` (una vulnerabilidad afecta a varios activos); una valoración CVSS actual por vulnerabilidad; comentarios y eventos de auditoría ligados a usuario; `jobs` para los trabajos en segundo plano; `providers` opcional por activo; la columna `version` de `vulnerabilities` sostiene el control de concurrencia.
- **Reproducibilidad de la base de datos:** `database/schema.sql` + `database/seed_data.sql` (datos sintéticos, 3 usuarios con BCrypt).
- **Configuración externalizada:** `application.properties` solo contiene `${VARIABLES}`; los valores reales van en `.env` (no versionado). Plantilla: `.env.example`.

## 3. Concurrencia y seguridad

### 3.1 Tareas en segundo plano (`ExecutorService`)
`ReportService` crea un `ThreadPoolExecutor(1, 1, …, new ArrayBlockingQueue<>(8))`. `POST /api/reports` registra un trabajo `PENDING`, lo encola y responde `202 Accepted`; el hilo de fondo lo pasa a `RUNNING` y luego `COMPLETED` o `FAILED`. Un solo hilo con cola acotada impide que dos informes escriban a la vez en el directorio de informes y limita la carga; si la cola está llena, el trabajo termina `FAILED` y se pide reintentar.

### 3.2 Recurso compartido y condiciones de carrera
Recurso compartido: **el estado de una vulnerabilidad** (varios analistas pueden cambiarlo a la vez).
- Mecanismo: **bloqueo optimista** con `@Version` (JPA) más comprobación explícita de `versionActual` en `RemediationService.changeStatus`, dentro de una transacción `@Transactional`. Quien guarda primero gana; el segundo recibe `409 Conflict` y no deja estado, comentario ni auditoría.
- Por qué optimista y no `synchronized`/`ReentrantLock`: el backend puede tener varias instancias y el conflicto debe resolverse en la base de datos, no en la memoria de un solo proceso; además no bloquea a los usuarios que leen.
- Evidencia: `ConcurrencyControllerTests` (2 tests). El primero demuestra el fallo **sin** protección (con SQL que ignora la versión, uno de los dos cambios se pisa); el segundo lanza dos peticiones simultáneas forzadas con `CyclicBarrier` y comprueba que resultan `200` y `409`, versión 1, 1 comentario y 1 evento de auditoría, y que el perdedor puede reintentar con la versión nueva.
- Limitaciones conocidas: `/assessment` no lleva versión (gana la última); altas simultáneas con el mismo id o primera valoración CVSS concurrente terminan en error de clave única (500) en vez de 409. Se dejan documentadas y sin corregir en este hito; se abordarán en la entrega final.

### 3.3 HTTPS
Certificado local autofirmado PKCS12 (`keytool`, RSA 2048, SAN `localhost` y `127.0.0.1`), configurado con `server.ssl.*` en el puerto 8443. El keystore no se versiona (`backend/certs/` está en `.gitignore`). Los clientes de prueba aceptan el certificado de forma explícita (Postman sin verificación SSL o con el `.crt` como CA; Newman `--insecure`).

### 3.4 Autenticación y RBAC
Login → JWT (8 h). `JwtAuthFilter` valida firma y caducidad en cada petición; `SecurityConfig` aplica las reglas en el servidor: VIEWER solo `GET`; ANALYST escribe activos, vulnerabilidades e importaciones; informes y trabajos solo ADMIN; rutas de proveedores de escritura reservadas a ADMIN. Contraseñas con BCrypt. Respuestas: `401` sin credencial válida, `403` sin permiso.

## 4. Casos de uso y diagramas
Especificación completa (actores, precondiciones, flujo principal, flujos alternativos y postcondiciones) y diagramas de secuencia y actividad en [`docs/casos_de_uso.md`](../casos_de_uso.md): CU-01 login, CU-02 activos, CU-03 vulnerabilidad/CVSS, CU-04 cambio de estado con concurrencia, CU-05 importación con rollback, CU-06 informe asíncrono, CU-07 consulta. Diagramas principales:

![Casos de uso](../diagramas/cu_general.png)

![Secuencia: login](../diagramas/seq_login.png)

![Secuencia: cambio de estado con conflicto (T10)](../diagramas/seq_concurrencia.png)

![Secuencia: importación con rollback](../diagramas/seq_import.png)

![Secuencia: informe asíncrono](../diagramas/seq_informe.png)

![Actividad: ciclo de vida](../diagramas/act_estados.png)

![Actividad: importación](../diagramas/act_import.png)

## 5. Evidencias de ejecución
- Suite JUnit (ejecutada el 11/12/2026 con `.\mvnw.cmd test`, Java 24.0.2): `Tests run: 43, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS` (37 anteriores + 6 de proveedores de Pablo). Una primera ejecución falló en `AuthSecurityTests` (esperaba 404 en `/api/providers` cuando T12 aún no existía) y se corrigió a 400.
- Postman/Newman: **[COMPLETAR: captura del resultado de la colección con el backend arrancado]**.
- Pruebas de proveedores (T12, de Pablo): 6 tests, incluidos en la suite anterior y en verde.
- Más evidencias reales de PostgreSQL y API en `docs/evidencias/EVIDENCIAS_T03_T09.md`.

## 6. UI/UX
Wireframes de las pantallas móviles (boceto; export estático en `docs/ui/`). Enlace público de Figma (solo lectura): https://www.figma.com/design/llNnqtgbAJ59zK6OqMKOdu/VulnFollowUp-wireframes. **[COMPLETAR: capturas de la web]**

![Wireframes móviles](../ui/wireframes_moviles.png)

## 7. Estado de los módulos transversales
| Módulo | Estado real hoy | Qué falta |
| --- | --- | --- |
| IPE | Borradores en `docs/ipe/`: Lean Canvas, SWOT/competencia, presupuesto y plan de trabajo | Cifras reales del presupuesto, actas de reunión y portfolios (los completa el equipo) |
| SGE | BPMN del proceso de proveedores, reglas de negocio y regla de riesgo en `docs/sge/` | Revisión por Pablo y validación del criterio de riesgo |
| Digitalización | Diagrama de flujo de datos e informe borrador en `docs/digitalizacion/` | Revisar y completar el análisis con datos reales |
| Sostenibilidad | Decálogo de buenas prácticas y plan de medición en `docs/sostenibilidad/` | Mediciones reales (aún no hay cifras) y auditoría ODS |
| Inglés | README principal y de pruebas, glosario, resumen ejecutivo y guion de vídeo en `docs/english/` | Revisar el guion y grabar el vídeo en la entrega final |

## 8. Declaración de uso de IA
Cada miembro declara aquí su uso de IA. Se incluye la de Alex (a revisar por él) y quedan los huecos de Adri y Pablo.

**Alex.** He usado Claude (Anthropic) como asistente en: la implementación y las pruebas de concurrencia de T10 (`@Version`, manejador del 409 y `ConcurrencyControllerTests`); la configuración de credenciales externas y HTTPS local; la integración de HTTPS en la colección Postman de Pablo; la especificación de casos de uso y los diagramas; el README y los borradores de los módulos transversales. Integré en mi rama los cambios de Adri y Pablo y corregí un fallo de un test existente tras esa integración. La suite completa la ejecuté yo en mi equipo (`.\mvnw.cmd test`, 43 de 43 correctos). Los commits llevan a Claude como coautor. Los resultados de tests y los commits de esta memoria son de mis ejecuciones en mi equipo, y me preparo para explicar en la defensa lo que hace el control de concurrencia de T10 (`@Version`, el 409 y por qué el segundo usuario no pisa el cambio del primero).

**Adri.** **[COMPLETAR]** (en su ficha de T11 consta apoyo de Codex.)

**Pablo.** **[COMPLETAR]**
