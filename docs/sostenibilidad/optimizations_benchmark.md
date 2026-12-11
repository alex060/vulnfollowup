# Optimizaciones medibles - PLAN (sin resultados todavía)

> Importante: aquí **no hay números inventados**. Hay que ejecutar las mediciones, apuntar los datos reales y poner la fecha, la máquina y la versión.

## Cómo medir (repetible)
- Entorno: PostgreSQL local con `database/seed_data.sql` + el lote de 20 vulnerabilidades de `data/vulnerabilities_seed.json` (importable con Postman). Para volumen, repetir el import con ids distintos.
- Herramienta: Newman o Postman Runner (con `--insecure`) o `curl -w "%{time_total} %{size_download}\n"`.
- Repetir 10 veces cada caso y apuntar la mediana. Anotar: tiempo, bytes descargados.

## Optimización 1 - Filtrar en servidor en vez de en cliente
- Antes: `GET /api/vulnerabilities` sin filtros y filtrar en la web.
- Después: `GET /api/vulnerabilities?severidad=CRITICA&estado=ABIERTA`.
- Resultado: **[COMPLETAR: bytes y tiempo, antes y después]**.

## Optimización 2 - Compresión de respuestas (si la activáis)
- Activar `server.compression.enabled=true` en `application.properties`.
- Medir `GET /api/vulnerabilities` con y sin `Accept-Encoding: gzip`.
- Resultado: **[COMPLETAR]**.

## Optimización 3 (opcional) - Informe en segundo plano
- Comparar el tiempo de respuesta de `POST /api/reports` (202 inmediato) con el tiempo total hasta `COMPLETED`.
- Resultado: **[COMPLETAR]**.
