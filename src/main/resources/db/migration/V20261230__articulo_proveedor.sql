-- Suplidores de cada artículo, en orden de prioridad (1 = principal).
-- La reposición le pide al primero habilitado; los demás son alternos.
-- articulo.proveedor_principal se mantiene igual al de prioridad 1.
CREATE TABLE articulo_proveedor (
    codigo              INT NOT NULL AUTO_INCREMENT,
    articulo            INT NOT NULL,
    proveedor           INT NOT NULL,
    prioridad           INT NOT NULL DEFAULT 1,
    codigo_en_proveedor VARCHAR(50) NULL,
    empaque             INT NULL,
    cantidad_minima     DECIMAL(12,2) NULL,
    descuento           DECIMAL(5,2) NULL,
    PRIMARY KEY (codigo),
    UNIQUE KEY uk_articulo_proveedor (articulo, proveedor),
    KEY idx_articulo_proveedor_proveedor (proveedor),
    CONSTRAINT fk_articulo_proveedor_articulo
        FOREIGN KEY (articulo) REFERENCES articulo (codigo) ON DELETE CASCADE,
    CONSTRAINT fk_articulo_proveedor_proveedor
        FOREIGN KEY (proveedor) REFERENCES proveedor (codigo),
    CONSTRAINT fk_articulo_proveedor_empaque
        FOREIGN KEY (empaque) REFERENCES articulo_empaque (codigo) ON DELETE SET NULL
);

-- El suplidor principal que ya tenían los artículos pasa a ser el de prioridad 1
INSERT INTO articulo_proveedor (articulo, proveedor, prioridad)
SELECT codigo, proveedor_principal, 1
FROM articulo
WHERE proveedor_principal IS NOT NULL;
