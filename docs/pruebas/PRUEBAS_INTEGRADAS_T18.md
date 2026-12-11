# Plan de pruebas integradas (T18)

Formato de la guía (sección 15): objetivo, datos de partida, pasos, resultado esperado, **resultado observado** y archivo de evidencia. La columna "Observado" y la evidencia se rellenan al ejecutar cada prueba; no se marca nada como superado sin haberlo ejecutado.

Datos de partida comunes: base creada con `database/schema.sql` + `database/seed_data.sql`; usuarios `admin / Admin123!`, `analyst / Analyst123!`, `viewer / Viewer123!`; backend en `http://localhost:8080`.

| Id | Objetivo | Pasos | Resultado esperado | Cobertura automática | Observado | Evidencia |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| P01 | Arranque limpio | Clonar el repo en una carpeta nueva, seguir el README, arrancar el backend | Se construye y arranca sin archivos privados; `GET /api/health` = 200 | Postman 00 | _pendiente_ | |
| P02 | Login y rol | Entrar con los 3 usuarios, con contraseña mala y sin token; intentar escribir como VIEWER | 200 con token y rol; 401 si falla; VIEWER recibe 403 al escribir | Postman 01 y 02 | _pendiente_ | |
| P03 | Activos | Crear, editar y desactivar un activo; repetir uno existente | 201 / 200; duplicado 409; el cambio persiste en BD | Postman 02, `AssetControllerTests` | _pendiente_ | |
| P04 | Relaciones | Crear una vulnerabilidad con 2 activos | Ambos vínculos existen, sin duplicados | Postman 03 | _pendiente_ | |
| P05 | CVSS | Valoraciones correctas e incorrectas (score fuera de rango, versión 4.0 con vector 3.1, severidad incoherente) | Solo se guarda una valoración coherente; el resto 400 | Postman 03, `CvssValidatorTests` | _pendiente_ | |
| P06 | Importación válida | Importar 20 vulnerabilidades | 201 con `importedCount = 20`; todas existen | Postman 05 | _pendiente_ | |
| P07 | Validación y rollback | Importar un lote cuyo 2.º registro es inválido | 400 con "Registro 2"; el 1.º registro **no** queda guardado | Postman 05 | _pendiente_ | |
| P08 | Filtros | Combinar severidad + estado + activo | Solo aparecen las coincidencias | Postman 03 | _pendiente_ | |
| P09 | Remediación | Recorrer ABIERTA → PENDIENTE → RESUELTA → CERRADA; saltar un paso | Se aplica la regla; evidencia y auditoría guardadas; el salto da 400 | Postman 04, `RemediationControllerTests` | _pendiente_ | |
| P10 | Concurrencia | Dos cambios con la misma versión | El segundo recibe 409 y se recupera releyendo la versión (sin pérdida silenciosa) | Postman 04 (409), `ConcurrencyControllerTests` (T10, Alex) | _pendiente_ | |
| P11 | Proceso | Lanzar el informe como ADMIN, consultar el trabajo, descargar el CSV; provocar un fallo controlado | 202; trabajo COMPLETED y CSV válido, o FAILED con mensaje | Postman 07 | _pendiente_ | |
| P12 | Proveedores | Ver regla, revisión y activos compartidos; intentar editar como ANALYST | Totales sin duplicar; ANALYST 403 | Postman 06, `ProviderControllerTests` | _pendiente_ | |
| P13 | Web y móvil | Cambiar un estado en la web y refrescar en Android | La información coincide | — (clientes T13-T15 sin terminar) | no ejecutable aún | |
| P14 | Caché | Consultar en Android, desconectar, volver a abrir | Datos locales con aviso de antigüedad | — (T16) | no ejecutable aún | |
| P15 | Accesibilidad | Teclado, errores, contraste y gráficos | Recorrido utilizable y correcciones documentadas | — (T13-T14) | no ejecutable aún | |
| P16 | Distribución | Empaquetar la SPA y el APK; otra persona los ejecuta | Funcionan siguiendo solo las instrucciones | — (T17) | no ejecutable aún | |

## Cómo anotar el resultado

Al ejecutar cada prueba: escribir en "Observado" lo que pasó realmente (por ejemplo "`importedCount = 20`, IDs VFU-3xxxxx") y guardar la evidencia (captura del Runner de Postman, salida de Newman) en `docs/pruebas/evidencias/Pxx.png` indicando el nombre del archivo en la última columna. Si una prueba falla, se anota el fallo y la corrección, no se borra.
