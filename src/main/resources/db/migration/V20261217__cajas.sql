-- Varias cajas (puntos de cobro). Cada turno pertenece a una caja y cada
-- factura guarda el turno donde se cobró, para saber de qué caja salió.
CREATE TABLE caja (
    codigo         INT AUTO_INCREMENT PRIMARY KEY,
    nombre         VARCHAR(40) NOT NULL,
    activa         BIT(1) NOT NULL DEFAULT b'1',
    fecha_creacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_caja_nombre UNIQUE (nombre)
);

-- Hasta ahora había una sola caja
INSERT INTO caja (nombre) VALUES ('CAJA 01');

ALTER TABLE caja_turno ADD COLUMN caja INT NULL AFTER id,
    ADD CONSTRAINT fk_caja_turno_caja FOREIGN KEY (caja) REFERENCES caja (codigo);

UPDATE caja_turno SET caja = (SELECT codigo FROM caja WHERE nombre = 'CAJA 01');

ALTER TABLE factura_de_venta ADD COLUMN caja_turno BIGINT NULL AFTER usuario,
    ADD CONSTRAINT fk_factura_venta_caja_turno FOREIGN KEY (caja_turno) REFERENCES caja_turno (id);

-- Facturas anteriores: el turno que estaba abierto cuando se hicieron
-- (con una sola caja los turnos no se solapan).
UPDATE factura_de_venta f
  JOIN caja_turno t
    ON f.fecha_creacion >= t.fecha_apertura
   AND (t.fecha_cierre IS NULL OR f.fecha_creacion <= t.fecha_cierre)
   SET f.caja_turno = t.id
 WHERE f.caja_turno IS NULL;
