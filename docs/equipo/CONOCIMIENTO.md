# Matriz de conocimiento de Alex, Adri y Pablo

Todas las casillas empiezan en **Pendiente**: esta tabla sirve para registrar comprensión comprobada, no para afirmar que ya conocéis el proyecto.

Niveles: **Entiendo** = lo explico con mis palabras; **Ejecuto** = lo arranco y pruebo sin instrucciones dictadas; **Defiendo** = además justifico la decisión, sus límites y qué pasa si falla. Si una prueba no se puede repetir, anotad la duda en vez de subir el nivel.

| Tema | Alex | Adri | Pablo |
| --- | --- | --- | --- |
| Arranque, configuración y versiones | Pendiente | Pendiente | Pendiente |
| Recorrido pantalla > API > base de datos | Pendiente | Pendiente | Pendiente |
| Tablas y relación N:M | Pendiente | Pendiente | Pendiente |
| Login, hash y permisos | Pendiente | Pendiente | Pendiente |
| API de activos y vulnerabilidades | Pendiente | Pendiente | Pendiente |
| CVSS, vector, puntuación y severidad | Pendiente | Pendiente | Pendiente |
| Importación, validación y rollback | Pendiente | Pendiente | Pendiente |
| Remediación, evidencias y auditoría | Pendiente | Pendiente | Pendiente |
| Concurrencia y conflicto de versión | Pendiente | Pendiente | Pendiente |
| Hilos, tareas y proceso externo | Pendiente | Pendiente | Pendiente |
| Proveedores, regla y conteo sin duplicados | Pendiente | Pendiente | Pendiente |
| Componentes web, filtros y dashboard | Pendiente | Pendiente | Pendiente |
| Accesibilidad y distribución web | Pendiente | Pendiente | Pendiente |
| Android, conexión, ViewModel y Room | Pendiente | Pendiente | Pendiente |
| Caché, datos antiguos y límites offline | Pendiente | Pendiente | Pendiente |
| Pruebas, APK y ejecución en otro equipo | Pendiente | Pendiente | Pendiente |
| Inglés y documentación del producto | Pendiente | Pendiente | Pendiente |
| Presupuesto y viabilidad | Pendiente | Pendiente | Pendiente |
| Digitalización y flujo de datos | Pendiente | Pendiente | Pendiente |
| Sostenibilidad y mediciones antes/después | Pendiente | Pendiente | Pendiente |
| Memoria, limitaciones y declaración de IA | Pendiente | Pendiente | Pendiente |

## Cómo actualizarla

1. Elegir un tema que haya construido otro compañero.
2. Explicar en unos 90 segundos para qué sirve y cómo conecta con el resto.
3. Localizar los archivos principales y ejecutar una comprobación normal y una de error.
4. Responder por qué se eligió esa solución y qué limitación tiene.
5. Registrar el nivel demostrado, la fecha, quién lo comprobó y la evidencia en el registro siguiente.

## Registro de comprobaciones

Todavía no hay comprobaciones registradas. Añadid filas cuando se realicen.

| Fecha | Persona y tema | Nivel demostrado | Compañero que comprobó | Evidencia o duda pendiente |
| --- | --- | --- | --- | --- |
| 2026-12-05 | Adri — Tablas y relación N:M (T03) | Ejecuto | Comprobado en local | Ejecutados `schema.sql`, `seed_data.sql` y `tests.sql` en PostgreSQL local (31 pruebas OK). |
| 2026-12-05 | Adri — Login, hash y permisos (T04) | Entiendo | Comprobado en local | Backend arrancado contra PostgreSQL real y tests de seguridad ejecutados (10/10 OK). |
| 2026-12-05 | Adri — API de activos (T05) | Ejecuto | Pendiente de Alex | Creado CRUD `/api/assets` y probados 3 tests en `AssetControllerTests.java` (3/3 OK). |
| 2026-12-09 | Adri — API de vulnerabilidades (T06) | Entiendo | Revisado en local | Revisada T06 de Pablo y ejecutados sus 7 tests en `VulnerabilityControllerTests` (7/7 OK). |
| 2026-12-09 | Adri — CVSS, vector y severidad (T07) | Entiendo | Revisado en local | Revisada T07 de Alex y ejecutados sus 4 tests en `CvssValidatorTests` (4/4 OK). |
| 2026-12-09 | Adri — Importación, validación y rollback (T08) | Ejecuto | Pendiente de Pablo | Creado `POST /api/imports/vulnerabilities`, JSONs en `data/` y 3 tests en `ImportControllerTests` (3/3 OK). |
| 2026-12-09 | Alex — API de activos (T05) | Ejecuto | Revisión de código y tests | Verificado flujo completo en `AssetController`/`AssetService` y ampliado `AssetControllerTests.java` con casos 400/403/404 (4/4 OK). |

## Ensayo individual final

Para comprobar «Hilos, tareas y proceso externo» queda pendiente que Pablo ejecute la demo de la [ficha T11](FICHA_T11_Adri.md) y explique qué hace el hilo, qué hace el proceso Java y dónde se ve el resultado si falla.

Cada uno responde por separado cinco preguntas mezcladas del apartado 19 de la guía. Al comparar, anotad dudas concretas: por ejemplo, «sé definir rollback pero no sé enseñar su prueba». Repetid esa prueba antes de marcar Defiendo.

El objetivo es que los tres puedan responder preguntas sobre todo el proyecto; no memorizar el mismo texto ni programar tres copias de cada función.
