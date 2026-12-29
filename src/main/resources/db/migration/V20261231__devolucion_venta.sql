-- Cada devolución de venta queda registrada con lo devuelto y cómo se liquidó,
-- para consultarla y reimprimir su comprobante. Las anteriores a este script
-- no se pueden reconstruir con exactitud y no aparecen en la consulta.
CREATE TABLE devolucion_venta (
    codigo             INT NOT NULL AUTO_INCREMENT,
    factura            INT NOT NULL,
    fecha              DATETIME NOT NULL,
    usuario            VARCHAR(100) NULL,
    motivo             TEXT NULL,
    total              DECIMAL(12,2) NOT NULL,
    deposito           DECIMAL(12,2) NOT NULL DEFAULT 0,
    a_pendiente        DECIMAL(12,2) NOT NULL DEFAULT 0,
    reembolso          DECIMAL(12,2) NOT NULL DEFAULT 0,
    devolucion_total   TINYINT(1) NOT NULL DEFAULT 0,
    caja_turno         BIGINT NULL,
    entrada_inventario INT NULL,
    PRIMARY KEY (codigo),
    KEY idx_devolucion_venta_factura (factura),
    KEY idx_devolucion_venta_fecha (fecha),
    CONSTRAINT fk_devolucion_venta_factura FOREIGN KEY (factura) REFERENCES factura_de_venta (codigo),
    CONSTRAINT fk_devolucion_venta_turno FOREIGN KEY (caja_turno) REFERENCES caja_turno (id)
);

-- Lo devuelto, al precio que se cobró
CREATE TABLE detalle_devolucion_venta (
    codigo          INT NOT NULL AUTO_INCREMENT,
    devolucion      INT NOT NULL,
    detalle_factura INT NULL,
    descripcion     VARCHAR(255) NOT NULL,
    cantidad        DECIMAL(12,3) NOT NULL,
    monto           DECIMAL(12,2) NOT NULL,
    PRIMARY KEY (codigo),
    KEY idx_detalle_devolucion_venta (devolucion),
    CONSTRAINT fk_detalle_devolucion_venta FOREIGN KEY (devolucion)
        REFERENCES devolucion_venta (codigo) ON DELETE CASCADE
);

-- El reembolso por forma queda ligado a su devolución (null en las anteriores)
ALTER TABLE forma_pago_devolucion_venta
    ADD COLUMN devolucion INT NULL,
    ADD KEY idx_fp_devolucion_venta_dev (devolucion),
    ADD CONSTRAINT fk_fp_devolucion_venta_dev FOREIGN KEY (devolucion) REFERENCES devolucion_venta (codigo);
