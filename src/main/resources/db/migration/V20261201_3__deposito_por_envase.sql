-- El casco es UN envase aunque lleve 12 cervezas: el depósito se cobra por
-- envase, así que el artículo de depósito no habla de "caja de 12".
UPDATE articulo a
JOIN envase e ON e.articulo_deposito = a.codigo
SET a.descripcion = CONCAT('DEPÓSITO ', UPPER(e.nombre));

UPDATE articulo_empaque ae
JOIN envase e ON e.articulo_deposito = ae.articulo
SET ae.nombre_articulo = CONCAT('DEPÓSITO ', UPPER(e.nombre));

UPDATE articulo_almacen aa
JOIN envase e ON e.articulo_deposito = aa.articulo
SET aa.descripcion_articulo = CONCAT('DEPÓSITO ', UPPER(e.nombre));
