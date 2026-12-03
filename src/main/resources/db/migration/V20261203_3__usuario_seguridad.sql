-- Seguridad fase 2: cambio de clave obligatorio y bloqueo por intentos fallidos
ALTER TABLE usuario
    ADD COLUMN debe_cambiar_clave BIT(1) NOT NULL DEFAULT b'0' AFTER contrasena,
    ADD COLUMN intentos_fallidos INT NOT NULL DEFAULT 0 AFTER debe_cambiar_clave,
    ADD COLUMN bloqueado_hasta DATETIME NULL AFTER intentos_fallidos;

-- Las claves que siguen en texto plano se deben cambiar al entrar
UPDATE usuario SET debe_cambiar_clave = b'1'
 WHERE contrasena IS NULL
    OR (contrasena NOT LIKE '$2a$%' AND contrasena NOT LIKE '$2b$%' AND contrasena NOT LIKE '$2y$%');
