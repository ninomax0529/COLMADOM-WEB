-- Las recepciones procesadas se guardaban con el estado 2 («Recibido Parcial»),
-- que es un estado de las órdenes de compra. Pasan al estado de la recepción:
-- «Procesado» (5). Las anuladas (4) no cambian.
INSERT INTO estado_documento (codigo, nombre, nombre_modulo, color_badge, modulo)
SELECT 5, 'Procesado', 'RECEPCION', 'success', 2 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM estado_documento WHERE codigo = 5);

UPDATE recepcion_mercancia r
JOIN estado_documento e ON e.codigo = 5
SET r.estado_documento = 5, r.nombre_estado = e.nombre
WHERE r.estado_documento = 2;
