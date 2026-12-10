# T11 · Informe CSV en segundo plano

- Responsable: Adri. Revisa Alex y demuestra Pablo.
- Estado: implementada y probada en local. Revisión y demo pendientes.

## Qué hace

Cuando un administrador pide un informe, guardamos un trabajo en la tabla `jobs` con el estado `PENDING`. La API responde con un ID y ya se puede consultar el estado. He usado un `ExecutorService` con un hilo y una cola de hasta ocho trabajos en espera.

El hilo pone el trabajo en `RUNNING` y consulta las vulnerabilidades abiertas o pendientes de remediación. Agrupa los activos y proveedores para que una vulnerabilidad salga una sola vez. Después prepara los datos y usa `ProcessBuilder` para arrancar `CsvWriter.java` en otra JVM. Ese programa escribe el CSV en UTF-8 y trata las comillas y las celdas que Excel podría interpretar como fórmulas.

El backend espera hasta 30 segundos, comprueba el código de salida y que haya un archivo con contenido. Si sale bien, guarda el número de filas y pasa a `COMPLETED`. Si falla, pasa a `FAILED` y deja un mensaje en el trabajo. Solo el ADMIN que lo pidió puede consultar su estado y descargar su archivo.

## Cómo hacer la demo

1. Arrancar el backend con PostgreSQL y entrar como ADMIN para obtener el token JWT.
2. Lanzar `POST /api/reports` con el token. Apuntar el ID que aparece en la respuesta `202`.
3. Consultar `GET /api/jobs/{id}` hasta ver `COMPLETED`. Abrir `GET /api/reports/{id}/download` con el mismo token y revisar el CSV.
4. Probar esas dos lecturas con un VIEWER. Deben devolver `403`.
5. Para simular un fallo, arrancar el backend de prueba con `APP_REPORTS_JAVA_EXECUTABLE=java-inexistente-t11.exe`. Pedir otro informe y comprobar que el estado es `FAILED` y la descarga devuelve `409`. Quitar esa propiedad al terminar.

En local pasaron las 35 pruebas de Maven. Con PostgreSQL, el recorrido normal generó 6 filas sin IDs repetidos y la descarga devolvió `200`. El VIEWER recibió `403` tanto al consultar como al descargar. Con el ejecutable inexistente, el trabajo falló de forma controlada y la descarga devolvió `409`.

## Límites

Para ejecutar el generador hace falta un JDK. Los archivos se guardan por defecto en `target/reports` desde el directorio de arranque. Se puede cambiar con `APP_REPORTS_DIRECTORY`. Si se borra esa carpeta, se pierde el CSV aunque en la base de datos figure como completado.

Si se corta el backend de golpe, un trabajo puede quedar en `PENDING` o `RUNNING`. La cola vive en memoria y se puede pedir otro informe al arrancar.

La implementación y la documentación inicial se prepararon con ayuda de Codex. La explicación y la demo del equipo quedan pendientes.
