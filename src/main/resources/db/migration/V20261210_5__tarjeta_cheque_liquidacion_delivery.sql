-- Liquidación de delivery con tarjeta y cheque, además de efectivo y
-- transferencia (que ya existían). Se pueden combinar. Tarjeta, transferencia
-- y cheque no entran a la gaveta: quedan en la caja como referencia.
ALTER TABLE liquidacion_delivery
    ADD COLUMN tarjeta_recibida   DECIMAL(18,2) NOT NULL DEFAULT 0.00 AFTER referencia_transferencia,
    ADD COLUMN referencia_tarjeta VARCHAR(100)  NULL                  AFTER tarjeta_recibida,   -- aprobación del voucher (opcional)
    ADD COLUMN cheque_recibido    DECIMAL(18,2) NOT NULL DEFAULT 0.00 AFTER referencia_tarjeta,
    ADD COLUMN referencia_cheque  VARCHAR(100)  NULL                  AFTER cheque_recibido;    -- número del cheque
