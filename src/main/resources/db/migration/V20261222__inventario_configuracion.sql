-- Configuración general, fase 4 (Inventario).
-- Los parámetros de la clasificación ABC y del conteo cíclico pasan de la
-- tabla configuracion a parametro_sistema. Solo se copian los que difieren
-- del valor por defecto (sin fila = vale el valor por defecto).
INSERT INTO parametro_sistema (clave, valor, actualizado_por, fecha_actualizacion)
SELECT t.clave, t.valor, 'migración', NOW()
FROM (
    SELECT 'ABC_DIAS_PERIODO' AS clave, CAST(abc_dias_periodo AS CHAR) AS valor, abc_dias_periodo <> 90 AS distinto,
           abc_dias_periodo > 0 AS valido FROM configuracion WHERE id = 1
    UNION ALL SELECT 'ABC_LIMITE_A', CAST(abc_limite_a AS CHAR), abc_limite_a <> 80, abc_limite_a > 0
        FROM configuracion WHERE id = 1
    UNION ALL SELECT 'ABC_LIMITE_B', CAST(abc_limite_b AS CHAR), abc_limite_b <> 95, abc_limite_b > 0
        FROM configuracion WHERE id = 1
    UNION ALL SELECT 'ABC_DIAS_NUEVO', CAST(abc_dias_nuevo AS CHAR), abc_dias_nuevo <> 30, abc_dias_nuevo > 0
        FROM configuracion WHERE id = 1
    UNION ALL SELECT 'ABC_DIAS_REPOSICION', CAST(abc_dias_reposicion AS CHAR), abc_dias_reposicion <> 7,
        abc_dias_reposicion > 0 FROM configuracion WHERE id = 1
    UNION ALL SELECT 'ABC_SEGURIDAD_A', CAST(abc_seguridad_a AS CHAR), abc_seguridad_a <> 3, abc_seguridad_a >= 0
        FROM configuracion WHERE id = 1
    UNION ALL SELECT 'ABC_SEGURIDAD_B', CAST(abc_seguridad_b AS CHAR), abc_seguridad_b <> 2, abc_seguridad_b >= 0
        FROM configuracion WHERE id = 1
    UNION ALL SELECT 'ABC_SEGURIDAD_C', CAST(abc_seguridad_c AS CHAR), abc_seguridad_c <> 1, abc_seguridad_c >= 0
        FROM configuracion WHERE id = 1
    UNION ALL SELECT 'ABC_COMPRA_A', CAST(abc_compra_a AS CHAR), abc_compra_a <> 7, abc_compra_a > 0
        FROM configuracion WHERE id = 1
    UNION ALL SELECT 'ABC_COMPRA_B', CAST(abc_compra_b AS CHAR), abc_compra_b <> 10, abc_compra_b > 0
        FROM configuracion WHERE id = 1
    UNION ALL SELECT 'ABC_COMPRA_C', CAST(abc_compra_c AS CHAR), abc_compra_c <> 15, abc_compra_c > 0
        FROM configuracion WHERE id = 1
    UNION ALL SELECT 'CONTEO_DIAS_A', CAST(abc_conteo_dias_a AS CHAR), abc_conteo_dias_a <> 7, abc_conteo_dias_a > 0
        FROM configuracion WHERE id = 1
    UNION ALL SELECT 'CONTEO_DIAS_B', CAST(abc_conteo_dias_b AS CHAR), abc_conteo_dias_b <> 30, abc_conteo_dias_b > 0
        FROM configuracion WHERE id = 1
    UNION ALL SELECT 'CONTEO_DIAS_C', CAST(abc_conteo_dias_c AS CHAR), abc_conteo_dias_c <> 90, abc_conteo_dias_c > 0
        FROM configuracion WHERE id = 1
    UNION ALL SELECT 'CONTEO_POR_DIA', CAST(abc_conteo_por_dia AS CHAR), abc_conteo_por_dia <> 10,
        abc_conteo_por_dia > 0 FROM configuracion WHERE id = 1
) t
WHERE t.distinto AND t.valido;

-- Se quitan de configuracion los parámetros ya movidos y los almacenes de
-- entrada/venta y "permitir cambio de almacén", que ninguna pantalla usaba.
-- Queda abc_ultimo_calculo (dato interno del cálculo ABC).
ALTER TABLE configuracion
    DROP FOREIGN KEY fk_config_almacen_entrada,
    DROP FOREIGN KEY fk_config_almacen_venta;

ALTER TABLE configuracion
    DROP COLUMN almacen_entrada_id,
    DROP COLUMN almacen_venta_id,
    DROP COLUMN permitir_cambio_almacen,
    DROP COLUMN abc_dias_periodo,
    DROP COLUMN abc_limite_a,
    DROP COLUMN abc_limite_b,
    DROP COLUMN abc_dias_nuevo,
    DROP COLUMN abc_dias_reposicion,
    DROP COLUMN abc_seguridad_a,
    DROP COLUMN abc_seguridad_b,
    DROP COLUMN abc_seguridad_c,
    DROP COLUMN abc_compra_a,
    DROP COLUMN abc_compra_b,
    DROP COLUMN abc_compra_c,
    DROP COLUMN abc_conteo_dias_a,
    DROP COLUMN abc_conteo_dias_b,
    DROP COLUMN abc_conteo_dias_c,
    DROP COLUMN abc_conteo_por_dia;
