-- Presentaciones: "estado" pasa a significar activa (1) / inactiva (0).
-- El diálogo nunca lo llenaba: las que quedaron en NULL están activas.
UPDATE articulo_empaque SET estado = 1 WHERE estado IS NULL;
ALTER TABLE articulo_empaque MODIFY estado TINYINT(1) NOT NULL DEFAULT 1;
-- Código de barras vacío = sin código (NULL); el índice único choca con dos ''.
UPDATE articulo_empaque SET codigo_barra = NULL WHERE TRIM(codigo_barra) = '';