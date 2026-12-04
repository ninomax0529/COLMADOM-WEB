-- Permisos por rol (gestión de permisos, fase 1). Solo guarda lo que el
-- administrador cambió: un permiso sin fila usa el valor predeterminado del
-- catálogo en el código (enum Permiso). El Administrador tiene siempre todo
-- y no se guarda aquí.
CREATE TABLE permiso_rol (
    codigo               INT          NOT NULL AUTO_INCREMENT,
    rol                  VARCHAR(20)  NOT NULL,
    permiso              VARCHAR(40)  NOT NULL,
    permitido            BIT(1)       NOT NULL,
    actualizado_por      VARCHAR(60)  NULL,
    fecha_actualizacion  DATETIME     NULL,
    PRIMARY KEY (codigo),
    UNIQUE KEY uk_permiso_rol (rol, permiso)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;