package com.maxsoft.application.inventario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.modelo.ArticuloEmpaque;
import com.maxsoft.application.util.PresentacionUtil;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class PresentacionUtilTest {

    private static ArticuloEmpaque emp(String desc, String factor, boolean base, boolean compra, boolean vende,
            String precio, Boolean estado) {
        ArticuloEmpaque e = new ArticuloEmpaque();
        e.setDescripcionEmpaque(desc);
        e.setFactorConversion(new BigDecimal(factor));
        e.setEsEmpaqueBase(base);
        e.setSeCompraEn(compra);
        e.setSeVendeEn(vende);
        e.setPrecioVenta(precio == null ? null : new BigDecimal(precio));
        e.setEstado(estado);
        return e;
    }

    @Test
    void codigoVacioEsNull() {
        assertNull(PresentacionUtil.normalizarCodigo(""));
        assertNull(PresentacionUtil.normalizarCodigo("   "));
        assertNull(PresentacionUtil.normalizarCodigo(null));
        assertEquals("7460001", PresentacionUtil.normalizarCodigo(" 7460001 "));
    }

    @Test
    void reglasDeUnaPresentacion() {
        BigDecimal p = new BigDecimal("30");
        assertTrue(PresentacionUtil.error(BigDecimal.ZERO, false, true, true, p).isPresent(), "factor 0");
        assertTrue(PresentacionUtil.error(new BigDecimal("-2"), false, true, true, p).isPresent(), "factor negativo");
        assertTrue(PresentacionUtil.error(new BigDecimal("6"), true, true, true, p).isPresent(), "base con factor 6");
        assertTrue(PresentacionUtil.error(BigDecimal.ONE, true, false, false, p).isPresent(), "ni compra ni venta");
        assertTrue(PresentacionUtil.error(new BigDecimal("24"), false, true, true, null).isPresent(), "vende sin precio");
        assertTrue(PresentacionUtil.error(new BigDecimal("24"), false, true, false, null).isEmpty(),
                "solo compra: no necesita precio de venta");
        assertTrue(PresentacionUtil.error(BigDecimal.ONE, true, true, true, p).isEmpty());
    }

    @Test
    void reglasDelConjunto() {
        ArticuloEmpaque unidad = emp("Unidad", "1", true, true, true, "30", true);
        ArticuloEmpaque caja = emp("Caja x 24", "24", false, true, true, "600", true);
        assertTrue(PresentacionUtil.errorDelConjunto(List.of(unidad, caja)).isEmpty());
        // Las viejas sin estado cuentan como activas
        assertTrue(PresentacionUtil.errorDelConjunto(List.of(emp("Unidad", "1", true, true, true, "30", null)))
                .isEmpty());
        assertTrue(PresentacionUtil.errorDelConjunto(List.of(caja)).isPresent(), "sin base");
        assertTrue(PresentacionUtil.errorDelConjunto(List.of(unidad, emp("Botella", "1", true, true, true, "30", true)))
                .isPresent(), "dos bases");
        assertTrue(PresentacionUtil.errorDelConjunto(List.of(emp("Unidad", "1", true, true, true, "30", false), caja))
                .isPresent(), "base inactiva");
        assertTrue(PresentacionUtil.errorDelConjunto(List.of()).isPresent(), "vacío");
        // Una inactiva con datos viejos no impide guardar
        assertTrue(PresentacionUtil.errorDelConjunto(List.of(unidad, emp("Vieja", "12", false, true, true, null, false)))
                .isEmpty());
    }

    @Test
    void descripcionSugerida() {
        assertEquals("Caja x 24", PresentacionUtil.descripcionSugerida("Caja", new BigDecimal("24.00")));
        assertEquals("Unidad", PresentacionUtil.descripcionSugerida("Unidad", new BigDecimal("1.00")));
        assertEquals("Libra x 0.5", PresentacionUtil.descripcionSugerida("Libra", new BigDecimal("0.50")));
        assertNull(PresentacionUtil.descripcionSugerida(null, BigDecimal.TEN));
        assertNull(PresentacionUtil.descripcionSugerida("Caja", BigDecimal.ZERO));
    }

    @Test
    void mismaUnidadDistintoFactorSePermite() {
        com.maxsoft.application.modelo.Unidad paca = new com.maxsoft.application.modelo.Unidad();
        paca.setCodigo(7);
        ArticuloEmpaque paca12 = emp("Paca x 12", "12", false, true, true, "300", true);
        paca12.setUnidadEmpaque(paca);
        assertTrue(PresentacionUtil.mismaPresentacion(paca12, 7, new BigDecimal("12.00")));
        assertTrue(!PresentacionUtil.mismaPresentacion(paca12, 7, new BigDecimal("24")));
        assertTrue(!PresentacionUtil.mismaPresentacion(paca12, 8, new BigDecimal("12")));
    }

    @Test
    void resumenDePrecios() {
        PresentacionUtil.ResumenPrecios r = PresentacionUtil.resumenPrecios(new BigDecimal("24"),
                new BigDecimal("500"), new BigDecimal("600"), new BigDecimal("30"));
        assertEquals("RD$ 25.00 c/u · 16.7 % más barato que la unidad (RD$ 30.00) · ganancia RD$ 100.00 (16.7 % del precio)",
                r.texto());
        assertTrue(!r.alerta());
        // Por unidad más cara que la suelta
        assertTrue(PresentacionUtil.resumenPrecios(new BigDecimal("24"), null, new BigDecimal("800"),
                new BigDecimal("30")).alerta());
        // Pérdida
        PresentacionUtil.ResumenPrecios p = PresentacionUtil.resumenPrecios(BigDecimal.ONE, new BigDecimal("50"),
                new BigDecimal("40"), null);
        assertEquals("PÉRDIDA de RD$ 10.00", p.texto());
        assertTrue(p.alerta());
        assertEquals("", PresentacionUtil.resumenPrecios(BigDecimal.ONE, null, null, null).texto());
    }

    @Test
    void formatoDeTabla() {
        assertEquals("24", PresentacionUtil.factorTexto(new BigDecimal("24.00")));
        assertEquals("100", PresentacionUtil.factorTexto(new BigDecimal("100.00")));
        assertEquals("0.5", PresentacionUtil.factorTexto(new BigDecimal("0.50")));
        assertEquals("RD$ 1,250.00", PresentacionUtil.moneda(new BigDecimal("1250")));
        assertEquals("—", PresentacionUtil.moneda(null));
    }

    @Test
    void avisoDeVentaBajoCosto() {
        assertTrue(PresentacionUtil.advertencia(new BigDecimal("50"), new BigDecimal("40"), true).isPresent());
        assertTrue(PresentacionUtil.advertencia(new BigDecimal("50"), new BigDecimal("40"), false).isEmpty());
        assertTrue(PresentacionUtil.advertencia(new BigDecimal("50"), new BigDecimal("60"), true).isEmpty());
    }
}
