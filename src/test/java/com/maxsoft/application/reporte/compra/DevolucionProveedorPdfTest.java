package com.maxsoft.application.reporte.compra;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.modelo.DetalleDevolucionProveedor;
import com.maxsoft.application.modelo.DevolucionProveedor;
import com.maxsoft.application.modelo.Proveedor;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class DevolucionProveedorPdfTest {

    private static DevolucionProveedor devolucion(String tipo) {
        Proveedor p = new Proveedor(7);
        p.setNombre("Comserva");
        DevolucionProveedor d = new DevolucionProveedor();
        d.setCodigo(33);
        d.setProveedor(p);
        d.setFecha(LocalDateTime.now());
        d.setTipoLiquidacion(tipo);
        d.setMotivo(DevolucionProveedor.MOTIVO_VENCIDO);
        d.setSubTotal(new BigDecimal("1500"));
        d.setItbis(new BigDecimal("270"));
        d.setTotal(new BigDecimal("1770"));
        d.setCreditoAplicado(new BigDecimal("1000"));
        d.setCreditoDisponible(new BigDecimal("770"));
        return d;
    }

    @Test
    void generaElComprobanteConLineasIncompletas() {
        DetalleDevolucionProveedor vieja = new DetalleDevolucionProveedor(); // sin lote, empaque ni montos
        vieja.setDescripcionArticulo("MANZANA ROJA");

        for (String tipo : List.of(DevolucionProveedor.NOTA_CREDITO, DevolucionProveedor.CAMBIO,
                DevolucionProveedor.EFECTIVO)) {
            DevolucionProveedor d = devolucion(tipo);
            byte[] pdf = DevolucionProveedorPdf.generar(d, List.of(vieja), List.of(), null, "admin");
            assertTrue(pdf.length > 500, tipo);
            assertEquals("%PDF", new String(pdf, 0, 4, StandardCharsets.US_ASCII), tipo);
        }

        DevolucionProveedor anulada = devolucion(DevolucionProveedor.EFECTIVO);
        anulada.setAnulada(true);
        anulada.setMotivoAnulacion("prueba");
        assertEquals("%PDF", new String(DevolucionProveedorPdf.generar(anulada, List.of(), List.of(), null, null),
                0, 4, StandardCharsets.US_ASCII));
    }

    @Test
    void explicaComoSeLiquida() {
        DecimalFormat f = new DecimalFormat("#,##0.00");
        assertEquals("Nota de crédito por RD$ 1,770.00: aplicado RD$ 1,000.00, disponible RD$ 770.00.",
                DevolucionProveedorPdf.liquidacion(devolucion(DevolucionProveedor.NOTA_CREDITO), f));
        assertEquals("Reembolso en efectivo: el suplidor entregó RD$ 1,770.00.",
                DevolucionProveedorPdf.liquidacion(devolucion(DevolucionProveedor.EFECTIVO), f));
    }
}
