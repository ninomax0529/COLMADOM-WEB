package com.maxsoft.application.reporte.compra;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.dto.OrdenCompraResumenDTO;
import com.maxsoft.application.modelo.Articulo;
import com.maxsoft.application.modelo.DetalleOrdendeDeCompra;
import com.maxsoft.application.modelo.OrdenDeCompra;
import com.maxsoft.application.modelo.Proveedor;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import org.junit.jupiter.api.Test;

class OrdenCompraPdfTest {

    @Test
    void generaElPdfConDatosIncompletos() {
        Proveedor p = new Proveedor(1);
        p.setNombre("Distribuidora");
        OrdenDeCompra o = new OrdenDeCompra();
        o.setCodigo(12);
        o.setNumero("OC-000012");
        o.setProveedor(p);
        o.setFecha(new Date());
        o.setTotal(new BigDecimal("118"));
        o.setAnulada(true);

        Articulo a = new Articulo();
        a.setCodigo(10);
        DetalleOrdendeDeCompra d = new DetalleOrdendeDeCompra();
        d.setArticulo(a);
        d.setDescripcionArticulo("ARROZ");
        d.setCantidad(new BigDecimal("2"));
        DetalleOrdendeDeCompra vieja = new DetalleOrdendeDeCompra(); // línea vieja casi vacía

        byte[] pdf = OrdenCompraPdf.generar(o, List.of(d, vieja), null);

        assertTrue(pdf.length > 500);
        assertEquals("%PDF", new String(pdf, 0, 4, StandardCharsets.US_ASCII));
    }

    @Test
    void estadosDelResumen() {
        assertTrue(resumen("PENDIENTE", "NO", false).esPendiente());
        assertTrue(resumen("PARCIAL", "NO", false).esParcial());
        assertTrue(resumen("PENDIENTE", "SI", false).esCompletada()); // orden vieja marcada completada
        var anulada = resumen("PARCIAL", "NO", true);
        assertTrue(anulada.esAnulada() && !anulada.esParcial() && !anulada.esPendiente());
        assertEquals("#7", new OrdenCompraResumenDTO(7, null, null, null, null, null, null, null, null, null,
                null, null, null, null).numeroVisible());
        assertTrue(!resumen("PENDIENTE", "NO", false).esReposicion());
        assertTrue(new OrdenCompraResumenDTO(1, "OC-000001", 1, "X", new Date(), null, "PENDIENTE", "NO", false,
                null, BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ONE, "REPOSICION").esReposicion());
    }

    private static OrdenCompraResumenDTO resumen(String estado, String completada, boolean anulada) {
        return new OrdenCompraResumenDTO(1, "OC-000001", 1, "X", new Date(), null, estado, completada, anulada,
                null, BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ONE, "MANUAL");
    }
}
