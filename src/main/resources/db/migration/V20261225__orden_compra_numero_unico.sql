-- El número de la orden de compra no se repite. Las órdenes nuevas se numeran
-- OC-000001, OC-000002... a partir de su código; las anteriores conservan el suyo.
CREATE UNIQUE INDEX uk_orden_de_compra_numero ON orden_de_compra (numero);
