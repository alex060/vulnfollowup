# Reglas de negocio de proveedores TIC - BORRADOR

1. Solo ADMIN da de alta y edita proveedores; ANALYST y VIEWER consultan.
2. Cada proveedor tiene servicio, criticidad (BAJA, MEDIA o ALTA), referencia de contrato, contacto y fecha de última revisión.
3. Un activo puede pertenecer a un proveedor (opcional); un proveedor tiene cero o más activos.
4. Un proveedor está **en riesgo** si su criticidad es ALTA **y** alguno de sus activos tiene una vulnerabilidad CRITICA pendiente (ABIERTA o PENDIENTE_REMEDIACION).
5. La **revisión está pendiente** si no hay fecha de revisión o han pasado más de 12 meses.
6. El indicador se calcula en cada consulta; no se guarda, así que no queda desactualizado.
7. El informe cuenta cada vulnerabilidad una sola vez aunque afecte a varios activos del mismo proveedor.

Detalle y justificación: [`REGLA_RIESGO_PROVEEDORES.md`](REGLA_RIESGO_PROVEEDORES.md).
