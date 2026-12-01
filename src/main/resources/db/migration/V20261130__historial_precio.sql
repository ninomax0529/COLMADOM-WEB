-- Historial de cambios del precio de venta de cada presentación.
-- precio_anterior NULL = presentación nueva (se creó con ese precio).
CREATE TABLE historial_precio (
    codigo            INT AUTO_INCREMENT PRIMARY KEY,
    articulo_empaque  INT           NOT NULL,
    articulo          INT           NOT NULL,
    precio_anterior   DECIMAL(12,2) NULL,
    precio_nuevo      DECIMAL(12,2) NULL,
    fecha             DATETIME      NOT NULL,
    usuario           VARCHAR(50)   NULL,
    CONSTRAINT fk_historial_precio_empaque FOREIGN KEY (articulo_empaque)
        REFERENCES articulo_empaque (codigo) ON DELETE CASCADE,
    CONSTRAINT fk_historial_precio_articulo FOREIGN KEY (articulo)
        REFERENCES articulo (codigo) ON DELETE CASCADE,
    INDEX idx_historial_precio_fecha (fecha),
    INDEX idx_historial_precio_empaque (articulo_empaque, fecha)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
