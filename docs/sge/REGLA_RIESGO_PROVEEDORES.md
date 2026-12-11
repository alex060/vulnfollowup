# Regla de riesgo de proveedores TIC (T12)

Implementada en `ProviderService.report(...)` y probada en `ProviderControllerTests`.

## Definiciones
- **Vulnerabilidad pendiente:** estado `ABIERTA` o `PENDIENTE_REMEDIACION`. Cuando pasa a `RESUELTA` deja de contar como pendiente técnica, aunque todavía no esté `CERRADA`.
- **Vulnerabilidad de un proveedor:** la que afecta a algún activo cuyo `provider_id` es ese proveedor.

## Regla
| Indicador | Condición |
| --- | --- |
| `enRiesgo` | criticidad del proveedor = `ALTA` **Y** existe al menos una vulnerabilidad pendiente de severidad `CRITICA` en alguno de sus activos. Las dos condiciones se combinan con **Y**. |
| `revisionPendiente` | no hay fecha de última revisión **O** la última revisión fue hace más de 12 meses. Es un aviso aparte: no cambia `enRiesgo`. |
| `nivelRiesgoCalculado` | `ALTO` si `enRiesgo`; si no, `MEDIO` si hay vulnerabilidades pendientes o `revisionPendiente`; si no, `BAJO`. |

## Preguntas que os harán
- **¿Por qué aparece «En riesgo»?** Porque el proveedor es de criticidad alta y alguno de sus activos tiene una vulnerabilidad crítica abierta o pendiente.
- **¿Qué cambia al resolver una vulnerabilidad?** Se calcula en cada consulta, así que al pasar a `RESUELTA` deja de contar y el indicador baja solo; no hay ninguna casilla guardada que se quede en rojo.
- **¿Por qué no se suman dos veces los problemas compartidos?** La consulta usa `SELECT DISTINCT` por vulnerabilidad: si VFU-0001 afecta a dos activos del mismo proveedor, sale una vez.

## Proceso de negocio (para el BPMN)
Alta del proveedor (ADMIN) → evaluación de criticidad → contrato y referencia → vincular activos → revisión periódica (≤ 12 meses) → si hay crítica pendiente y criticidad alta: acción (priorizar la remediación y avisar al responsable).
