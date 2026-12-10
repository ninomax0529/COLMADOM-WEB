-- Abonos de clientes (CxC) pagados con cheque: se anotan en la caja como
-- referencia (no son efectivo) y al cerrar el turno se guarda el total,
-- igual que ventas_tarjeta y ventas_transferencia.
ALTER TABLE caja_turno ADD COLUMN cobros_cheque DECIMAL(12,2) NULL AFTER ventas_transferencia;
