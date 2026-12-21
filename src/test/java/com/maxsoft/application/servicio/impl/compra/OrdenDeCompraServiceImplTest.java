package com.maxsoft.application.servicio.impl.compra;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
    void numeroConsecutivo() {
        assertEquals("OC-000012", OrdenDeCompraServiceImpl.numero(12));
        assertEquals("OC-1234567", OrdenDeCompraServiceImpl.numero(1234567));
    }
}
