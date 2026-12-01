package com.maxsoft.application.inventario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.util.CambioPrecioUtil;
import com.maxsoft.application.util.CambioPrecioUtil.Tipo;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class CambioPrecioUtilTest {

    @Test
    void mismoPrecioConOtraEscalaNoEsCambio() {
        assertFalse(CambioPrecioUtil.cambio(new BigDecimal("100"), new BigDecimal("100.00")));
        assertFalse(CambioPrecioUtil.cambio(null, null));
    }

    @Test
    void precioDistintoONuloEsCambio() {
        assertTrue(CambioPrecioUtil.cambio(new BigDecimal("100"), new BigDecimal("110")));
        assertTrue(CambioPrecioUtil.cambio(null, new BigDecimal("25")));
        assertTrue(CambioPrecioUtil.cambio(new BigDecimal("25"), null));
    }

    @Test
    void cambioNetoDelPeriodo() {
        // Se subió y se volvió a bajar: la etiqueta vieja sirve
        assertFalse(CambioPrecioUtil.cambioNeto(new BigDecimal("50"), new BigDecimal("50.00")));
        assertTrue(CambioPrecioUtil.cambioNeto(new BigDecimal("50"), new BigDecimal("55")));
        // Presentación nueva
        assertTrue(CambioPrecioUtil.cambioNeto(null, new BigDecimal("55")));
    }

    @Test
    void tipoDiferenciaYPorcentaje() {
        assertEquals(Tipo.SUBIO, CambioPrecioUtil.tipo(new BigDecimal("50"), new BigDecimal("55")));
        assertEquals(Tipo.BAJO, CambioPrecioUtil.tipo(new BigDecimal("50"), new BigDecimal("45")));
        assertEquals(Tipo.NUEVO, CambioPrecioUtil.tipo(null, new BigDecimal("45")));
        assertNull(CambioPrecioUtil.tipo(new BigDecimal("50"), new BigDecimal("50.00")));

        assertEquals(new BigDecimal("5"), CambioPrecioUtil.diferencia(new BigDecimal("50"), new BigDecimal("55")));
        assertNull(CambioPrecioUtil.diferencia(null, new BigDecimal("55")));

        assertEquals(new BigDecimal("10.00"), CambioPrecioUtil.porcentaje(new BigDecimal("50"), new BigDecimal("55")));
        assertEquals(new BigDecimal("-33.33"), CambioPrecioUtil.porcentaje(new BigDecimal("30"), new BigDecimal("20")));
        assertNull(CambioPrecioUtil.porcentaje(BigDecimal.ZERO, new BigDecimal("20")));
        assertNull(CambioPrecioUtil.porcentaje(null, new BigDecimal("20")));
    }
}
