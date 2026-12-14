-- Facturas de compra generadas por la recepción de mercancía: cada línea se grababa
-- con un descuento fijo de 10, el ISR igual al ITBIS y el % de ITBIS siempre en 18
-- (también en artículos exentos). La recepción no maneja descuento ni ISR.
-- Los totales de la factura no cambian (ya se calculaban sin ese descuento ni ISR).
UPDATE detalle_factura_de_compra d
JOIN factura_de_compra f ON f.codigo = d.factura_de_compra
SET d.total_descuento = 0,
    d.porciento_descuento = 0,
    d.total_isr = 0,
    d.porciento_isr = 0,
    d.porciento_itbis = CASE WHEN d.sub_total > 0 AND d.total_itbis > 0
                             THEN ROUND(d.total_itbis * 100 / d.sub_total, 0) ELSE 0 END
WHERE f.recepcion_mercancia IS NOT NULL;
