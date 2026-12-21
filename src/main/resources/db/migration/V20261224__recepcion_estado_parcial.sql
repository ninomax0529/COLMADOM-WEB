-- Estado de la recepción que deja la orden de compra con mercancía pendiente.
INSERT INTO estado_documento (codigo, nombre, nombre_modulo, color_badge, modulo)
SELECT 6, 'Parcial', 'RECEPCION', 'contrast', 2 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM estado_documento WHERE codigo = 6);

-- Recepciones anteriores de una orden: fue parcial si la orden no quedó completa,
-- o si no fue la última recepción vigente de la orden (la que la completó).
UPDATE recepcion_mercancia r
JOIN orden_de_compra o ON o.codigo = r.orden_compra
JOIN (SELECT orden_compra, MAX(codigo) AS ultima
      FROM recepcion_mercancia
      WHERE orden_compra IS NOT NULL AND estado_documento <> 4
      GROUP BY orden_compra) u ON u.orden_compra = r.orden_compra
JOIN estado_documento e ON e.codigo = 6
SET r.estado_documento = 6, r.nombre_estado = e.nombre
WHERE r.estado_documento = 5
  AND (UPPER(COALESCE(o.estado, '')) <> 'COMPLETADA' OR r.codigo < u.ultima);
