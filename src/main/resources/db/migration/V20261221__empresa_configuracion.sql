-- Configuración general, fase 2 (Empresa).
-- El logo admite hasta 1 MB (BLOB solo llegaba a 64 KB).
ALTER TABLE empresa MODIFY logo MEDIUMBLOB NULL;

-- Los datos del negocio viven solo en la tabla empresa: se quitan los
-- duplicados de configuracion, que ninguna pantalla ni reporte usaba.
ALTER TABLE configuracion
    DROP COLUMN nombre_empresa,
    DROP COLUMN rnc;
