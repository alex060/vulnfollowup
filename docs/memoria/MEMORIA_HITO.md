# Memoria del hito de seguimiento (60-70%) - VulnFollowUp


**Integrantes:** Alex, Adri, Pablo · **Centro:** Instituto Nebrija FP · **Curso:** 2026-2027 · **Entrega:** 11/12/2026

## 1. Stack tecnológico y versiones

| Componente | Tecnología / versión | Fuente |
| --- | --- | --- |
| JDK | Java 21 como destino de compilación. Alex ejecutó Maven con JDK 24.0.2. La prueba integrada por HTTPS se ejecutó con JDK 25 (25+37-LTS-3491) | `pom.xml` y registro de pruebas |
| Maven | Maven Wrapper con Apache Maven 3.10.1 | `backend/.mvn/wrapper/maven-wrapper.properties` |
| Spring Boot | 4.1.2, Hibernate 7.4.13.Final y Tomcat embebido 11.0.27. Módulos Web MVC, Data JPA, Validation y Security | `pom.xml` |
| Seguridad | Spring Security + JWT HS256 propio, BCrypt, RBAC por rol | `security/` |
| CVSS | `us.springett:cvss-calculator` 1.5.1 (solo CVSS 3.1) | `pom.xml` |
| Base de datos | PostgreSQL 18.3 en la prueba integrada, driver PostgreSQL JDBC 42.7.14 y H2 en modo PostgreSQL en las pruebas automatizadas | Configuración y registro de pruebas |
| Infraestructura | API HTTPS en el puerto **8443**, certificado autofirmado PKCS12 generado con `keytool` (`backend/scripts/generate-cert.*`); PostgreSQL en 5432; web de desarrollo en 5173 | README |
| Cliente web | React 19.3.1, Vite 8.3.8 y TypeScript 6.0. Prueba local con Node 26.7.0 | `desktop-client/package-lock.json` |
| Cliente Android | Kotlin 2.2.10, Android Gradle Plugin 9.5.1, `minSdk` 26, `targetSdk` 37 | `android-app/` |
| Pruebas | JUnit 5 + MockMvc (43 tests en verde: 37 anteriores + 6 de proveedores de Pablo), Postman colección de 71 peticiones en 8 carpetas; Newman (CLI de Postman) para ejecutarla por consola | `backend/src/test`, `backend/tests` |
| Despliegue probado | Backend y PostgreSQL arrancados directamente en Windows. La prueba con Docker Compose queda pendiente | README y registro de pruebas |

## 2. Arquitectura y datos

- **Capas del backend.** El controlador recibe la petición y valida los datos de entrada. El servicio aplica las reglas y gestiona las transacciones. El repositorio lee o guarda los datos en PostgreSQL. Los DTO definen qué campos viajan entre el cliente y la API. Para el CSV usamos una consulta JDBC en `ReportService`.
- **Diagrama ER:** `database/ER_diagrama.md` (fuente Mermaid) y figura siguiente.

![Diagrama entidad-relación](../diagramas/er.png)

- **Justificación del modelo:** relación N:M `vulnerabilities` ↔ `assets` (una vulnerabilidad afecta a varios activos); una valoración CVSS actual por vulnerabilidad; comentarios y eventos de auditoría ligados a usuario; `jobs` para los trabajos en segundo plano; `providers` opcional por activo; la columna `version` de `vulnerabilities` sostiene el control de concurrencia.
- **Reproducibilidad de la base de datos:** `database/schema.sql` + `database/seed_data.sql` (datos sintéticos, 3 usuarios con BCrypt).
- **Configuración externalizada:** `application.properties` solo contiene `${VARIABLES}`; los valores reales van en `.env` (no versionado). Plantilla: `.env.example`.

## 3. Concurrencia y seguridad

### 3.1 Tareas en segundo plano (`ExecutorService`)
Cuando un ADMIN pide un informe con `POST /api/reports`, guardamos la petición en `jobs` como `PENDING` y devolvemos `202` con su identificador. El `ExecutorService` usa un hilo y deja hasta ocho informes en espera. Así solo se genera un CSV cada vez y la cola tiene un límite. Si se llena, el nuevo trabajo queda en `FAILED` con un mensaje para intentarlo más tarde.

El hilo pone el trabajo en `RUNNING`, consulta los pendientes y usa `ProcessBuilder` para arrancar otro programa Java que escribe el CSV. Espera hasta 30 segundos y comprueba la salida. El resultado pasa a `COMPLETED` o `FAILED`. Quien pidió el informe puede consultar el estado por ID y descargar el CSV cuando esté listo.

### 3.2 Recurso compartido y condiciones de carrera
Recurso compartido: **el estado de una vulnerabilidad** (varios analistas pueden cambiarlo a la vez).
- Mecanismo: **bloqueo optimista** con `@Version` (JPA) más comprobación explícita de `versionActual` en `RemediationService.changeStatus`, dentro de una transacción `@Transactional`. Quien guarda primero gana; el segundo recibe `409 Conflict` y no deja estado, comentario ni auditoría.
- Por qué optimista y no `synchronized`/`ReentrantLock`: el backend puede tener varias instancias y el conflicto debe resolverse en la base de datos, no en la memoria de un solo proceso; además no bloquea a los usuarios que leen.
- Evidencia: `ConcurrencyControllerTests` (2 tests). El primero demuestra el fallo **sin** protección (con SQL que ignora la versión, uno de los dos cambios se pisa); el segundo lanza dos peticiones simultáneas forzadas con `CyclicBarrier` y comprueba que resultan `200` y `409`, versión 1, 1 comentario y 1 evento de auditoría, y que el perdedor puede reintentar con la versión nueva.
- Limitaciones conocidas: `/assessment` no lleva versión (gana la última); altas simultáneas con el mismo id o primera valoración CVSS concurrente terminan en error de clave única (500) en vez de 409. Se dejan documentadas y sin corregir en este hito; se abordarán en la entrega final.

### 3.3 HTTPS
Certificado local autofirmado PKCS12 (`keytool`, RSA 2048, SAN `localhost` y `127.0.0.1`), configurado con `server.ssl.*` en el puerto 8443. El keystore no se versiona (`backend/certs/` está en `.gitignore`). Los clientes de prueba aceptan el certificado de forma explícita (Postman sin verificación SSL o con el `.crt` como CA; Newman `--insecure`).

### 3.4 Autenticación y RBAC
Al iniciar sesión, la API devuelve un JWT que dura ocho horas. El servidor comprueba su firma y caducidad y aplica los permisos del rol. VIEWER puede consultar, ANALYST también puede gestionar activos y vulnerabilidades e importar datos, y ADMIN puede además editar proveedores y pedir informes. Las contraseñas se guardan como hash BCrypt. Una credencial inválida devuelve `401` y la falta de permiso devuelve `403`.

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
- **Postman/Newman.** La colección completa se ejecutó sobre la versión integrada `0c4ef0c`, con HTTPS, PostgreSQL 18.3 y una base aparte cargada con los datos iniciales. Newman 6.2.3 ejecutó **71 peticiones y 99 comprobaciones, con 0 fallos**. Se mantuvo la verificación SSL usando el certificado público local. El ADMIN descargó el CSV con `200` y el ANALYST recibió `403` al intentar descargarlo. [Resultado y comandos para repetirlo](../pruebas/RESULTADOS_HITO.md).
- **Login web.** Compilaron React y TypeScript y pasó ESLint. Probamos la petición a través de Vite contra la API HTTPS. Un ANALYST válido recibió `200`, su rol y un token. Una contraseña incorrecta devolvió `401`.
- Pruebas ejecutadas por Pablo en su equipo el 11/12/2026 (sobre `0c4ef0c`): la suite completa (`Tests run: 43, Failures: 0, Errors: 0`, 18:41), `ProviderControllerTests` de T12 (6 tests en verde, 18:42) y `ConcurrencyControllerTests` de T10 (2 tests en verde, 18:44). Como revisión de T10 comentó `@Version` temporalmente y las dos pruebas fallaron en el `setUp` (`NULL not allowed for column "version"`), lo que muestra que `@Version` también inicializa la versión; se restauró y volvió a verde. Detalle en `docs/memoria/MEMORIA_PABLO_T03_T06_T09_T12.md` (apartado 4).
- **App en marcha con PostgreSQL (ejecutado por Pablo, 11/12/2026, 19:26).** Con `vulnfollowup_db` cargada con el esquema y los datos iniciales y el certificado local, el backend arrancó en `https://localhost:8443` y `GET /api/health` respondió `"status":"UP"`. El navegador marca "No es seguro" porque el certificado es autofirmado de desarrollo.
- **Revisión de T08 por Pablo (11/12/2026, 19:29).** Como ANALYST, importó `data/vulnerabilities_invalid.json`: la API devolvió `400` con `Registro 2: La severidad 'BAJA' no corresponde al score 9.8 (debe ser CRITICA)` y el primer registro del lote, que era válido, no quedó guardado (`VFU-0201` devolvió `404`), es decir, se deshace todo el lote. Después importó `data/vulnerabilities_seed.json`: `201` con `importedCount: 20` y `VFU-0101` consultable (`200`).
- **Demostración de T11 por Pablo (11/12/2026, 19:35).** Con la app en marcha, el ADMIN pidió un informe CSV (`202`), el trabajo pasó de `RUNNING` a `COMPLETED` con 26 filas, la descarga devolvió `200` y un VIEWER recibió `403` al consultar y al descargar. No se probó el caso de fallo.
- **Demostración de T05 por Pablo (11/12/2026, 19:37).** Con la app en marcha, un ANALYST creó un activo vinculado a HostingSur (`201`), lo vio en la lista, lo desactivó con `PATCH` a `INACTIVO` (`200`, sin borrarlo), un duplicado con el mismo nombre y entorno devolvió `409` y un VIEWER recibió `403`.
- **T15 (esqueleto Android), Pablo, 11/12/2026.** Abrió `android-app/` en Android Studio: el proyecto compila y el login funciona contra la API. No hay captura de esta prueba.
- Más evidencias reales de PostgreSQL y API en `docs/evidencias/EVIDENCIAS_T03_T09.md`.

![Suite completa ejecutada por Pablo: 43 tests](../evidencias/PABLO_01_suite_43_tests.png)

![ProviderControllerTests (T12): 6 tests](../evidencias/PABLO_02_T12_proveedores_6_tests.png)

![ConcurrencyControllerTests (T10): 2 tests](../evidencias/PABLO_03_T10_concurrencia_2_tests.png)

![Comprobación de Pablo al quitar temporalmente @Version: falló la preparación de la prueba](../evidencias/PABLO_04_T10_sin_version_falla.png)

![Health check por HTTPS con PostgreSQL (19:26)](../evidencias/PABLO_05_health_https.png)

![Revisión de T08: lote inválido con rollback y lote de 20 (19:29)](../evidencias/PABLO_06_T08_revision.png)

![Demostración de T11: informe CSV en segundo plano (19:35)](../evidencias/PABLO_07_T11_demo.png)

![Demostración de T05: flujo de activos (19:37)](../evidencias/PABLO_08_T05_demo.png)

![Extracto de la salida de Newman de la prueba integrada](../evidencias/NEWMAN_HITO_2026-12-11.png)

| Comprobación | Qué se debe ver en la demo |
| --- | --- |
| T09 · Remediación | El caso pasa de ABIERTA a PENDIENTE_REMEDIACION, RESUELTA y CERRADA. En comentarios aparece la evidencia y en el historial se ve quién hizo cada cambio. |
| T10 · Dos ediciones a la vez | Las dos peticiones salen con la misma versión. Una obtiene 200 y la otra 409. Solo la aceptada deja cambio, comentario y auditoría. |
| T12 · Informe de proveedores | SoporteLocal no tiene activos, PagoSeguro tiene la revisión vencida y HostingSur cuenta una sola vez una vulnerabilidad vinculada a dos activos. Un ANALYST recibe 403 al intentar editar. |

### Comprobaciones personales de Adri

Preparé una base de pruebas con los datos iniciales y arranqué el backend por HTTPS. La ruta `/api/health` devolvió `UP`.

![Adri: backend de pruebas en marcha por HTTPS](../evidencias/ADRI_HTTPS_health.png)

**T09.** En Postman pasé VFU-0006 de abierta a pendiente, resuelta y cerrada. El historial muestra los tres cambios hechos por el usuario de prueba `analyst`. En comentarios se quedó guardada la evidencia que escribí al resolverla.

![T09: cambios de estado, evidencia e historial en PostgreSQL](../evidencias/ADRI_T09_remediacion.png)

![T09: evidencia de la resolución guardada en comentarios](../evidencias/ADRI_T09_comentarios.png)

**T10.** En Postman repetí una petición con la versión 0 cuando el registro ya estaba en la 1. La API respondió 409. Después ejecuté las dos pruebas de concurrencia de Maven y ambas pasaron. Esas pruebas reproducen el caso simultáneo y comprueban que el cambio rechazado no deja comentario ni auditoría.

![T10: Postman rechaza el segundo envío con una versión antigua](../evidencias/ADRI_T10_version_antigua.png)

![T10: las dos pruebas de concurrencia pasan](../evidencias/ADRI_T10_concurrencia.png)

**T12.** Consulté tres informes como ANALYST. SoporteLocal salió con cero activos y PagoSeguro con la revisión pendiente. En HostingSur, VFU-0001 aparece una sola vez aunque afecta a dos activos. Cuando intenté cambiar el servicio de HostingSur, el servidor me devolvió 403.

![T12: SoporteLocal sin activos](../evidencias/ADRI_T12_sin_activos.png)

![T12: PagoSeguro con la revisión pendiente](../evidencias/ADRI_T12_revision_vencida.png)

![T12: una vulnerabilidad de HostingSur con dos activos afectados](../evidencias/ADRI_T12_proveedores.png)

![T12: el ANALYST recibe 403 al intentar editar HostingSur](../evidencias/ADRI_T12_403.png)

**T11.** Estimo que me llevó entre 1 y 2 horas. Es una estimación porque no apunté el tiempo.

## 6. UI/UX
El cliente web envía el usuario y la contraseña a `POST /api/auth/login`. En las capturas se ve el formulario, el aviso tras recibir un `401` y la sesión iniciada como ANALYST tras recibir un `200`.

![Web: formulario de inicio de sesión](../evidencias/WEB_01_login.png)

![Web: aviso con contraseña incorrecta, HTTP 401](../evidencias/WEB_02_login_invalido.png)

![Web: sesión iniciada con el rol ANALYST, HTTP 200](../evidencias/WEB_03_sesion.png)

También compilamos la app Android con Gradle y entramos como ANALYST en un emulador con API 37. La conexión directa a `10.0.2.2` falló en esta máquina. Para la prueba usamos `adb reverse`, que lleva el puerto 8080 del emulador al backend local. Android mostró el rol y confirmó el token con `GET /api/auth/me`. Los pasos están en el [README de Android](../../android-app/README.md).

![Android: formulario de login en el emulador](../evidencias/ANDROID_01_login.png)

![Android: sesión ANALYST con token verificado por la API](../evidencias/ANDROID_02_sesion.png)

Los bocetos de Android muestran cómo se pasa del login a la lista, los filtros, el detalle y el cambio de estado. La carpeta `docs/ui/` incluye la correspondencia con los endpoints y las exportaciones. [Figma en modo lectura](https://www.figma.com/design/llNnqtgbAJ59zK6OqMKOdu/VulnFollowUp-wireframes).

![Wireframes móviles](../ui/wireframes_moviles.png)

## 7. Estado de los módulos transversales
| Módulo | Estado real hoy | Qué falta |
| --- | --- | --- |
| IPE | En `docs/ipe/`: Lean Canvas, DAFO con tres competidores (precios consultados el 11/12/2026), presupuesto con horas y tarifa (también en `budget.xlsx`), forma jurídica y plan de trabajo | Las actas de reunión (no se pueden generar a posteriori), los enlaces de `portfolios.md` y confirmar las hipótesis del presupuesto (horas estimadas y tarifa) |
| SGE | BPMN del proceso de proveedores, reglas de negocio y regla de riesgo en `docs/sge/` | Revisión por Pablo y validación del criterio de riesgo |
| Digitalización | Diagrama de flujo de datos y avance del informe en `docs/digitalizacion/` | Revisar y completar el análisis con datos reales |
| Sostenibilidad | Informe, decálogo y plan de medición en `docs/sostenibilidad/` | Ejecutar las mediciones del plan y anotar los datos observados |
| Inglés | README técnico en inglés, glosario, resumen ejecutivo y guion del vídeo en `docs/english/` | Revisar el guion y grabar el vídeo para la fase final |

## 8. Declaración de uso de IA
Cada integrante indica qué hizo con ayuda de IA y qué comprobó personalmente.

**Alex.** He usado Claude (Anthropic) como asistente en: la implementación y las pruebas de concurrencia de T10 (`@Version`, manejador del 409 y `ConcurrencyControllerTests`); la configuración de credenciales externas y HTTPS local; la integración de HTTPS en la colección Postman de Pablo; la especificación de casos de uso y los diagramas; el README y la documentación inicial de los módulos transversales. Integré en mi rama los cambios de Adri y Pablo y corregí un fallo de un test existente tras esa integración. La suite completa la ejecuté yo en mi equipo (`.\mvnw.cmd test`, 43 de 43 correctos). Los commits llevan a Claude como coautor. Los resultados de tests y los commits de esta memoria son de mis ejecuciones en mi equipo, y me preparo para explicar en la defensa lo que hace el control de concurrencia de T10 (`@Version`, el 409 y por qué el segundo usuario no pisa el cambio del primero).

**Adri.** Usé ChatGPT y Codex como apoyo para preparar el inglés del README, el glosario y el resumen ejecutivo. También los usé para implementar y documentar el informe CSV de la T11, incorporar el login web y preparar esta revisión de la memoria. Con ayuda de Codex comprobamos el login y ejecutamos Newman en mi equipo sobre una base de pruebas. Las demos de T09 y T10 y la revisión de T12 las ejecuté yo siguiendo los pasos que preparamos.

**Pablo.** He usado Claude (Anthropic) para orientarme y para entender todo con mayor facilidad. También me ayudó con scripts para probar la app, con la redacción de mis apartados y con las primeras versiones del código y las pruebas. Las pruebas, revisiones y demos de esta entrega las ejecuté yo. El esqueleto de Android (T15) lo abrí y probé yo en Android Studio (compila y el login funciona). La colección completa de Postman la ejecutaron Alex y Adri, no yo.

## Anexo. Resultado de cada petición de Newman

Las imágenes de este anexo se han generado con los nombres de las peticiones y los códigos HTTP del informe real de Newman. Incluyen las 71 peticiones, también las que esperaban rechazos como 400, 401, 403, 404 o 409. Son extractos del informe de ejecución.

![Newman: acceso y roles](../evidencias/NEWMAN_HITO_01.png)

![Newman: activos](../evidencias/NEWMAN_HITO_02.png)

![Newman: vulnerabilidades, CVSS y filtros](../evidencias/NEWMAN_HITO_03.png)

![Newman: remediación, evidencia y auditoría](../evidencias/NEWMAN_HITO_04.png)

![Newman: importación con rollback](../evidencias/NEWMAN_HITO_05.png)

![Newman: proveedores](../evidencias/NEWMAN_HITO_06.png)

![Newman: informes en segundo plano](../evidencias/NEWMAN_HITO_07.png)
