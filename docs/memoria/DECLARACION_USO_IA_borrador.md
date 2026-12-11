# Declaración de uso de IA (Pablo)

> Cada miembro del equipo declara lo que le corresponde. Esta es la de Pablo, con lo que se hizo y se comprobó de verdad.

## Herramienta

Claude (Anthropic), usado como asistente de programación y redacción.

## Para qué la he usado

La he usado para **orientarme y para entender todo con mayor facilidad**: saber qué me tocaba en cada tarea, entender qué hacen T05, T07, T08, T10 y T11 y preparar el entorno para probarlas (PostgreSQL, el `.env`, el certificado HTTPS y el arranque de la app). Para esto último Claude me preparó unos scripts locales que solo uso yo y que no se suben al repositorio. También me ayudó a redactar las partes de la memoria y de las fichas donde apunto lo que hice, y el borrador de la explicación de T07, que en su ficha figura como redactado con ayuda de Claude.

## Qué se hizo con ayuda de IA en las partes de Pablo

| Parte | Uso de la IA | Qué hizo Pablo |
| :--- | :--- | :--- |
| T12 Proveedores (`ProviderController`, `ProviderService`, DTOs, `ProviderControllerTests`, `docs/sge/`) | Borrador del código, de las pruebas y de la regla de riesgo | Ejecuté `ProviderControllerTests` (6 de 6 en verde) y corregí en la ficha que son 6 pruebas y no 5. |
| T15 Android (login) | Borrador del cliente HTTP y de la pantalla de login | Lo abrí en Android Studio el 11/12/2026: compila y el login funciona (sin captura). |
| T18 Pruebas (colección Postman y plan P01-P16) | Generación de la colección a partir de los endpoints reales | No he ejecutado yo la colección completa de Postman; la ejecutó Adri. |
| Memoria (casos de uso y diagramas T03, T06, T09, T12) | Redacción y diagramas Mermaid a partir del código del repositorio | Las evidencias de ejecución de mi parte (capturas, horas y resultados) son de mis ejecuciones. |
| IPE (presupuesto, DAFO, forma jurídica, portfolio) y actualización de fichas, tablero y plan de pruebas | Redacción, búsqueda de los precios de la competencia y cálculo del presupuesto | Las horas salen de las fichas; las horas estimadas y la tarifa son hipótesis que tengo que confirmar; las actas no se han generado |
| Revisiones y demos de otras tareas (T05, T07, T08, T10, T11) | Preparación de scripts de `curl`, borrador de la explicación de T07 y ayuda para redactar mis aportaciones en las fichas | Hice yo las ejecuciones y las capturas, tal como se indica más abajo. |

## Qué se comprobó

Todo lo siguiente lo ejecuté yo en mi equipo el 11/12/2026 y las capturas están en `docs/evidencias/`:

- `.\mvnw.cmd test` completo: 43 pruebas, 0 fallos (18:41).
- `ProviderControllerTests` (T12): 6 de 6 (18:42).
- `ConcurrencyControllerTests` (T10, revisión): 2 de 2 (18:44). Después comenté `@Version` para ver qué pasaba: las dos pruebas fallaron en el `setUp` con `NULL not allowed for column "version"`. Lo restauré y volvió a verde.
- Creé la base de datos `vulnfollowup_db` en mi PostgreSQL 18, arranqué la app con HTTPS y comprobé `/api/health` (19:26).
- T08 (revisión): importé el lote inválido (`400`, no se guarda nada) y luego el de 20 registros (`201`) (19:29).
- T05 (demo): creé, listé y desactivé un activo; probé el duplicado (`409`) y un VIEWER (`403`) (19:37).
- T11 (demo): pedí un informe como ADMIN, pasó a `COMPLETED` con 26 filas, descargué el CSV y un VIEWER recibió `403` (19:35).
- T15 (Android): abrí `android-app/` en Android Studio; compila y el login funciona (sin captura).

## Qué no he comprobado

- No he probado el caso de fallo de T11 (`FAILED` y `409` en la descarga).
- No he ejecutado los tests de T07 (`CvssValidatorTests`) por mi cuenta; la explicación de T07 es un borrador de Claude que he leído y adaptado.
- No he ejecutado yo la colección completa de Postman.

## Qué no se delegó

Ejecutar las pruebas y las demos, escribir mi contraseña de PostgreSQL, hacer las capturas y subir los cambios al repositorio con mis commits lo hice yo.
