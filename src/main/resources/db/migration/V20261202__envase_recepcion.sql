-- Vacíos que se lleva el camión del proveedor en una recepción de
-- mercancía: el movimiento queda ligado a la recepción para revertirlo si
-- se anula.
ALTER TABLE movimiento_envase
    ADD COLUMN recepcion INT NULL AFTER factura,
    ADD INDEX idx_movimiento_envase_recepcion (recepcion);
