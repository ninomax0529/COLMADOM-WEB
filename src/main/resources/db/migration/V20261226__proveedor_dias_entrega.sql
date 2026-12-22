-- Días que tarda el suplidor en entregar desde que se le hace la orden.
-- NULL = usa el valor general (parámetro COMPRA_DIAS_ENTREGA, 7 por defecto).
ALTER TABLE proveedor
    ADD COLUMN dias_entrega INT NULL;
