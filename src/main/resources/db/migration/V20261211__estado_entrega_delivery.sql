-- Seguimiento de la entrega de los pedidos de delivery (monitor, fase 2).
-- estado_entrega: NULL o EN_RUTA = en la calle, ENTREGADO, DEVUELTO (regresó sin entregar).
-- fecha_salida: hora en que salió (NULL = fecha_creacion); cambia al reenviar.
-- paga_con: con cuánto dijo el cliente que paga (para la devuelta que lleva el motorista).
ALTER TABLE factura_de_venta
    ADD COLUMN estado_entrega VARCHAR(12) NULL AFTER direccion,
    ADD COLUMN fecha_salida TIMESTAMP NULL AFTER estado_entrega,
    ADD COLUMN fecha_entrega TIMESTAMP NULL AFTER fecha_salida,
    ADD COLUMN paga_con DECIMAL(12,2) NULL AFTER fecha_entrega,
    ADD COLUMN observacion_entrega VARCHAR(200) NULL AFTER paga_con,
    ADD COLUMN usuario_entrega VARCHAR(60) NULL AFTER observacion_entrega;
