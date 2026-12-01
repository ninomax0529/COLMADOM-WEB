package com.maxsoft.application.inventario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.maxsoft.application.modelo.ArticuloEmpaque;
import com.maxsoft.application.util.EtiquetaUtil;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class EtiquetaUtilTest {

    @Test
    void unaEtiquetaPorPresentacionRecibida() {
        assertEquals(24, EtiquetaUtil.etiquetasPorRecibido(new BigDecimal("24"), 1000));
        assertEquals(3, EtiquetaUtil.etiquetasPorRecibido(new BigDecimal("2.5"), 1000));
        assertEquals(1, EtiquetaUtil.etiquetasPorRecibido(new BigDecimal("0.25"), 1000));
    }

    @Test
    void nuncaMenosDeUnaNiMasDelMaximo() {
        assertEquals(1, EtiquetaUtil.etiquetasPorRecibido(null, 1000));
        assertEquals(1, EtiquetaUtil.etiquetasPorRecibido(BigDecimal.ZERO, 1000));
        assertEquals(1000, EtiquetaUtil.etiquetasPorRecibido(new BigDecimal("5000"), 1000));
    }

    private static ArticuloEmpaque empaque(int codigo, String factor, Boolean seVende, Boolean activo, Boolean base) {
        ArticuloEmpaque ae = new ArticuloEmpaque();
        ae.setCodigo(codigo);
        ae.setFactorConversion(new BigDecimal(factor));
        ae.setSeVendeEn(seVende);
        ae.setEstado(activo);
        ae.setEsEmpaqueBase(base);
        return ae;
    }

    @Test
    void paqueteSeEtiquetaConLaUnidadQueSeVende() {
        ArticuloEmpaque unidad = empaque(87, "1.00", true, true, true);
        ArticuloEmpaque paquete = empaque(88, "20.00", true, true, false);
        assertSame(unidad, EtiquetaUtil.presentacionDeVenta(paquete, List.of(paquete, unidad)));
    }

    @Test
    void sueltaALaVentaSeQuedaIgual() {
        ArticuloEmpaque libra = empaque(83, "1", true, true, true);
        assertSame(libra, EtiquetaUtil.presentacionDeVenta(libra, List.of(libra)));
    }

    @Test
    void prefiereLaBaseYSaltaLasQueNoSeVenden() {
        ArticuloEmpaque caja = empaque(1, "10", true, true, false);
        ArticuloEmpaque sueltaInactiva = empaque(2, "1", true, false, false);
        ArticuloEmpaque sueltaNoSeVende = empaque(3, "1", false, true, false);
        ArticuloEmpaque otraSuelta = empaque(4, "1", true, true, false);
        ArticuloEmpaque base = empaque(5, "1", true, true, true);
        assertSame(base, EtiquetaUtil.presentacionDeVenta(caja,
                List.of(caja, sueltaInactiva, sueltaNoSeVende, otraSuelta, base)));
        assertSame(otraSuelta, EtiquetaUtil.presentacionDeVenta(caja,
                List.of(caja, sueltaInactiva, otraSuelta)));
    }

    @Test
    void sinSueltaALaVentaDevuelveNull() {
        ArticuloEmpaque caja = empaque(1, "10", true, true, false);
        ArticuloEmpaque sueltaNoSeVende = empaque(2, "1", false, true, true);
        assertNull(EtiquetaUtil.presentacionDeVenta(caja, List.of(caja, sueltaNoSeVende)));
    }

    @Test
    void sumarRespetaElMaximo() {
        assertEquals(30, EtiquetaUtil.sumar(10, 20, 1000));
        assertEquals(1000, EtiquetaUtil.sumar(900, 200, 1000));
    }
}
