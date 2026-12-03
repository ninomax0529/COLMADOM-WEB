-- Rol del usuario: ADMINISTRADOR / SUPERVISOR / CAJERO (fase 4 de seguridad).
-- El supervisor de antes (tipo_usuario = '1') pasa a administrador.
ALTER TABLE usuario
    ADD COLUMN rol VARCHAR(20) NOT NULL DEFAULT 'CAJERO' AFTER tipo_usuario,
    ADD UNIQUE KEY uk_usuario_usuario (usuario);
UPDATE usuario SET rol = 'ADMINISTRADOR' WHERE TRIM(tipo_usuario) = '1';