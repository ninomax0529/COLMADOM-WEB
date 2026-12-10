-- Cierre de caja: si hay sobrante o faltante, el cajero explica el motivo.
-- Va aparte de "observaciones", que es la nota de la apertura.
ALTER TABLE caja_turno ADD COLUMN observacion_cierre VARCHAR(300) NULL AFTER observaciones;
