-- Cobro con tarjeta o transferencia en el POS.
-- Cada venta de contado guarda cómo se pagó (una fila por forma de pago; una
-- venta mixta tiene varias). La suma de los montos es el total de la factura.
-- El efectivo es lo aplicado a la factura (sin la devuelta).

CREATE TABLE forma_pago_factura_venta (
    codigo          INT           NOT NULL AUTO_INCREMENT,
    factura         INT           NOT NULL,
    forma           VARCHAR(20)   NOT NULL,   -- EFECTIVO, TARJETA o TRANSFERENCIA (enum FormaPago)
    monto           DECIMAL(12,2) NOT NULL,
    referencia      VARCHAR(60)   NULL,       -- transferencia: número de referencia; tarjeta: aprobación
    fecha_creacion  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (codigo),
    KEY idx_fp_factura_venta (factura),
    CONSTRAINT fk_fp_factura_venta FOREIGN KEY (factura) REFERENCES factura_de_venta (codigo)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- Al cerrar la caja se guarda lo cobrado por transferencia (como ventas_tarjeta)
ALTER TABLE caja_turno ADD COLUMN ventas_transferencia DECIMAL(12,2) NULL AFTER ventas_tarjeta;
