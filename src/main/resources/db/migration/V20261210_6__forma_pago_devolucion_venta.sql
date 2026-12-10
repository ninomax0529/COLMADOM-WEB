-- Devoluciones de venta: el reembolso se puede dar en efectivo, por el
-- datáfono (tarjeta) o por transferencia, combinados. Una fila por forma en
-- cada devolución. Sirve para no devolver por tarjeta o transferencia más de
-- lo que se cobró así en la factura.
CREATE TABLE forma_pago_devolucion_venta (
    codigo          INT           NOT NULL AUTO_INCREMENT,
    factura         INT           NOT NULL,
    forma           VARCHAR(20)   NOT NULL,   -- EFECTIVO, TARJETA o TRANSFERENCIA (enum FormaPago)
    monto           DECIMAL(12,2) NOT NULL,   -- lo reembolsado con esa forma (positivo)
    referencia      VARCHAR(60)   NULL,       -- transferencia: referencia; tarjeta: aprobación del reverso
    usuario         VARCHAR(100)  NULL,
    fecha_creacion  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (codigo),
    KEY idx_fp_devolucion_venta (factura),
    CONSTRAINT fk_fp_devolucion_venta FOREIGN KEY (factura) REFERENCES factura_de_venta (codigo)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
