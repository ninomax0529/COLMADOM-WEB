-- Venta por peso / por monto: la cantidad de la línea de venta pasa a 4 decimales.
-- Con 2 decimales, RD$ 100 de un producto a RD$ 60 la libra (1.6667 lb) se
-- guardaba como 1.67 y la línea no cuadraba (1.67 x 60 = 100.20, cobrado 100.00).
-- Solo se amplían las columnas: los datos existentes no cambian.

ALTER TABLE detalle_factura_de_venta
    MODIFY cantidad DECIMAL(14,4) NOT NULL,
    MODIFY cantidad_devuelta DECIMAL(14,4) NULL,
    MODIFY cantidad_fisica_base DECIMAL(14,4) NULL;

ALTER TABLE detalle_factura_venta_lote
    MODIFY cantidad DECIMAL(14,4) NOT NULL COMMENT 'unidad base',
    MODIFY cantidad_devuelta DECIMAL(14,4) NOT NULL DEFAULT 0 COMMENT 'unidad base ya repuesta por devolución/anulación';
