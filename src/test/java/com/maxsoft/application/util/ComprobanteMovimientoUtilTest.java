package com.maxsoft.application.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.maxsoft.application.util.ComprobanteMovimientoUtil.Clase;
import com.maxsoft.application.util.ComprobanteMovimientoUtil.Comprobante;
import org.junit.jupiter.api.Test;

class ComprobanteMovimientoUtilTest {

    @Test
    void ventasAnulacionesYDevolucionesImprimenLaFactura() {
        assertFactura(99, "POS_VENTA", "Ingreso por venta #99 Recibo de Ingreso #42");
        assertFactura(176, "POS_VENTA_TARJETA", "Tarjeta: venta #176 Recibo de Ingreso #97");
        assertFactura(157, "POS_VENTA_TRANSFERENCIA", "Transferencia: venta #157 Recibo de Ingreso #88 (ref. 39652)");
        assertFactura(34, "POS_ANULACION_VENTA", "Anulación de Venta #34. Motivo: prueba");
        assertFactura(156, "POS_DEVOLUCION_TARJETA", "Devolución Parcial Factura #156. Motivo: prueba 2 (devolver por el datáfono, ref. 3212)");
    }

    @Test
    void deliveryAbonoYFondoExtra() {
        Comprobante liq = ComprobanteMovimientoUtil.de("POS_ANULACION_DELIVERY_TARJETA",
                "Anulación liquidación delivery #9: error de cobro - Motorista: carlos rodriguez (devolver por el datáfono)");
        assertEquals(Clase.LIQUIDACION_DELIVERY, liq.clase());
        assertEquals(9, liq.numero());

        Comprobante abono = ComprobanteMovimientoUtil.de("POS_ABONO_MOTORISTA",
                "Abono motorista JOSE CARRAZCO #5 - Abono a faltantes: Pago completo");
        assertEquals(Clase.ABONO_MOTORISTA, abono.clase());
        assertEquals(5, abono.numero());

        assertEquals(Clase.FONDO_EXTRA, ComprobanteMovimientoUtil.de("POS_FONDO_EXTRA", "Fondo extra: x").clase());
    }

    @Test
    void abonosDeClientesYPagosAProveedores() {
        Comprobante ing = ComprobanteMovimientoUtil.de("POS_COBRO_CXC_TARJETA",
                "Cobro a cliente RAMON PERZ - Recibo de Ingreso #79 (tarjeta, ref. 32514, pago combinado)");
        assertEquals(Clase.RECIBO_INGRESO, ing.clase());
        assertEquals(79, ing.numero());

        Comprobante egr = ComprobanteMovimientoUtil.de("POS_PAGO_PROVEEDOR", "Egreso por compra #2 Recibo de Egreso #1");
        assertEquals(Clase.RECIBO_EGRESO, egr.clase());
        assertEquals(1, egr.numero());

        Comprobante anul = ComprobanteMovimientoUtil.de("POS_ANULACION_PAGO_PROVEEDOR",
                "Anulación Recibo de Egreso #53. Motivo: Prueba de anular");
        assertEquals(Clase.RECIBO_EGRESO, anul.clase());
        assertEquals(53, anul.numero());
    }

    @Test
    void sinComprobante() {
        assertNull(ComprobanteMovimientoUtil.de("POS_DEVOLUCION_DEPOSITO", "Devolución de depósito: 1 Casco de cerveza"));
        assertNull(ComprobanteMovimientoUtil.de(null, null));
    }

    private static void assertFactura(int numero, String tipo, String descripcion) {
        Comprobante c = ComprobanteMovimientoUtil.de(tipo, descripcion);
        assertEquals(Clase.FACTURA, c.clase());
        assertEquals(numero, c.numero());
    }
}
