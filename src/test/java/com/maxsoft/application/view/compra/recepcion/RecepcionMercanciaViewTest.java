package com.maxsoft.application.view.compra.recepcion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.modelo.Articulo;
import com.maxsoft.application.modelo.ArticuloEmpaque;
import com.maxsoft.application.modelo.DetalleRecepcionMercancia;
import java.math.BigDecimal;
import java.time.LocalDate;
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
        assertEquals(new BigDecimal("25.0"), LineaRecepcion.variacionCosto(new BigDecimal("125"), new BigDecimal("100")));
        assertEquals(new BigDecimal("-10.0"), LineaRecepcion.variacionCosto(new BigDecimal("90"), new BigDecimal("100")));
        assertNull(LineaRecepcion.variacionCosto(new BigDecimal("90"), null)); // nunca se compró
        assertNull(LineaRecepcion.variacionCosto(new BigDecimal("90"), BigDecimal.ZERO));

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

    private static DetalleRecepcionMercancia detalle(String cantidad, String precio, String factor) {
        Articulo a = new Articulo();
        a.setDescripcion("SALSA");
        DetalleRecepcionMercancia d = new DetalleRecepcionMercancia();
        d.setArticulo(a);
        d.setDescripcionArticulo("SALSA");
        d.setCantidadRecibida(new BigDecimal(cantidad));
        d.setPrecioUnitario(new BigDecimal(precio));
        d.setFactorConversion(factor != null ? new BigDecimal(factor) : null);
        return d;
    }

    @Test
    void laLineaCalculaSusMontos() {
        // 3 cajas de 12 a 100 con 18 %: 300 + 54 = 354, 36 unidades base
        LineaRecepcion l = LineaRecepcion.manual(detalle("3", "100", "12"), new BigDecimal("18"), new BigDecimal("80"));
        assertEquals(0, new BigDecimal("36").compareTo(l.detalle().getCantidadFisicaBase()));
        assertEquals(new BigDecimal("300.00"), l.detalle().getSubTotal());
        assertEquals(new BigDecimal("54.00"), l.detalle().getItbis());
        assertEquals(new BigDecimal("354.00"), l.detalle().getTotal());
        assertEquals(new BigDecimal("25.0"), l.variacion());
        assertFalse(l.esDeOrden());

        l.setItbisPorc(null); // exento
        l.calcular();
        assertEquals(new BigDecimal("300.00"), l.detalle().getTotal());

        // Sin factor cuenta como 1
        assertEquals(BigDecimal.ONE, LineaRecepcion.manual(detalle("1", "5", null), null, null).factor());
    }

    @Test
    void problemasDeLaLinea() {
        assertNull(RecepcionMercanciaView.problemaDeLinea(
                LineaRecepcion.manual(detalle("2", "10", "1"), BigDecimal.ZERO, null)));
        var cero = RecepcionMercanciaView.problemaDeLinea(
                LineaRecepcion.manual(detalle("0", "10", "1"), BigDecimal.ZERO, null));
        assertTrue(cero.mensaje().contains("mayor que cero"));
        assertFalse(cero.grave()); // aviso amarillo

        LineaRecepcion deOrden = LineaRecepcion.deOrden(detalle("6", "10", "1"), BigDecimal.ZERO, null,
                new BigDecimal("5"), null);
        assertTrue(deOrden.esDeOrden());
        assertEquals(0, BigDecimal.ZERO.compareTo(deOrden.recibidaOc()));
        var demas = RecepcionMercanciaView.problemaDeLinea(deOrden);
        assertTrue(demas.mensaje().contains("pendiente"));
        assertTrue(demas.grave()); // aviso rojo

        // Línea de la orden en 0: no llegó, no es un error (no entra y sigue pendiente)
        LineaRecepcion noLlego = LineaRecepcion.deOrden(detalle("0", "10", "1"), BigDecimal.ZERO, null,
                new BigDecimal("5"), null);
        assertFalse(noLlego.seRecibe());
        assertNull(RecepcionMercanciaView.problemaDeLinea(noLlego));

        DetalleRecepcionMercancia vencido = detalle("1", "10", "1");
        vencido.setFechaVencimientoLote(LocalDate.now().minusDays(1));
        var lote = RecepcionMercanciaView.problemaDeLinea(LineaRecepcion.manual(vencido, BigDecimal.ZERO, null));
        assertTrue(lote.mensaje().contains("vencido"));
        assertTrue(lote.grave());
    }
}
