-- Fase 2 de envases: el depósito se cobra en el POS como una línea de la
-- factura (un artículo "DEPÓSITO ..." por envase, no inventariable, exento y
-- fuera del catálogo) y los vacíos que trae el cliente quedan ligados a la
-- factura para revertirlos al anularla.

-- El depósito es por caja: el casco se cobra por caja de 12 completa
ALTER TABLE envase
    ADD COLUMN unidades_por_caja INT NOT NULL DEFAULT 1,
    ADD COLUMN articulo_deposito INT NULL,
    ADD CONSTRAINT fk_envase_articulo_deposito FOREIGN KEY (articulo_deposito) REFERENCES articulo (codigo);

ALTER TABLE movimiento_envase
    ADD COLUMN factura INT NULL,
    ADD INDEX idx_movimiento_envase_factura (factura);

UPDATE envase SET deposito = 300.00, unidades_por_caja = 12 WHERE nombre = 'Casco de cerveza';
UPDATE envase SET deposito = 150.00, unidades_por_caja = 1 WHERE nombre = 'Garrafón de agua';

-- Artículo de depósito de cada envase (precio = depósito)
INSERT INTO articulo (numero, descripcion, codigo_de_barra, existencia, precio_compra, precio_venta,
                      exento_itbis, inventariable, permitir_venta_sin_existencia, para_venta, para_consumo,
                      compuesto, venta_agranel, perecedero, controla_lote, habilitado, itbis_gravado,
                      unidad_de_venta, unidad_base, nombre_unidad_base, metodo_de_costeo, creado_por,
                      fecha_actualizacion)
SELECT 0,
       CONCAT('DEPÓSITO ', UPPER(e.nombre), IF(e.unidades_por_caja > 1, CONCAT(' (CAJA DE ', e.unidades_por_caja, ')'), '')),
       '', 0, 0, e.deposito,
       1, 0, 1, 0, 0,
       0, 0, 0, 0, 1, 0,
       1, 1, 'UNIDAD', 2, 'sistema',
       NOW()
FROM envase e
WHERE e.articulo_deposito IS NULL;

UPDATE envase e
JOIN articulo a ON a.descripcion = CONCAT('DEPÓSITO ', UPPER(e.nombre),
        IF(e.unidades_por_caja > 1, CONCAT(' (CAJA DE ', e.unidades_por_caja, ')'), ''))
                 AND a.creado_por = 'sistema'
SET e.articulo_deposito = a.codigo
WHERE e.articulo_deposito IS NULL;

INSERT INTO articulo_empaque (articulo, nombre_articulo, unidad_empaque, nombre_empaque, factor_conversion,
                              precio_compra, precio_venta, se_compra_en, se_vende_en, es_empaque_base, estado,
                              creado_por)
SELECT a.codigo, a.descripcion, 1, 'UNIDAD', 1.00, 0, a.precio_venta, 0, 1, 1, 1, 'sistema'
FROM envase e
JOIN articulo a ON a.codigo = e.articulo_deposito;

INSERT INTO articulo_almacen (articulo, descripcion_articulo, almacen, nombre_almacen, existencia, minimo, maximo,
                              unidad, nombre_unidad, creado_por, ubicacion_pasillo)
SELECT a.codigo, a.descripcion, al.codigo, al.nombre, 0, 0, 0, 1, 'UNIDAD', 'sistema', ''
FROM envase e
JOIN articulo a ON a.codigo = e.articulo_deposito
JOIN almacen al ON al.codigo IN (1, 2);
