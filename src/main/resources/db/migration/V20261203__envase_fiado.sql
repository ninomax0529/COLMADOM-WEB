-- Envases fiados: el cliente de confianza se lleva cerveza o agua a crédito
-- sin traer el vacío y sin pagar depósito; queda debiendo el envase.
-- Kardex por cliente y envase: cantidad + se le fía, - lo devuelve.
CREATE TABLE envase_fiado (
    codigo INT NOT NULL AUTO_INCREMENT,
    cliente INT NOT NULL,
    envase INT NOT NULL,
    fecha DATETIME NOT NULL,
    cantidad INT NOT NULL,
    saldo INT NOT NULL,
    factura INT NULL,
    comentario VARCHAR(200) NULL,
    usuario VARCHAR(50) NULL,
    PRIMARY KEY (codigo),
    KEY idx_envase_fiado_cliente (cliente, envase),
    KEY idx_envase_fiado_factura (factura),
    CONSTRAINT fk_envase_fiado_cliente FOREIGN KEY (cliente) REFERENCES cliente (codigo),
    CONSTRAINT fk_envase_fiado_envase FOREIGN KEY (envase) REFERENCES envase (codigo)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
