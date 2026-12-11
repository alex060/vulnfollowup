# Wireframes de la app móvil (T15)

Exportación estática de respaldo (PNG) de las pantallas principales de la app Android. Resumen de las seis pantallas: `wireframes_resumen.png`.

| # | Pantalla | Archivo | Endpoint de la API |
| :-: | :--- | :--- | :--- |
| 1 | Iniciar sesión | `wireframe_01_login.png` | `POST /api/auth/login`, `GET /api/auth/me` |
| 2 | Lista de vulnerabilidades | `wireframe_02_lista.png` | `GET /api/vulnerabilities` |
| 3 | Filtros | `wireframe_03_filtros.png` | `GET /api/vulnerabilities?severidad=&estado=&assetId=` |
| 4 | Detalle (activos, CVSS, historial) | `wireframe_04_detalle.png` | `GET /api/vulnerabilities/{id}`, `/history`, `/comments` |
| 5 | Cambiar estado | `wireframe_05_cambiar_estado.png` | `PATCH /api/vulnerabilities/{id}/status` |
| 6 | Proveedores e informe de riesgo | `wireframe_06_proveedores.png` | `GET /api/providers`, `GET /api/providers/{id}/report` |

## Flujo de navegación

```mermaid
flowchart LR
    A[1 Login] -->|200 + token| B[2 Lista]
    A -->|401| A
    B -->|filtros| C[3 Filtros]
    C -->|aplicar| B
    B -->|tocar tarjeta| D[4 Detalle]
    D -->|ADMIN / ANALYST| E[5 Cambiar estado]
    E -->|200| D
    E -->|409 versión antigua| D
    B -->|pestaña Proveedores| F[6 Proveedores]
```

* VIEWER ve las pantallas 1 a 4 y 6 en solo lectura: no aparece el botón "Cambiar estado".
* La pantalla 5 envía `versionActual`; si otra persona cambió la vulnerabilidad antes, la API responde 409 y la app vuelve al detalle para refrescar.
* La pantalla 6 muestra "EN RIESGO" y "Revisión pendiente" tal como las calcula el informe (regla en `docs/sge/provider_business_rules.md`).

## Prototipo en Figma

Enlace público (solo lectura): _[pegar aquí el enlace de Figma]_. Estos PNG son la copia de respaldo para consultarlos sin conexión.


## Figma (wireframes de las pantallas móviles)

Boceto adicional de las pantallas móviles en `wireframes_moviles.svg` (editable), `wireframes_moviles.png` y `wireframes_moviles.pdf`, más una imagen por pantalla (`01_login.png` ... `06_activos.png`).

Para el enlace público de Figma: en Figma, *File > Place image* (o arrastrar el `.svg` al lienzo), *Share > Anyone with the link > Can view* y pegar el enlace en el README principal, sección *UI/UX Design & Prototypes*.
