# Competencia y DAFO

## Competidores analizados
Precios consultados el **11/12/2026** en las fuentes indicadas. Las cifras están en dólares porque así las publican los fabricantes; Qualys no publica un precio oficial y las cifras de ese caso son orientativas.

| Solución | Qué hace | Enfoque | Precio (consultado 11/12/2026) | Diferencia con VulnFollowUp |
|---|---|---|---|---|
| Tenable Nessus Professional | Escaneo de vulnerabilidades | Consultores y equipos de seguridad | Licencia de 1 año: **4.790 $** (página de compra de Tenable, tenable.com/buy) | VulnFollowUp no escanea; gestiona el seguimiento, las evidencias y el riesgo de proveedores |
| Qualys VMDR | Gestión de vulnerabilidades en la nube, por activo | Empresa | Sin precio oficial público. Lanzamiento a **199 $ por activo** con mínimo de 32 (nota de prensa de Qualys, 2019). En AWS Marketplace, **596 $/mes por 128 equipos** (según UnderDefense, ene. 2026) | Más sencillo y centrado en DORA y en terceros TIC |
| Rapid7 InsightVM | Gestión de vulnerabilidades y priorización | Empresa | Desde **1,93 $ por activo y mes** con 500 activos, unos 23 $ por activo y año (página de precios de Rapid7) | Mismo planteamiento por activo; VulnFollowUp es un producto pequeño con riesgo de proveedores incluido |

Fuentes: [Tenable](https://www.tenable.com/buy), [Qualys (nota de lanzamiento de VMDR)](https://www.qualys.com/company/newsroom/news-releases/usa/qualys-brings-its-market-leading-vulnerability-management-solution-to-the-next-level-introducing-vmdr/), [UnderDefense sobre precios de Qualys](https://underdefense.com/industry-pricings/qualys-pricing-ultimate-guide-for-security-products), [Rapid7](https://old.rapid7.com/pricing).

Con el precio propuesto de VulnFollowUp (99 € al mes por organización, ver `budget_borrador.md`) el coste anual por organización queda en 1.188 €, claramente por debajo de una licencia anual de Nessus Professional, y sin cobrar por activo.

## DAFO
| | Positivo | Negativo |
|---|---|---|
| **Interno** | **Fortalezas:** alcance claro (DORA), trazabilidad y control de concurrencia, API probada con tests (43 pruebas), coste bajo | **Debilidades:** equipo de tres personas, sin escaneo automático, clientes todavía en desarrollo, sin certificaciones de seguridad |
| **Externo** | **Oportunidades:** obligaciones DORA en el sector financiero, pymes sin herramienta propia, consultoras que necesitan un panel | **Amenazas:** suites consolidadas, desconfianza en un producto nuevo, cambios regulatorios |
