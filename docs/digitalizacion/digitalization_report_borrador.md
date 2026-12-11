# Digitalización aplicada - esquema del informe (4-6 páginas) - BORRADOR

> Lleva Alex, revisa Pablo, defiende Adri. Los apartados 1 a 3 están esquematizados; hay que redactarlos con vuestras palabras y citar fuentes reales.

1. **Sector:** entidades financieras sujetas a DORA (Reglamento UE 2022/2554): gestión del riesgo TIC, notificación de incidentes, pruebas de resiliencia y riesgo de terceros. **[COMPLETAR con fuentes]**
2. **Tecnologías habilitadoras y su uso en VulnFollowUp:**
   - Nube y contenedores: demo con Docker Compose.
   - APIs: REST sobre HTTPS con JWT.
   - Ciberseguridad: RBAC, contraseñas con hash, validación CVSS, auditoría.
   - Análisis de datos: informes de pendientes y de riesgo por proveedor.
   - IA: solo como apoyo al desarrollo (ver declaración de uso de IA de la memoria); la aplicación no usa IA.
3. **Diagnóstico de madurez digital:**

| Aspecto | Antes (hojas de cálculo) | Después (VulnFollowUp) |
|---|---|---|
| Fuente única de datos | No, varias copias | Sí, base de datos compartida |
| Trazabilidad de cambios | Manual o inexistente | Auditoría automática |
| Cambios simultáneos | Se pisan | Conflicto detectado (409) |
| Riesgo de proveedores | Revisión manual | Indicador calculado |
| Informes | A mano | Generados en segundo plano |

4. **Hoja de ruta en 3 pasos:** (1) esta fase: núcleo de API y datos; (2) clientes web y móvil completos; (3) alertas, integración con fuentes externas de vulnerabilidades y panel para dirección. **[Ajustar a lo que decidáis]**
5. **Diagrama de flujo de datos:** [`data_flow_diagram.md`](data_flow_diagram.md).
