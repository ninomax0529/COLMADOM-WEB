-- Abonos de clientes (CxC) con pago mixto: una forma de pago (tarjeta,
-- transferencia o cheque) más una parte en efectivo, como en el POS.
-- monto_efectivo es lo que entró a la gaveta; el resto (total_pagado -
-- monto_efectivo) se pagó con forma_pago. Si forma_pago es EFECTIVO, todo es
-- efectivo. NULL en los recibos anteriores y en los automáticos.

ALTER TABLE recibo_de_ingreso
    ADD COLUMN monto_efectivo DECIMAL(12,2) NULL AFTER referencia;

-- Los abonos en efectivo ya registrados: todo fue efectivo
UPDATE recibo_de_ingreso SET monto_efectivo = total_pagado WHERE forma_pago = 'EFECTIVO';
