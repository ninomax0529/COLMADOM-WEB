package com.maxsoft.application.servicio.impl.compra;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.modelo.Articulo;
import com.maxsoft.application.modelo.ArticuloEmpaque;
import com.maxsoft.application.modelo.DetalleOrdendeDeCompra;
import com.maxsoft.application.modelo.OrdenDeCompra;
import com.maxsoft.application.modelo.Proveedor;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import org.junit.jupiter.api.Test;

/** La orden nueva se valida y sus montos se recalculan en el servicio. */
class OrdenDeCompraServiceImplTest {

    private static Articulo articulo(int codigo) {
        Articulo a = new Articulo();
        a.setCodigo(codigo);
        a.setDescripcion("ARROZ " + codigo);
        a.setHabilitado(true);
        return a;
    }

    private static ArticuloEmpaque empaque(int codigo, Articulo a, String factor) {
        ArticuloEmpaque e = new ArticuloEmpaque();
        e.setCodigo(codigo);
        e.setArticulo(a);
        e.setEstado(true);
        e.setFactorConversion(new BigDecimal(factor));
        return e;
    }

    private static DetalleOrdendeDeCompra linea(Articulo a, ArticuloEmpaque e, String cantidad, String precio,
            String porcItbis) {
        DetalleOrdendeDeCompra d = new DetalleOrdendeDeCompra();
        d.setArticulo(a);
        d.setArticuloEmpaque(e);
        d.setCantidad(new BigDecimal(cantidad));
        d.setPrecioUnitario(new BigDecimal(precio));
        d.setImpuesto(porcItbis != null ? new BigDecimal(porcItbis) : null);
        // Montos falsos de la pantalla: el servicio los recalcula
        d.setSubTotal(new BigDecimal("1"));
        d.setItbis(new BigDecimal("1"));
        d.setTotal(new BigDecimal("1"));
        return d;
    }

    private static OrdenDeCompra orden(DetalleOrdendeDeCompra... lineas) {
        Proveedor p = new Proveedor(1);
        p.setNombre("Distribuidora");
        p.setHabilitado(true);
        OrdenDeCompra o = new OrdenDeCompra();
        o.setProveedor(p);
        o.setFecha(new Date());
        o.setDetalleOrdendeDeCompraCollection(new ArrayList<>(List.of(lineas)));
        return o;
    }

    @Test
    void recalculaLineasYTotales() {
        Articulo a = articulo(10);
        DetalleOrdendeDeCompra caja = linea(a, empaque(1, a, "12"), "3", "100", "18");
        DetalleOrdendeDeCompra unidad = linea(a, empaque(2, a, "1"), "5", "9.99", null); // exento
        OrdenDeCompra o = orden(caja, unidad);

        OrdenDeCompraServiceImpl.prepararNueva(o);

        assertEquals(new BigDecimal("300.00"), caja.getSubTotal());
        assertEquals(new BigDecimal("54.00"), caja.getItbis());
        assertEquals(0, new BigDecimal("36").compareTo(caja.getCantidadFisicaBase()));
        assertEquals(0, new BigDecimal("3").compareTo(caja.getPendiente()));
        assertEquals(0, BigDecimal.ZERO.compareTo(caja.getCantidadRecibida()));
        assertSame(o, caja.getOrdenDeCompra());

        assertEquals(new BigDecimal("49.95"), unidad.getTotal());
        assertEquals(new BigDecimal("349.95"), o.getSubtotal());
        assertEquals(new BigDecimal("54.00"), o.getTotalItbis());
        assertEquals(new BigDecimal("403.95"), o.getTotal());
        assertEquals("PENDIENTE", o.getEstado());
        assertEquals("Distribuidora", o.getNombreProveedor());
    }

    @Test
    void rechazaLoQueNoSePuedePedir() {
        Articulo a = articulo(10);
        ArticuloEmpaque e = empaque(1, a, "1");

        assertThrows(IllegalArgumentException.class, () -> OrdenDeCompraServiceImpl.prepararNueva(orden()));
        assertThrows(IllegalArgumentException.class,
                () -> OrdenDeCompraServiceImpl.prepararNueva(orden(linea(a, e, "0", "10", "18"))));
        assertThrows(IllegalArgumentException.class,
                () -> OrdenDeCompraServiceImpl.prepararNueva(orden(linea(a, e, "1", "-1", "18"))));
        assertThrows(IllegalArgumentException.class,
                () -> OrdenDeCompraServiceImpl.prepararNueva(orden(linea(a, e, "1", "10", "150"))));
        // La misma presentación dos veces
        var ex = assertThrows(IllegalArgumentException.class, () -> OrdenDeCompraServiceImpl.prepararNueva(
                orden(linea(a, e, "1", "10", "18"), linea(a, e, "2", "10", "18"))));
        assertTrue(ex.getMessage().contains("dos veces"));
        // Presentación de otro artículo
        Articulo otro = articulo(11);
        assertThrows(IllegalArgumentException.class, () -> OrdenDeCompraServiceImpl.prepararNueva(
                orden(linea(a, empaque(3, otro, "1"), "1", "10", "18"))));

        a.setHabilitado(false);
        assertThrows(IllegalArgumentException.class,
                () -> OrdenDeCompraServiceImpl.prepararNueva(orden(linea(a, e, "1", "10", "18"))));
    }

    @Test
    void cantidadSugerida() {
        BigDecimal uno = BigDecimal.ONE;
        // Existencia 4, mínimo 5, máximo 9: faltan 5 unidades → 5
        assertEquals(new BigDecimal("5"), OrdenDeCompraServiceImpl.cantidadSugerida(
                new BigDecimal("4"), new BigDecimal("5"), new BigDecimal("9"), BigDecimal.ZERO, uno));
        // En cajas de 12 se redondea hacia arriba: 1 caja
        assertEquals(new BigDecimal("1"), OrdenDeCompraServiceImpl.cantidadSugerida(
                new BigDecimal("4"), new BigDecimal("5"), new BigDecimal("9"), BigDecimal.ZERO, new BigDecimal("12")));
        // Con lo que viene en camino ya pasa del mínimo: no se pide
        assertNull(OrdenDeCompraServiceImpl.cantidadSugerida(
                new BigDecimal("4"), new BigDecimal("5"), new BigDecimal("9"), new BigDecimal("2"), uno));
        // Sobre el mínimo, o sin mínimo: no se pide
        assertNull(OrdenDeCompraServiceImpl.cantidadSugerida(new BigDecimal("6"), new BigDecimal("5"),
                new BigDecimal("9"), null, uno));
        assertNull(OrdenDeCompraServiceImpl.cantidadSugerida(BigDecimal.ZERO, null, new BigDecimal("9"), null, uno));
        // Existencia negativa cuenta como 0; sin máximo se lleva al mínimo
        assertEquals(new BigDecimal("8"), OrdenDeCompraServiceImpl.cantidadSugerida(
                new BigDecimal("-3"), new BigDecimal("8"), null, null, uno));
        // Justo en el mínimo y sin máximo: al menos una
        assertEquals(new BigDecimal("1"), OrdenDeCompraServiceImpl.cantidadSugerida(
                new BigDecimal("8"), new BigDecimal("8"), null, null, uno));
    }

    @Test
    void presentacionQueEntregaElSuplidor() {
        Articulo a = articulo(10);
        ArticuloEmpaque unidad = empaque(1, a, "1");
        unidad.setSeCompraEn(true);
        unidad.setEsEmpaqueBase(true);
        ArticuloEmpaque caja = empaque(2, a, "12");
        caja.setSeCompraEn(true);
        assertSame(caja, OrdenDeCompraServiceImpl.presentacionDeCompra(List.of(unidad, caja), 2));
        caja.setEstado(false); // la última ya no está activa: la base
        assertSame(unidad, OrdenDeCompraServiceImpl.presentacionDeCompra(List.of(unidad, caja), 2));
        unidad.setSeCompraEn(false);
        assertNull(OrdenDeCompraServiceImpl.presentacionDeCompra(List.of(unidad, caja), 2));
    }

    @Test
    void conSuplidorPrincipalSoloSeLeSugiereAEse() {
        Articulo a = articulo(10);
        assertTrue(OrdenDeCompraServiceImpl.leTocaAlSuplidor(a, 1)); // sin principal: a cualquiera
        a.setProveedorPrincipal(2);
        assertTrue(OrdenDeCompraServiceImpl.leTocaAlSuplidor(a, 2));
        assertTrue(!OrdenDeCompraServiceImpl.leTocaAlSuplidor(a, 1));
    }

    @Test
    void conListaDeSuplidoresSeLeSugiereATodosLosDeLaLista() {
        Articulo a = articulo(10);
        a.setProveedorPrincipal(2);
        assertTrue(OrdenDeCompraServiceImpl.leTocaAlSuplidor(a, 2, List.of(2, 5))); // principal
        assertTrue(OrdenDeCompraServiceImpl.leTocaAlSuplidor(a, 5, List.of(2, 5))); // alterno
        assertTrue(!OrdenDeCompraServiceImpl.leTocaAlSuplidor(a, 7, List.of(2, 5))); // no está en la lista
    }

    @Test
    void soloSeEditaLaOrdenPendienteSinNadaRecibido() {
        Articulo a = articulo(10);
        DetalleOrdendeDeCompra l = linea(a, empaque(1, a, "1"), "5", "10", "18");
        l.setCantidadRecibida(BigDecimal.ZERO);
        OrdenDeCompra o = orden(l);
        o.setNumero("OC-000012");
        o.setEstado("PENDIENTE");
        OrdenDeCompraServiceImpl.exigirEditable(o);

        l.setCantidadRecibida(BigDecimal.ONE); // una recepción anulada que no devolvió todo, por ejemplo
        assertThrows(IllegalStateException.class, () -> OrdenDeCompraServiceImpl.exigirEditable(o));
        l.setCantidadRecibida(BigDecimal.ZERO);
        o.setEstado("PARCIAL");
        assertThrows(IllegalStateException.class, () -> OrdenDeCompraServiceImpl.exigirEditable(o));
        o.setEstado("PENDIENTE");
        o.setAnulada(true);
        var ex = assertThrows(IllegalStateException.class, () -> OrdenDeCompraServiceImpl.exigirEditable(o));
        assertTrue(ex.getMessage().contains("anulada"));
    }

    @Test
    void numeroConsecutivo() {
        assertEquals("OC-000012", OrdenDeCompraServiceImpl.numero(12));
        assertEquals("OC-1234567", OrdenDeCompraServiceImpl.numero(1234567));
    }
}
