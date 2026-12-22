-- Reposición automática (parámetro COMPRA_REPOSICION_AUTOMATICA): cuándo se
-- generaron por última vez las órdenes por punto de reorden. Corre una vez al
-- día (2:30 a.m. o, si la PC estaba apagada, al arrancar).
ALTER TABLE configuracion
    ADD COLUMN reposicion_ultima_ejecucion DATETIME NULL;
