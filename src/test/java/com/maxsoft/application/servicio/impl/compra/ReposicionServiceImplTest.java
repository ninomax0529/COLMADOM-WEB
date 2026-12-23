package com.maxsoft.application.servicio.impl.compra;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.dto.ReposicionDTO;
import com.maxsoft.application.modelo.Articulo;
import com.maxsoft.application.modelo.ArticuloEmpaque;
import com.maxsoft.application.modelo.DetalleOrdendeDeCompra;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Reposición por punto de reorden: a quién se pide, en qué orden se lista y con qué costo. */
class ReposicionServiceImplTest {

    private static Articulo articulo(int codigo, String descripcion) {
        Articulo a = new Articulo();
        a.setCodigo(codigo);
        a.setDescripcion(descripcion);
        a.setHabilitado(true);
        return a;
    }

    private static ReposicionDTO fila(String suplidor, String articulo) {
        return new ReposicionDTO(articulo(1, articulo), null, suplidor != null ? 1 : null, suplidor, false,
                BigDecimal.ZERO, BigDecimal.ONE, BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.ONE, null);
    }

    @Test
    void elSuplidorPrincipalManda() {
        assertEquals(2, ReposicionServiceImpl.elegirSuplidor(2, 5));
        assertEquals(5, ReposicionServiceImpl.elegirSuplidor(null, 5)); // sin principal: el último
        assertNull(ReposicionServiceImpl.elegirSuplidor(null, null)); // nunca se compró: sin suplidor
    }

    private static ReposicionDTO.Opcion opcion(int proveedor, int prioridad, boolean habilitado, String costoUnidad) {
        return new ReposicionDTO.Opcion(proveedor, "S" + proveedor, prioridad, habilitado, null, BigDecimal.ONE,
                null, costoUnidad != null ? new BigDecimal(costoUnidad) : null, 3, null);
    }

    @Test
    void conElPrincipalDeshabilitadoSePasaAlAlterno() {
        assertEquals(1, ReposicionServiceImpl.elegirOpcion(List.of(opcion(1, 1, true, null),
                opcion(2, 2, true, null))).proveedor());
        assertEquals(2, ReposicionServiceImpl.elegirOpcion(List.of(opcion(1, 1, false, null),
                opcion(2, 2, true, null), opcion(3, 3, true, null))).proveedor());
        assertNull(ReposicionServiceImpl.elegirOpcion(List.of(opcion(1, 1, false, null)))); // todos deshabilitados
        assertNull(ReposicionServiceImpl.elegirOpcion(List.of()));
    }

    @Test
    void seRespetaElMinimoPorPedidoDelSuplidor() {
        // Hacen falta 2 cajas de 12; el suplidor vende mínimo 30 unidades → 3 cajas
        assertEquals(new BigDecimal("3"), ReposicionServiceImpl.ajustarAlMinimo(new BigDecimal("2"),
                new BigDecimal("12"), new BigDecimal("30")));
        // Lo que hace falta ya pasa el mínimo: no cambia
        assertEquals(new BigDecimal("5"), ReposicionServiceImpl.ajustarAlMinimo(new BigDecimal("5"),
                new BigDecimal("12"), new BigDecimal("30")));
        assertEquals(new BigDecimal("5"), ReposicionServiceImpl.ajustarAlMinimo(new BigDecimal("5"),
                BigDecimal.ONE, null));
        assertNull(ReposicionServiceImpl.ajustarAlMinimo(null, BigDecimal.ONE, BigDecimal.TEN));
    }

    @Test
    void costoNetoConElDescuentoDelSuplidor() {
        assertEquals(0, new BigDecimal("90").compareTo(
                ReposicionServiceImpl.costoNeto(new BigDecimal("100"), new BigDecimal("10"))));
        assertEquals(0, new BigDecimal("100").compareTo(ReposicionServiceImpl.costoNeto(new BigDecimal("100"), null)));
        assertNull(ReposicionServiceImpl.costoNeto(null, BigDecimal.TEN));
    }

    @Test
    void avisaSiOtroSuplidorLoVendioMasBarato() {
        ReposicionDTO r = new ReposicionDTO(articulo(1, "ARROZ"), null, 1, "S1", true, BigDecimal.ZERO,
                BigDecimal.ONE, BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.ONE, null,
                List.of(opcion(1, 1, true, "25"), opcion(2, 2, true, "22"), opcion(3, 3, true, "20"),
                        opcion(4, 4, false, "10"), opcion(5, 5, true, null)));
        // El más barato habilitado con compras reales (el 4 está deshabilitado; el 5 nunca vendió)
        assertEquals(3, r.masBarataQue(1).orElseThrow().proveedor());
        assertTrue(r.masBarataQue(3).isEmpty()); // ya es el más barato
        assertTrue(r.masBarataQue(5).isEmpty()); // sin costo propio no se compara
    }

    @Test
    void seOrdenaPorSuplidorYLosSinSuplidorAlFinal() {
        List<ReposicionDTO> l = new ArrayList<>(List.of(fila(null, "AZUCAR"), fila("Zeta", "ARROZ"),
                fila("alfa", "MANZANA"), fila("alfa", "CAFE")));
        l.sort(ReposicionServiceImpl.ORDEN);
        assertEquals(List.of("CAFE", "MANZANA", "ARROZ", "AZUCAR"),
                l.stream().map(r -> r.articulo().getDescripcion()).toList());
    }

    @Test
    void deNocheSoloSePideLoQueTieneSuplidorYPresentacion() {
        Articulo a = articulo(10, "ARROZ");
        ArticuloEmpaque caja = new ArticuloEmpaque();
        caja.setCodigo(5);
        caja.setArticulo(a);
        ReposicionDTO conTodo = new ReposicionDTO(a, caja, 3, "Distribuidora", true, BigDecimal.ZERO,
                BigDecimal.ONE, BigDecimal.TEN, BigDecimal.ZERO, new BigDecimal("2"), null);
        ReposicionDTO sinSuplidor = new ReposicionDTO(a, caja, null, null, false, BigDecimal.ZERO,
                BigDecimal.ONE, BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.ONE, null);
        ReposicionDTO sinPresentacion = new ReposicionDTO(a, null, 3, "Distribuidora", true, BigDecimal.ZERO,
                BigDecimal.ONE, BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.ONE, null);

        var lineas = ReposicionServiceImpl.lineasAutomaticas(List.of(conTodo, sinSuplidor, sinPresentacion));
        assertEquals(List.of(new com.maxsoft.application.servicio.interfaces.compra.ReposicionService.Linea(
                3, 10, 5, new BigDecimal("2"))), lineas);
    }

    @Test
    void laReposicionAutomaticaCorreUnaVezAlDia() {
        java.time.LocalDate hoy = java.time.LocalDate.of(2026, 12, 22);
        assertEquals(false, ReposicionAutomatica.yaCorrioHoy(null, hoy));
        assertEquals(false, ReposicionAutomatica.yaCorrioHoy(hoy.minusDays(1).atTime(2, 30), hoy));
        assertEquals(true, ReposicionAutomatica.yaCorrioHoy(hoy.atTime(2, 30), hoy));
    }

    @Test
    void laLineaVaAlCostoActualDeLaPresentacion() {
        Articulo a = articulo(10, "ARROZ");
        a.setPrecioCompra(new BigDecimal("30"));
        ArticuloEmpaque caja = new ArticuloEmpaque();
        caja.setCodigo(1);
        caja.setArticulo(a);
        caja.setFactorConversion(new BigDecimal("12"));
        DetalleOrdendeDeCompra d = ReposicionServiceImpl.linea(a, caja, new BigDecimal("2"));
        assertEquals(new BigDecimal("360.00"), d.getPrecioUnitario()); // 30 × 12
        assertEquals(new BigDecimal("2"), d.getCantidad());

        a.setPrecioCompra(null); // nunca se compró: costo 0
        assertEquals(0, BigDecimal.ZERO.compareTo(
                ReposicionServiceImpl.linea(a, caja, BigDecimal.ONE).getPrecioUnitario()));
    }
}
