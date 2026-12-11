# Pendientes para cerrar el hito 60-70 % (T01-T12) - viernes 11/12/2026, 23:59

El hito cubre T01 a T12 (12 de 18 tareas = 67 %). T13-T18 son de la entrega final; de los clientes solo se pide un esqueleto con conexión y login.
Marcad con `[x]` lo que hagáis. Una revisión o demo solo cuenta si la hace la persona indicada, ejecutando ella misma.

## Para los tres, ya
- [x] `git pull` y copiar `.env.example` a `.env` (rellenar `DB_PASSWORD`, `JWT_SECRET` de 32+ caracteres y `SSL_KEYSTORE_PASSWORD`).
- [x] Generar el certificado: `cd backend` y `.\scripts\generate-cert.ps1`.
- [x] `.\mvnw.cmd test` en verde (deben salir 43 tests: los 37 anteriores + 6 de proveedores de Pablo).
- [x] Arrancar el backend y abrir `https://localhost:8443/api/health`.
- [ ] Pasar la colección Postman (`backend/tests/README.md`) con el backend arrancado y guardar una captura del resultado para la memoria.

## Pablo
- [x] **Revisar T10** (Alex): ejecutar `ConcurrencyControllerTests`, leer `FICHA_T10_Alex.md` y aportar una prueba, corrección o mejora propia; anotarlo en la ficha.
- [x] **Revisar T08** (Adri): importar el lote inválido y luego el de 20 válidos (carpeta 05 de Postman).
- [ ] **Revisar T02, T04, T14 y T16** cuando toque (T14 y T16 son de la entrega final).
- [x] **T12 (suya, ya subida a `main`)** (ejecutadas las 6 pruebas a las 18:42; ensayar la explicación de la regla de riesgo): ejecutar `ProviderControllerTests` (6 pruebas), leer `FICHA_T12_Pablo.md` y `docs/sge/provider_business_rules.md` y poder explicar la regla de riesgo y las preguntas de la ficha. Si usó Claude para escribirla, tiene que decirlo en su declaración de IA.
- [x] **T09:** anotar su tiempo real y quitar el "pendiente de ejecutar" (la suite completa ya pasó).
- [ ] **Demostrar** T05 (activos), T11 (informe en segundo plano), T07 y T13. Hecho: T05 (19:37) y T11 (19:35, sin el caso de fallo). T07: la demo está escrita pero falta que ejecutes tú `CvssValidatorTests`. T13 es de la entrega final.
- [x] **T15 (esqueleto Android, ya subido a `main`)** (probado por Pablo el 11/12: compila y el login funciona): abrir `android-app/` en Android Studio, sincronizar Gradle y comprobar que compila y que el login funciona (ver `android-app/README.md`).
- [ ] **Memoria común** (coordina): `MEMORIA_HITO.md` y su PDF `Memoria_DAM2_VulnFollowUp.pdf` actualizados el 11/12 (T15, IPE y declaración de IA de Pablo). Falta confirmar la declaración de IA de Adri y volver a exportar el PDF si alguien cambia la memoria.
- [ ] **IPE:** Lean Canvas, DAFO con competencia, presupuesto (`budget_borrador.md` y `budget.xlsx`), forma jurídica y plan ya rellenados el 11/12. Faltan: las actas de reunión (se escriben el día de la reunión, hay plantilla), los enlaces personales de `portfolios.md` y confirmar las hipótesis del presupuesto (horas estimadas y tarifa).

## Adri
- [x] **Prueba de T10 por Adri:** ejecutó los dos tests de concurrencia sin fallos y comprobó el 409 por versión antigua en Postman. Capturas `ADRI_T10_concurrencia.png` y `ADRI_T10_version_antigua.png`.
- [x] **Demo de T09 por Adri:** recorrió los estados en Postman y comprobó el historial y la evidencia en comentarios. Capturas `ADRI_T09_remediacion.png` y `ADRI_T09_comentarios.png`.
- [x] **Revisión de T12 por Adri:** comprobó los tres informes de proveedor y el rechazo 403 al editar como ANALYST. Capturas `ADRI_T12_*.png`.
- [ ] **Revisar T01, T06, T07, T13 y T18** cuando toque.
- [ ] **Demostrar T03, T04, T15 y T16** cuando toque.
- [ ] **T11 (suya):** hacer que Alex la revise, anotar el tiempo real y explicar por qué hay un solo hilo y una cola de 8.
- [ ] **Docker:** probar `docker compose up --build -d` con el `.env` nuevo; si funciona, commitear `docker-compose.yml`, los `Dockerfile` y `nginx.conf` (están sin subir).
- [ ] **Sostenibilidad y mediciones:** hacer las mediciones reales de `docs/sostenibilidad/optimizations_benchmark.md`; no inventar cifras.
- [ ] **Inglés oral:** ensayar y grabar el vídeo con `docs/english/video_script.md`.

## Alex
- [ ] Ejecutar los pasos "Para los tres" y avisar si algo falla.
- [ ] Anotar el tiempo real de T10 en `FICHA_T10_Alex.md`.
- [ ] **Revisar T09 y T11**; **demostrar T08 y T02**.
- [ ] **Figma:** los wireframes ya están exportados en `docs/ui/` (6 pantallas). Solo falta importar `wireframes_moviles.svg` en Figma (arrastrar al lienzo), ponerlo en público de solo lectura y pegar el enlace en `README.md` (sección UI/UX). 5 minutos.
- [ ] Revisar y completar el inglés (`docs/english/`) y digitalización (`docs/digitalizacion/`).
- [ ] Declaración de IA propia en la memoria: qué usaste (Claude para T10, Postman, HTTPS, casos de uso, borradores) y qué entiendes y sabes explicar.

## Commits (el enunciado no admite un único commit final)
Cada uno commitea lo suyo con su usuario de git. Propuesta para lo de hoy:
1. `feat: concurrencia optimista y pruebas de colisión (T10)` - `GlobalExceptionHandler.java`, `RemediationService.java`, `ConcurrencyControllerTests.java`, `docs/api/README.md`, `FICHA_T10_Alex.md`, tablero.
2. `chore: credenciales fuera del repo y HTTPS local` - `.env.example`, `.gitignore`, `application.properties`, `backend/scripts/`, `vite.config.ts`, borrado de `application.properties.example`.
3. `test: coleccion Postman y entorno` - `backend/tests/`.
4. `feat: proveedores, regla de riesgo e informe (T12)` - controlador, servicio, DTOs, repositorio, `ProviderControllerTests`, `FICHA_T12_Pablo.md`, `docs/sge/`.
5. `docs: casos de uso, README, memoria y borradores` - `docs/`, `README.md`.
6. `feat(android): esqueleto de login` - `android-app/` (con los cambios de formato de línea no os preocupéis: `git diff --ignore-cr-at-eol`).

**No subir:** los ficheros `.java`/`.class` sueltos de la raíz, `base_a036`, `static.crs`, `Status.cro`, `test_pkhex.ps1`, `.env`, `backend/certs/`, `target/`, `node_modules/`.

## El zip (uno por persona)
- Nombre: `DAM2_vulnfollowup_vdic_nombreapellido1_nombreapellido2_nombreapellido2.zip` (tal cual lo pone el enunciado).
- Contenido: el repositorio limpio + el PDF de la memoria. Sin `target/`, `node_modules/`, `.env`, `certs/` ni los ficheros ajenos del proyecto de la raíz.
- Mejor generarlo desde un clon limpio: `git clone` a otra carpeta y comprimir esa carpeta (así no se cuela nada).
