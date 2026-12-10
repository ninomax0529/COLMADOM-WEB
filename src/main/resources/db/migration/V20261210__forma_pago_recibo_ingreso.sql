-- Abonos de clientes (CxC) con tarjeta, transferencia o cheque.
-- La pantalla de cobro ya pedía la forma de pago y la referencia, pero no se
-- guardaban. Los recibos anteriores y los automáticos (POS y liquidación de
-- delivery) quedan en NULL: la forma de pago de una venta del POS está en
-- forma_pago_factura_venta.

ALTER TABLE recibo_de_ingreso
    ADD COLUMN forma_pago VARCHAR(20) NULL AFTER total_pagado,   -- EFECTIVO, TARJETA, TRANSFERENCIA o CHEQUE (enum FormaPago)
    ADD COLUMN referencia VARCHAR(60) NULL AFTER forma_pago;     -- cheque, referencia de la transferencia o aprobación
