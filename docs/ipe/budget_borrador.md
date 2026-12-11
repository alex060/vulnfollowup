# Presupuesto de VulnFollowUp

> Hoja de cálculo equivalente: [`budget.xlsx`](budget.xlsx) (con fórmulas). Las horas registradas salen de las fichas de `docs/equipo/`; las horas del proyecto completo y la tarifa son **hipótesis del equipo** que hay que confirmar. Precios consultados el 11/12/2026.

## 1. Horas realmente registradas hasta el hito (T01-T12)

Suma del campo «Tiempo real» de las fichas. No incluye T11 ni T15 (sin tiempo anotado), ni las revisiones y demos de Pablo.

| Persona | Tareas con tiempo anotado | Minutos | Horas |
|---|---|---:|---:|
| Alex | T01 (45), revisión T03 (25), T04 (60), revisión T05 (20), T07 (55), T10 (60, aprox.) | 265 | 4,42 |
| Adri | revisión T01 (20), T02 (60), T05 (60), T08 (50) | 190 | 3,17 |
| Pablo | T03 (90), T06 (70), T09 (60, aprox.), T12 (60, aprox.) | 280 | 4,67 |
| **Total** | | **735** | **12,25** |

## 2. Presupuesto del proyecto completo (hipótesis a confirmar)

| Concepto | Unidad | Cantidad | Precio unitario | Total |
|---|---|---:|---:|---:|
| Desarrollo backend (perfil desarrollador junior) | horas | 60 | 25 €/h | 1.500 € |
| Desarrollo web y Android | horas | 80 | 25 €/h | 2.000 € |
| Pruebas y documentación | horas | 40 | 25 €/h | 1.000 € |
| Alojamiento en la nube (servidor + base de datos) | meses | 12 | 7,25 € | 87 € |
| Certificado TLS público (en producción) | año | 1 | 0 € | 0 € |
| Licencias / herramientas | año | 1 | 0 € | 0 € |
| **Coste total del proyecto** | | | | **4.587 €** |
| **Precio de venta propuesto (suscripción)** | mes/organización | | 99 € | 1.188 €/año por organización |

Justificación de las cifras:
- **Tarifa de 25 €/h y horas del proyecto completo:** hipótesis del equipo para un perfil junior. Las horas registradas hasta el hito (12,25 h) solo cubren parte del trabajo; hay que sustituirlas por las reales al cerrar el proyecto.
- **Alojamiento:** servidor Hetzner Cloud CX23 (2 vCPU, 4 GB, 40 GB), 7,25 €/mes con IVA incluido en su web (hetzner.com/es, consultado el 11/12/2026). Hetzner ha cambiado precios varias veces en 2026; repetir la consulta antes de contratar.
- **Certificado TLS:** 0 € si se usa un certificado gratuito de una autoridad pública como Let's Encrypt (en desarrollo se usa uno autofirmado).
- **Licencias:** 0 €, porque todo el stack es de código abierto (PostgreSQL, Spring Boot, React, Android Studio).

Punto de equilibrio: 4.587 € / 1.188 € por organización y año = 3,9, es decir, **4 organizaciones** de pago cubren el coste de desarrollo y el primer año de alojamiento (sin contar soporte ni impuestos).
