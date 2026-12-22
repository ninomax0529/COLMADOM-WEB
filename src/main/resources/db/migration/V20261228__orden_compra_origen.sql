-- De dónde salió la orden de compra: MANUAL (pantalla de la orden) o
-- REPOSICION (generada por punto de reorden). Las existentes son manuales.
ALTER TABLE orden_de_compra
    ADD COLUMN origen VARCHAR(12) NOT NULL DEFAULT 'MANUAL';
