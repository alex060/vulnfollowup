# Bilingual technical glossary (EN-ES) - DRAFT

| # | English | Español | Definition (EN) |
|---|---------|---------|-----------------|
| 1 | Vulnerability | Vulnerabilidad | A weakness in an asset that an attacker could exploit. |
| 2 | Asset | Activo | Any system, service, application or device the organisation needs to protect. |
| 3 | ICT third-party provider | Proveedor TIC | An external company that supplies technology services to a financial entity. |
| 4 | CVSS (Common Vulnerability Scoring System) | Sistema de puntuación de vulnerabilidades | A standard that rates severity from 0.0 to 10.0 using a vector of metrics. |
| 5 | CVSS vector | Vector CVSS | A text string such as `CVSS:3.1/AV:N/AC:L/...` that encodes the metrics used for the score. |
| 6 | Base score | Puntuación base | The score computed only from the intrinsic characteristics of a vulnerability. |
| 7 | Severity | Severidad | The qualitative band of a score: none, low, medium, high or critical. |
| 8 | Remediation | Remediación | The work done to fix or mitigate a vulnerability. |
| 9 | Remediation workflow | Flujo de remediación | The ordered states a vulnerability goes through: open, pending, resolved, closed. |
| 10 | Audit trail | Rastro de auditoría | A chronological record of who changed what and when. |
| 11 | REST API | API REST | An HTTP interface where resources are identified by URLs and handled with GET, POST, PATCH... |
| 12 | Endpoint | Punto de acceso | A URL of the API that performs one operation. |
| 13 | Authentication | Autenticación | Proving who you are, e.g. with user and password. |
| 14 | Authorization | Autorización | Deciding what an authenticated user is allowed to do. |
| 15 | Role-based access control (RBAC) | Control de acceso por roles | Permissions are granted to roles (admin, analyst, viewer), not to individual users. |
| 16 | JSON Web Token (JWT) | Token web JSON | A signed token the client sends in each request to prove its identity. |
| 17 | Password hashing | Cifrado hash de contraseñas | One-way transformation (here BCrypt) so real passwords are never stored. |
| 18 | HTTPS / TLS | HTTPS / TLS | HTTP over an encrypted channel. |
| 19 | Self-signed certificate | Certificado autofirmado | A certificate signed by its own key, only valid for local development. |
| 20 | Keystore | Almacén de claves | A file that holds the private key and certificate used by the server. |
| 21 | Transaction | Transacción | A group of database operations that all succeed or all fail. |
| 22 | Rollback | Reversión | Undoing every change of a transaction after an error. |
| 23 | Race condition | Condición de carrera | A bug that appears when two threads or users change the same data at the same time. |
| 24 | Optimistic locking | Bloqueo optimista | Each record has a version number; a change based on an old version is rejected. |
| 25 | Conflict (HTTP 409) | Conflicto (HTTP 409) | The status returned when the request clashes with the current state of the resource. |
| 26 | Thread pool / ExecutorService | Grupo de hilos | Java mechanism that runs tasks in background threads. |
| 27 | Asynchronous job | Tarea asíncrona | Work that runs in the background while the API answers immediately (HTTP 202). |
| 28 | Batch import | Importación por lotes | Loading many records from one file in a single operation. |
| 29 | Schema | Esquema | The structure of the database: tables, columns, keys and constraints. |
| 30 | Seed data | Datos iniciales | Sample records loaded to start working or testing. |
| 31 | Foreign key | Clave foránea | A column that points to the primary key of another table. |
| 32 | Many-to-many relationship | Relación muchos a muchos | Each row on one side can relate to many on the other and vice versa (vulnerabilities and assets). |
| 33 | Digital operational resilience | Resiliencia operativa digital | The ability to withstand and recover from ICT disruptions; the aim of DORA. |
| 34 | DORA | DORA (Reglamento UE 2022/2554) | EU regulation on digital operational resilience for the financial sector. |
| 35 | Wireframe | Boceto de pantalla | A simple drawing of a screen showing layout, without final design. |
| 36 | Test collection | Colección de pruebas | A set of saved API requests with automatic checks (Postman). |

> TODO (Alex, lleva inglés escrito): revisar las definiciones con tus propias palabras; Adri revisa y Pablo defiende.
