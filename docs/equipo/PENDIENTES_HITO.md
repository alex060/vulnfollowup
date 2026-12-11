# Pendientes para cerrar el hito 60-70 % (T01-T12) - viernes 11/12/2026, 23:59

El hito cubre T01 a T12 (12 de 18 tareas = 67 %). T13-T18 son de la entrega final; de los clientes solo se pide un esqueleto con conexión y login.
Marcad con `[x]` lo que hagáis. Una revisión o demo solo cuenta si la hace la persona indicada, ejecutando ella misma.

## Para los tres, ya
- [ ] `git pull` y copiar `.env.example` a `.env` (rellenar `DB_PASSWORD`, `JWT_SECRET` de 32+ caracteres y `SSL_KEYSTORE_PASSWORD`).
- [ ] Generar el certificado: `cd backend` y `.\scripts\generate-cert.ps1`.
- [ ] `.\mvnw.cmd test` en verde (deben salir 43 tests: los 37 anteriores + 6 de proveedores de Pablo).
- [ ] Arrancar el backend y abrir `https://localhost:8443/api/health`.
- [ ] Pasar la colección Postman (`backend/tests/README.md`) con el backend arrancado y guardar una captura del resultado para la memoria.

## Pablo
- [ ] **Revisar T10** (Alex): ejecutar `ConcurrencyControllerTests`, leer `FICHA_T10_Alex.md` y aportar una prueba, corrección o mejora propia; anotarlo en la ficha.
- [ ] **Revisar T08** (Adri): importar el lote inválido y luego el de 20 válidos (carpeta 05 de Postman).
- [ ] **Revisar T02, T04, T14 y T16** cuando toque (T14 y T16 son de la entrega final).
- [ ] **T12 (suya, ya subida a `main`):** ejecutar `ProviderControllerTests` (6 pruebas), leer `FICHA_T12_Pablo.md` y `docs/sge/provider_business_rules.md` y poder explicar la regla de riesgo y las preguntas de la ficha. Si usó Claude para escribirla, tiene que decirlo en su declaración de IA.
- [ ] **T09:** anotar su tiempo real y quitar el "pendiente de ejecutar" (la suite completa ya pasó).
- [ ] **Demostrar** T05 (activos), T11 (informe en segundo plano), T07 y T13 (esta última es de la entrega final).
- [ ] **T15 (esqueleto Android, ya subido a `main`):** abrir `android-app/` en Android Studio, sincronizar Gradle y comprobar que compila y que el login funciona (ver `android-app/README.md`).
- [ ] **Memoria común** (coordina): ya hay un PDF borrador con diagramas (`docs/memoria/Memoria_DAM2_vulnfollowup_BORRADOR.pdf`). Completar los huecos [COMPLETAR] de `MEMORIA_BORRADOR.md`, volver a exportar y recoger las declaraciones de IA de Adri y Pablo.
- [ ] **IPE:** revisar `docs/ipe/` (Lean Canvas, DAFO, presupuesto, plan) y rellenar los huecos [COMPLETAR]; escribir las actas y el `portfolios.md` (no se pueden generar a posteriori).

## Adri
- [ ] **Demostrar T10** (Alex): arrancar el backend y explicar sin ayuda por qué el segundo cambio recibe 409 y qué queda (o no) en estado, comentario y auditoría.
- [ ] **Demostrar T09** (Pablo): recorrido ABIERTA, PENDIENTE, RESUELTA, CERRADA; dónde aparece la evidencia y quién hizo cada cambio.
- [ ] **Revisar T12** (Pablo): probar un proveedor sin activos, otro con revisión vencida y una vulnerabilidad compartida por dos activos; intentar editar como ANALYST (debe dar 403).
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
