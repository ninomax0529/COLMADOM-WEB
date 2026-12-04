-- Quita los roles viejos de otro sistema (seguridad fase 6.5). Nadie los usaba:
-- los roles viven en usuario.rol (ADMINISTRADOR / SUPERVISOR / CAJERO).
-- Respaldo de lo borrado: docs/seguridad/respaldo-roles-viejos-20261204.sql
DROP TABLE IF EXISTS rol_permiso;
DROP TABLE IF EXISTS permiso;
DROP TABLE IF EXISTS usuario_rol;
DROP TABLE IF EXISTS rol;
ALTER TABLE usuario DROP COLUMN tipo_usuario;