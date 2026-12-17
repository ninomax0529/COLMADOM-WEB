-- Foto del artículo: se guarda solo la URL completa de la imagen (no la imagen).
-- La columna ruta_img ya existía (VARCHAR(80), sin uso); una URL puede ser más larga.
ALTER TABLE articulo MODIFY ruta_img VARCHAR(500) NULL;
