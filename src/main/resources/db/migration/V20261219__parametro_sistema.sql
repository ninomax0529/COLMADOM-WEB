-- Configuración general del sistema: un valor por parámetro (clave = valor).
-- Los parámetros los define el código (enum Parametro) con su tipo, valor por
-- defecto y límites; aquí solo se guardan los que el administrador cambió.
CREATE TABLE parametro_sistema (
    clave                VARCHAR(60)  NOT NULL,
    valor                VARCHAR(500) NULL,
    actualizado_por      VARCHAR(60)  NULL,
    fecha_actualizacion  DATETIME     NULL,
    PRIMARY KEY (clave)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- Historial: quién cambió qué parámetro, cuándo y de qué valor a cuál
CREATE TABLE parametro_sistema_historial (
    codigo          BIGINT       NOT NULL AUTO_INCREMENT,
    clave           VARCHAR(60)  NOT NULL,
    valor_anterior  VARCHAR(500) NULL,
    valor_nuevo     VARCHAR(500) NULL,
    usuario         VARCHAR(60)  NULL,
    fecha           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (codigo),
    KEY ix_parametro_historial_clave (clave),
    KEY ix_parametro_historial_fecha (fecha)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
