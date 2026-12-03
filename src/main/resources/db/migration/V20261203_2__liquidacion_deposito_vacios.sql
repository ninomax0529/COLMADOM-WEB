-- Delivery: depósito de los vacíos que el motorista no trajo (va incluido en efectivo_esperado)
ALTER TABLE liquidacion_delivery
    ADD COLUMN deposito_vacios DECIMAL(18,2) NOT NULL DEFAULT 0.00 AFTER efectivo_esperado;
