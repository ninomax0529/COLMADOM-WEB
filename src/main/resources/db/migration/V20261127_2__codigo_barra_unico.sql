-- El código de barras de una presentación no se puede repetir: el POS y la
-- merma buscan por él y, con dos iguales, escanear agregaría cualquiera.
-- "Sin código" pasa a NULL (el índice único admite varios NULL, no varios '').
UPDATE articulo_empaque SET codigo_barra = NULL WHERE TRIM(codigo_barra) = '';
UPDATE articulo_empaque SET codigo_barra = TRIM(codigo_barra) WHERE codigo_barra IS NOT NULL;

ALTER TABLE articulo_empaque
    DROP INDEX idx_art_emp_barcode,
    ADD UNIQUE INDEX uk_art_emp_codigo_barra (codigo_barra);
