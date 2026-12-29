package com.maxsoft.application.servicio.impl.cxc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.modelo.Articulo;
import com.maxsoft.application.modelo.DetalleFacturaDeVenta;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DevolucionVentaTotalTest {

    private static final int DEPOSITO = 900;
    private static final Set<Integer> DEPOSITOS = Set.of(DEPOSITO);

    private static DetalleFacturaDeVenta linea(int articulo, String cantidad, String total, String devuelta) {
        DetalleFacturaDeVenta d = new DetalleFacturaDeVenta();
        d.setArticulo(new Articulo(articulo));
        d.setCantidad(new BigDecimal(cantidad));
        d.setTotal(new BigDecimal(total));
        d.setCantidadDevuelta(devuelta != null ? new BigDecimal(devuelta) : null);
        return d;
    }

    @Test
    void elDepositoNoImpideLaDevolucionTotal() {
        DetalleFacturaDeVenta refresco = linea(1, "6", "300", "6");
        DetalleFacturaDeVenta deposito = linea(DEPOSITO, "6", "60", null);
        assertTrue(FacturaDeVentaServiceImpl.esDevolucionTotal(List.of(refresco, deposito), DEPOSITOS));
    }

    @Test
    void conMercanciaPendienteNoEsTotal() {
        DetalleFacturaDeVenta refresco = linea(1, "6", "300", "6");
        DetalleFacturaDeVenta pan = linea(2, "2", "20", "1");
        DetalleFacturaDeVenta deposito = linea(DEPOSITO, "6", "60", null);
        assertFalse(FacturaDeVentaServiceImpl.esDevolucionTotal(List.of(refresco, pan, deposito), DEPOSITOS));
        // Solo depósito (sin mercancía) no es una devolución
        assertFalse(FacturaDeVentaServiceImpl.esDevolucionTotal(List.of(deposito), DEPOSITOS));
    }

    @Test
    void sinDepositosSigueFuncionando() {
        assertTrue(FacturaDeVentaServiceImpl.esDevolucionTotal(List.of(linea(1, "2", "20", "2")), Set.of()));
        assertFalse(FacturaDeVentaServiceImpl.esDevolucionTotal(List.of(linea(1, "2", "20", null)), Set.of()));
    }

    @Test
    void devuelveLoQueQuedaDelDeposito() {
        DetalleFacturaDeVenta refresco = linea(1, "6", "300", "6");
        DetalleFacturaDeVenta deposito = linea(DEPOSITO, "6", "60", "2"); // ya se devolvieron 2
        BigDecimal monto = FacturaDeVentaServiceImpl.devolverDepositos(List.of(refresco, deposito), DEPOSITOS);
        assertEquals(0, new BigDecimal("40").compareTo(monto));
        assertEquals(0, new BigDecimal("6").compareTo(deposito.getCantidadDevuelta()));
        assertEquals(0, new BigDecimal("6").compareTo(refresco.getCantidadDevuelta())); // la mercancía no cambia

        // Una segunda vez ya no queda nada
        assertEquals(0, BigDecimal.ZERO.compareTo(
                FacturaDeVentaServiceImpl.devolverDepositos(List.of(refresco, deposito), DEPOSITOS)));
    }
}
