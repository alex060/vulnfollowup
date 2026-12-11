# VulnFollowUp technical glossary · Glosario técnico

Términos que usamos en VulnFollowUp hasta el apartado 12 de la [guía del proyecto](../GUIA_REALIZACION_VULNFOLLOWUP.md).

| English term | Traducción | Qué significa en VulnFollowUp |
| --- | --- | --- |
| Vulnerability | Vulnerabilidad | Fallo de seguridad que registramos para hacer un seguimiento hasta que se corrige. |
| Asset | Activo | Sistema que queremos proteger, como un servidor o un servicio web. Una vulnerabilidad puede afectar a varios activos. |
| Severity | Gravedad | Nivel que indica lo grave que es una vulnerabilidad, por ejemplo, alta o crítica. |
| CVSS (Common Vulnerability Scoring System) | Sistema común de puntuación de vulnerabilidades | Método que usamos para valorar la gravedad de una vulnerabilidad. En el proyecto usamos la versión 3.1. |
| Base score | Puntuación base | Número del 0 al 10 que resume la gravedad según las características de la vulnerabilidad. |
| CVSS vector | Vector CVSS | Cadena de texto que recoge los valores usados para calcular la puntuación. |
| Remediation | Corrección de una vulnerabilidad | Trabajo que se hace para solucionar el problema de seguridad. |
| Status | Estado | Indica en qué punto está una vulnerabilidad. Puede estar abierta, pendiente de corrección, resuelta o cerrada. |
| Assignee | Persona responsable | Persona a cargo de la corrección. |
| Target date | Fecha objetivo | Fecha prevista para tener lista la corrección. |
| Evidence | Evidencia | Prueba del trabajo realizado, como una referencia a un cambio en el código. |
| Audit trail | Historial de cambios | Registro que muestra qué cambió, quién lo cambió y cuándo. |
| Authentication | Autenticación | Comprobación de la identidad del usuario al iniciar sesión. |
| Authorization | Autorización | Comprobación de si el usuario tiene permiso para realizar una acción. |
| Role | Rol | Perfil que determina los permisos de una cuenta. Los nuestros son `ADMIN`, `ANALYST` y `VIEWER`. |
| Credentials | Credenciales | Datos que se usan para iniciar sesión. En nuestro caso, el nombre de usuario y la contraseña. |
| Token | Token de acceso | Cadena que devuelve la API al iniciar sesión. Se envía en las peticiones que requieren autenticación. |
| REST API | API REST | Permite consultar y modificar los datos del proyecto mediante peticiones HTTP. |
| Endpoint | Ruta de la API | Punto de acceso para una operación concreta. Por ejemplo, `GET /api/vulnerabilities` devuelve la lista de vulnerabilidades. |
| Filter | Filtro | Condición que sirve para mostrar solo los registros que nos interesan, como los de estado abierto. |
| Database | Base de datos | Lugar donde guardamos los usuarios, activos, vulnerabilidades y otros datos del proyecto. Usamos PostgreSQL. |
| Database schema | Esquema de la base de datos | Define qué tablas hay, qué guarda cada una y cómo se relacionan. |
| Seed data | Datos iniciales de prueba | Cuentas y registros de ejemplo que cargamos para probar el proyecto. |
| JSON | Formato JSON | Formato de texto que usamos para enviar datos a la API y preparar archivos de importación. |
| Batch import | Importación por lotes | Carga de varios registros a la vez desde un archivo. |
| Validation | Validación | Comprobación de que los datos cumplen las reglas antes de guardarlos. Por ejemplo, que la puntuación coincida con el vector CVSS. |
| Transaction | Transacción | Grupo de operaciones de base de datos que deben guardarse juntas. |
| Rollback | Reversión de una transacción | Deshace los cambios de una transacción. Si falla la importación, evita que se guarde solo una parte del archivo. |
| Version number | Número de versión | Número asociado a una vulnerabilidad que nos permite comprobar si ha cambiado desde que la consultamos. |
| Update conflict | Conflicto de actualización | Ocurre cuando alguien intenta guardar un cambio usando una versión antigua del registro. La API devuelve un error `409`. |
| Background job | Trabajo en segundo plano | Tarea que sigue en marcha mientras la API atiende otras peticiones, como generar un informe. |
| External process | Proceso externo | Programa separado que arranca el backend. En nuestro caso, escribe el CSV. |
| Exit code | Código de salida | Número que devuelve un programa al terminar. El backend lo consulta para saber si el proceso del informe ha fallado. |
| Timeout | Tiempo de espera máximo | Límite de tiempo que puede tardar una operación antes de que se dé por fallida. |
| CSV report | Informe en CSV | Archivo de texto con filas y columnas que recoge las vulnerabilidades pendientes y se puede abrir en una hoja de cálculo. |
