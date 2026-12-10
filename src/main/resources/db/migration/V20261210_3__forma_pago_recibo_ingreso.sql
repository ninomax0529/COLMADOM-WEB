-- Abonos de clientes (CxC) con varias formas de pago a la vez: efectivo,
-- tarjeta, transferencia y cheque en cualquier combinación (por ejemplo,
-- transferencia + cheque sin efectivo). Una fila por forma de pago, como
-- forma_pago_factura_venta en el POS; la suma es el total del recibo.
-- recibo_de_ingreso.forma_pago, referencia y monto_efectivo se siguen llenando
-- como resumen (forma principal y parte en efectivo).

CREATE TABLE forma_pago_recibo_ingreso (
    codigo          INT           NOT NULL AUTO_INCREMENT,
    recibo          INT           NOT NULL,
    forma           VARCHAR(20)   NOT NULL,   -- EFECTIVO, TARJETA, TRANSFERENCIA o CHEQUE (enum FormaPago)
    monto           DECIMAL(12,2) NOT NULL,
    referencia      VARCHAR(60)   NULL,       -- cheque, referencia de la transferencia o aprobación de la tarjeta
    fecha_creacion  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (codigo),
    KEY idx_fp_recibo_ingreso (recibo),
    CONSTRAINT fk_fp_recibo_ingreso FOREIGN KEY (recibo) REFERENCES recibo_de_ingreso (codigo)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- Recibos ya registrados con forma de pago: la parte en efectivo...
INSERT INTO forma_pago_recibo_ingreso (recibo, forma, monto, referencia, fecha_creacion)
SELECT codigo, 'EFECTIVO', monto_efectivo, NULL, fecha_creacion FROM recibo_de_ingreso
 WHERE forma_pago IS NOT NULL AND monto_efectivo > 0;

-- ...y la parte con la otra forma
INSERT INTO forma_pago_recibo_ingreso (recibo, forma, monto, referencia, fecha_creacion)
SELECT codigo, forma_pago, total_pagado - COALESCE(monto_efectivo, 0), referencia, fecha_creacion FROM recibo_de_ingreso
 WHERE forma_pago IS NOT NULL AND forma_pago <> 'EFECTIVO' AND total_pagado - COALESCE(monto_efectivo, 0) > 0;
