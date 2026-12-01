-- Envases retornables (casco de cerveza, garrafón de agua): catálogo con su
-- depósito, existencia de vacíos en el colmado y kardex de sus movimientos.
CREATE TABLE envase (
    codigo             INT AUTO_INCREMENT PRIMARY KEY,
    nombre             VARCHAR(60)   NOT NULL,
    deposito           DECIMAL(12,2) NOT NULL DEFAULT 0,
    existencia_vacios  INT           NOT NULL DEFAULT 0,
    estado             TINYINT(1)    NOT NULL DEFAULT 1,
    UNIQUE INDEX uk_envase_nombre (nombre)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- cantidad con signo (+ entra, - sale); saldo = vacíos después del movimiento
CREATE TABLE movimiento_envase (
    codigo      INT AUTO_INCREMENT PRIMARY KEY,
    envase      INT          NOT NULL,
    fecha       DATETIME     NOT NULL,
    tipo        VARCHAR(20)  NOT NULL,
    cantidad    INT          NOT NULL,
    saldo       INT          NOT NULL,
    comentario  VARCHAR(200) NULL,
    usuario     VARCHAR(50)  NULL,
    CONSTRAINT fk_movimiento_envase_envase FOREIGN KEY (envase) REFERENCES envase (codigo),
    INDEX idx_movimiento_envase_fecha (envase, fecha)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- Qué envase lleva cada unidad base del artículo (NULL = desechable)
ALTER TABLE articulo
    ADD COLUMN envase INT NULL,
    ADD CONSTRAINT fk_articulo_envase FOREIGN KEY (envase) REFERENCES envase (codigo);

-- Los dos que maneja el colmado; el depósito se pone en la pantalla de envases
INSERT INTO envase (nombre, deposito) VALUES ('Casco de cerveza', 0), ('Garrafón de agua', 0);
