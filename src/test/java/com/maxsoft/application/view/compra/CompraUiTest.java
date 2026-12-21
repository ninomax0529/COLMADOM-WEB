package com.maxsoft.application.view.compra;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.modelo.Articulo;
import com.maxsoft.application.modelo.ArticuloEmpaque;
import com.maxsoft.application.view.compra.CompraUi.Escaneo;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class CompraUiTest {

    @Test
    void leeElCodigoYLaCantidad() {
        assertNull(Escaneo.leer("  "));
        assertEquals(new Escaneo("7501031311309", BigDecimal.ONE), Escaneo.leer(" 7501031311309 "));
        var doce = Escaneo.leer("12*7501031311309");
        assertEquals("7501031311309", doce.codigo());
        assertEquals(0, new BigDecimal("12").compareTo(doce.cantidad()));
        assertEquals(0, new BigDecimal("2.5").compareTo(Escaneo.leer("2,5*123").cantidad()));
        assertNull(Escaneo.leer("abc*123").cantidad()); // cantidad no válida
        assertNull(Escaneo.leer("0*123").cantidad());
        assertNull(Escaneo.leer("5*"));
    }

    @Test
    void variacionDelCosto() {
        assertEquals(new BigDecimal("25.0"), CompraUi.variacionCosto(new BigDecimal("125"), new BigDecimal("100")));
        assertEquals(new BigDecimal("-10.0"), CompraUi.variacionCosto(new BigDecimal("90"), new BigDecimal("100")));
        assertNull(CompraUi.variacionCosto(new BigDecimal("90"), null)); // nunca se compró
        assertNull(CompraUi.variacionCosto(new BigDecimal("90"), BigDecimal.ZERO));

        assertEquals("▲ +25 %", CompraUi.textoVariacion(new BigDecimal("25.0")));
        assertEquals("▼ -10 %", CompraUi.textoVariacion(new BigDecimal("-10.0")));
        assertEquals("=", CompraUi.textoVariacion(new BigDecimal("0.0")));
        assertEquals("—", CompraUi.textoVariacion(null));

        assertTrue(CompraUi.esVariacionGrande(new BigDecimal("900.0"))); // 100 digitado como 1000
        assertTrue(CompraUi.esVariacionGrande(new BigDecimal("-50.0")));
        assertFalse(CompraUi.esVariacionGrande(new BigDecimal("49.9")));
        assertFalse(CompraUi.esVariacionGrande(null));
    }

    @Test
    void costoActualDeLaPresentacion() {
        Articulo a = new Articulo();
        a.setPrecioCompra(new BigDecimal("10.555"));
        ArticuloEmpaque caja = new ArticuloEmpaque();
        assertEquals(new BigDecimal("126.66"), CompraUi.costoActual(a, caja, new BigDecimal("12"))); // del artículo × 12
        caja.setPrecioCompra(new BigDecimal("120"));
        assertEquals(new BigDecimal("120"), CompraUi.costoActual(a, caja, new BigDecimal("12"))); // el suyo
        assertNull(CompraUi.costoActual(new Articulo(), new ArticuloEmpaque(), BigDecimal.ONE)); // nunca se compró
        assertEquals(BigDecimal.ONE, CompraUi.factor(null));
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
        assertNull(CompraUi.problemaParaComprar(e));

        e.setSeCompraEn(false);
        assertTrue(CompraUi.problemaParaComprar(e).contains("compras"));
        e.setSeCompraEn(true);
        e.setEstado(false);
        assertTrue(CompraUi.problemaParaComprar(e).contains("inactiva"));
        e.setEstado(true);
        a.setHabilitado(false);
        assertTrue(CompraUi.problemaParaComprar(e).contains("deshabilitado"));
        assertTrue(CompraUi.problemaParaComprar(null) != null);
    }
}
