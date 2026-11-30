package com.maxsoft.application.inventario;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.maxsoft.application.util.EtiquetaUtil;
import java.math.BigDecimal;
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

    @Test
    void sumarRespetaElMaximo() {
        assertEquals(30, EtiquetaUtil.sumar(10, 20, 1000));
        assertEquals(1000, EtiquetaUtil.sumar(900, 200, 1000));
    }
}
