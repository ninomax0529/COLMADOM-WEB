-- Bitácora de acceso: entradas, salidas, fallos, bloqueos, autorizaciones de
-- supervisor y cambios de clave (fase 6.2 de seguridad).
CREATE TABLE bitacora_acceso (
    codigo          INT          NOT NULL AUTO_INCREMENT,
    fecha           DATETIME     NOT NULL,
    usuario         VARCHAR(60)  NOT NULL,
    codigo_usuario  INT          NULL,
    evento          VARCHAR(25)  NOT NULL,
    detalle         VARCHAR(200) NULL,
    ip              VARCHAR(45)  NULL,
    PRIMARY KEY (codigo),
    KEY idx_bitacora_acceso_fecha (fecha),
    KEY idx_bitacora_acceso_usuario (usuario, fecha),
    CONSTRAINT fk_bitacora_acceso_usuario FOREIGN KEY (codigo_usuario) REFERENCES usuario (codigo)
        ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
