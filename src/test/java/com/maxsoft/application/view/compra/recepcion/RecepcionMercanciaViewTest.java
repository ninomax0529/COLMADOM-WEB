package com.maxsoft.application.view.compra.recepcion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.modelo.Articulo;
import com.maxsoft.application.modelo.ArticuloEmpaque;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class RecepcionMercanciaViewTest {

    @Test
    void leeElCodigoYLaCantidad() {
        assertNull(RecepcionMercanciaView.Escaneo.leer("  "));
        assertEquals(new RecepcionMercanciaView.Escaneo("7501031311309", BigDecimal.ONE),
                RecepcionMercanciaView.Escaneo.leer(" 7501031311309 "));
        var doce = RecepcionMercanciaView.Escaneo.leer("12*7501031311309");
        assertEquals("7501031311309", doce.codigo());
        assertEquals(0, new BigDecimal("12").compareTo(doce.cantidad()));
        assertEquals(0, new BigDecimal("2.5").compareTo(RecepcionMercanciaView.Escaneo.leer("2,5*123").cantidad()));
        assertNull(RecepcionMercanciaView.Escaneo.leer("abc*123").cantidad()); // cantidad no válida
        assertNull(RecepcionMercanciaView.Escaneo.leer("0*123").cantidad());
        assertNull(RecepcionMercanciaView.Escaneo.leer("5*"));
    }

    @Test
    void variacionDelCosto() {
        assertEquals(new BigDecimal("25.0"), RecepcionMercanciaView.variacionCosto(new BigDecimal("125"), new BigDecimal("100")));
        assertEquals(new BigDecimal("-10.0"), RecepcionMercanciaView.variacionCosto(new BigDecimal("90"), new BigDecimal("100")));
        assertNull(RecepcionMercanciaView.variacionCosto(new BigDecimal("90"), null)); // nunca se compró
        assertNull(RecepcionMercanciaView.variacionCosto(new BigDecimal("90"), BigDecimal.ZERO));

        assertEquals("▲ +25 %", RecepcionMercanciaView.textoVariacion(new BigDecimal("25.0")));
        assertEquals("▼ -10 %", RecepcionMercanciaView.textoVariacion(new BigDecimal("-10.0")));
        assertEquals("=", RecepcionMercanciaView.textoVariacion(new BigDecimal("0.0")));
        assertEquals("—", RecepcionMercanciaView.textoVariacion(null));

        assertTrue(RecepcionMercanciaView.esVariacionGrande(new BigDecimal("900.0"))); // 100 digitado como 1000
        assertTrue(RecepcionMercanciaView.esVariacionGrande(new BigDecimal("-50.0")));
        assertFalse(RecepcionMercanciaView.esVariacionGrande(new BigDecimal("49.9")));
        assertFalse(RecepcionMercanciaView.esVariacionGrande(null));
    }

    @Test
    void soloPresentacionesDeCompraActivas() {
        Articulo a = new Articulo();
        a.setDescripcion("ARROZ");
        a.setHabilitado(true);
        ArticuloEmpaque e = new ArticuloEmpaque();
        e.setArticulo(a);
        e.setEstado(true);
        e.setSeCompraEn(true);
        assertNull(RecepcionMercanciaView.problemaParaComprar(e));

        e.setSeCompraEn(false);
        assertTrue(RecepcionMercanciaView.problemaParaComprar(e).contains("compras"));
        e.setSeCompraEn(true);
        e.setEstado(false);
        assertTrue(RecepcionMercanciaView.problemaParaComprar(e).contains("inactiva"));
        e.setEstado(true);
        a.setHabilitado(false);
        assertTrue(RecepcionMercanciaView.problemaParaComprar(e).contains("deshabilitado"));
        assertTrue(RecepcionMercanciaView.problemaParaComprar(null) != null);
    }
}
