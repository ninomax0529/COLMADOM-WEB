-- Suplidor al que normalmente se le compra el artículo (pestaña «Datos de compra»).
-- Lo usan el sugerido de compra y la reposición por punto de reorden (el mínimo).
-- NULL = sin suplidor principal: se toma el último que lo entregó.
ALTER TABLE articulo
    ADD COLUMN proveedor_principal INT NULL,
    ADD CONSTRAINT fk_articulo_proveedor_principal
        FOREIGN KEY (proveedor_principal) REFERENCES proveedor (codigo);
