package com.maxsoft.application.reporte.compra;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.modelo.Articulo;
import com.maxsoft.application.modelo.DetalleFacturaDeCompra;
import com.maxsoft.application.modelo.DetalleReciboDeEgreso;
import com.maxsoft.application.modelo.FacturaDeCompra;
import com.maxsoft.application.modelo.Proveedor;
import com.maxsoft.application.modelo.ReciboDeEgreso;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import org.junit.jupiter.api.Test;

class FacturaCompraPdfTest {

    @Test
    void generaElPdfConPagosYDatosIncompletos() {
        Proveedor p = new Proveedor(7);
        p.setNombre("Comserva, SRL");
        p.setRnc("109011002");
        FacturaDeCompra f = new FacturaDeCompra();
        f.setCodigo(45);
        f.setNumeroFactura("F-0045");
        f.setNcf("B0100000012");
        f.setProveedor(p);
        f.setFecha(new Date());
        f.setSubTotal(new BigDecimal("1000"));
        f.setTotalItbis(new BigDecimal("180"));
        f.setTotal(new BigDecimal("1180"));
        f.setTotalPagado(new BigDecimal("500"));
        f.setTotalPendiente(new BigDecimal("680"));

        Articulo a = new Articulo();
        a.setCodigo(10);
        DetalleFacturaDeCompra d = new DetalleFacturaDeCompra();
        d.setArticulo(a);
        d.setDescripcionArticulo("ARROZ SELECTO");
        d.setCantidad(new BigDecimal("10"));
        d.setPrecioUnitario(new BigDecimal("100"));
        d.setTotalDescuento(new BigDecimal("20"));
        DetalleFacturaDeCompra vieja = new DetalleFacturaDeCompra(); // línea vieja casi vacía

        ReciboDeEgreso r = new ReciboDeEgreso();
        r.setCodigo(3);
        r.setFecha(new Date());
        DetalleReciboDeEgreso pago = new DetalleReciboDeEgreso();
        pago.setReciboEgreso(r);
        pago.setTotal(new BigDecimal("500"));
        pago.setBalancePendienteDespues(new BigDecimal("680"));

        byte[] pdf = FacturaCompraPdf.generar(f, List.of(d, vieja), List.of(pago), null, "admin");
        assertTrue(pdf.length > 500);
        assertEquals("%PDF", new String(pdf, 0, 4, StandardCharsets.US_ASCII));

        f.setAnulada(true); // anulada y sin pagos tampoco falla
        assertEquals("%PDF", new String(FacturaCompraPdf.generar(f, List.of(d), List.of(), null, null), 0, 4,
                StandardCharsets.US_ASCII));
    }
}
