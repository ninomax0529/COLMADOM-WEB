package com.maxsoft.application.venta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.maxsoft.application.enums.FormaPago;
import com.maxsoft.application.modelo.MovimientosCaja;
import com.maxsoft.application.servicio.interfaces.venta.CajaService;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** Tarjeta y transferencia (ventas y abonos de CxC) son referencia: no tocan la gaveta. */
class TiposReferenciaCajaTest {

    private static MovimientosCaja mov(String tipo, String monto) {
        MovimientosCaja m = new MovimientosCaja();
        m.setTipo("POS_" + tipo);
        m.setMonto(new BigDecimal(monto));
        return m;
    }

    @Test
    void abonosConTarjetaOTransferenciaNoTocanLaGaveta() {
        assertEquals(0, CajaService.efectoEnGaveta(mov(CajaService.TIPO_COBRO_CXC_TARJETA, "500")).signum());
        assertEquals(0, CajaService.efectoEnGaveta(mov(CajaService.TIPO_COBRO_CXC_TRANSFERENCIA, "500")).signum());
        assertEquals(0, CajaService.efectoEnGaveta(mov(CajaService.TIPO_ANULACION_COBRO_CXC_TARJETA, "-500")).signum());
        // El abono en efectivo sí entra
        assertEquals(new BigDecimal("500"), CajaService.efectoEnGaveta(mov(CajaService.TIPO_COBRO_CXC, "500")));
    }

    @Test
    void signosDeTarjetaYTransferencia() {
        assertEquals(1, CajaService.signoTarjeta("POS_" + CajaService.TIPO_VENTA_TARJETA));
        assertEquals(1, CajaService.signoTarjeta("POS_" + CajaService.TIPO_COBRO_CXC_TARJETA));
        assertEquals(-1, CajaService.signoTarjeta("POS_" + CajaService.TIPO_ANULACION_COBRO_CXC_TARJETA));
        assertEquals(0, CajaService.signoTarjeta("POS_" + CajaService.TIPO_COBRO_CXC_TRANSFERENCIA));
        assertEquals(1, CajaService.signoTransferencia("POS_" + CajaService.TIPO_COBRO_CXC_TRANSFERENCIA));
        assertEquals(-1, CajaService.signoTransferencia("POS_" + CajaService.TIPO_ANULACION_VENTA_TRANSFERENCIA));
        assertEquals(0, CajaService.signoTransferencia("POS_" + CajaService.TIPO_COBRO_CXC));
        assertEquals(0, CajaService.signoTarjeta(null));
    }

    @Test
    void tipoReferenciaSegunLaForma() {
        assertEquals(CajaService.TIPO_COBRO_CXC_TARJETA, CajaService.tipoReferencia(FormaPago.TARJETA,
                CajaService.TIPO_COBRO_CXC_TARJETA, CajaService.TIPO_COBRO_CXC_TRANSFERENCIA));
        assertEquals(CajaService.TIPO_COBRO_CXC_TRANSFERENCIA, CajaService.tipoReferencia(FormaPago.TRANSFERENCIA,
                CajaService.TIPO_COBRO_CXC_TARJETA, CajaService.TIPO_COBRO_CXC_TRANSFERENCIA));
        assertNull(CajaService.tipoReferencia(FormaPago.EFECTIVO, "A", "B"));
        assertNull(CajaService.tipoReferencia(FormaPago.CHEQUE, "A", "B"));
        assertNull(CajaService.tipoReferencia(null, "A", "B"));
        // Con el tipo de cheque, el cheque también va a la caja como referencia
        assertEquals("C", CajaService.tipoReferencia(FormaPago.CHEQUE, "A", "B", "C"));
        assertNull(CajaService.tipoReferencia(FormaPago.EFECTIVO, "A", "B", "C"));
    }

    @Test
    void liquidacionDeliveryConTarjetaTransferenciaYCheque() {
        // Suman a lo cobrado con cada forma y no tocan la gaveta
        assertEquals(1, CajaService.signoTarjeta("POS_" + CajaService.TIPO_DELIVERY_TARJETA));
        assertEquals(-1, CajaService.signoTarjeta("POS_" + CajaService.TIPO_ANULACION_DELIVERY_TARJETA));
        assertEquals(1, CajaService.signoTransferencia("POS_" + CajaService.TIPO_DELIVERY_TRANSFERENCIA));
        assertEquals(-1, CajaService.signoTransferencia("POS_" + CajaService.TIPO_ANULACION_DELIVERY_TRANSFERENCIA));
        assertEquals(1, CajaService.signoCheque("POS_" + CajaService.TIPO_DELIVERY_CHEQUE));
        assertEquals(-1, CajaService.signoCheque("POS_" + CajaService.TIPO_ANULACION_DELIVERY_CHEQUE));
        assertEquals(0, CajaService.efectoEnGaveta(mov(CajaService.TIPO_DELIVERY_TARJETA, "300")).signum());
        assertEquals(0, CajaService.efectoEnGaveta(mov(CajaService.TIPO_DELIVERY_CHEQUE, "300")).signum());
        // El efectivo de la liquidación sí entra
        assertEquals(new BigDecimal("500"), CajaService.efectoEnGaveta(mov(CajaService.TIPO_DELIVERY, "500")));
    }

    @Test
    void devolucionPorDatafonoOTransferenciaNoSacaEfectivo() {
        assertEquals(-1, CajaService.signoTarjeta("POS_" + CajaService.TIPO_DEVOLUCION_TARJETA));
        assertEquals(-1, CajaService.signoTransferencia("POS_" + CajaService.TIPO_DEVOLUCION_TRANSFERENCIA));
        assertEquals(0, CajaService.efectoEnGaveta(mov(CajaService.TIPO_DEVOLUCION_TARJETA, "-200")).signum());
        assertEquals(0, CajaService.efectoEnGaveta(mov(CajaService.TIPO_DEVOLUCION_TRANSFERENCIA, "-200")).signum());
        // La devolución en efectivo sí sale de la gaveta
        assertEquals(new BigDecimal("-200"), CajaService.efectoEnGaveta(mov(CajaService.TIPO_DEVOLUCION, "-200")));
    }

    @Test
    void observacionDelCierreObligatoriaConSobranteOFaltante() {
        // Sobrante o faltante sin motivo (o muy corto): no deja cerrar
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> CajaService.validarObservacionCierre(new BigDecimal("14.00"), null));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> CajaService.validarObservacionCierre(new BigDecimal("-0.20"), " ok "));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> CajaService.validarObservacionCierre(BigDecimal.ZERO, "x".repeat(301)));
        assertEquals("Cambio de más a un cliente",
                CajaService.validarObservacionCierre(new BigDecimal("-50"), "  Cambio de más a un cliente "));
        // Cuadre: opcional
        assertNull(CajaService.validarObservacionCierre(BigDecimal.ZERO, "  "));
        assertEquals("Todo bien", CajaService.validarObservacionCierre(new BigDecimal("0.00"), "Todo bien"));
    }

    @Test
    void chequeEsReferenciaYNoTocaLaGaveta() {
        assertEquals(0, CajaService.efectoEnGaveta(mov(CajaService.TIPO_COBRO_CXC_CHEQUE, "300")).signum());
        assertEquals(0, CajaService.efectoEnGaveta(mov(CajaService.TIPO_ANULACION_COBRO_CXC_CHEQUE, "-300")).signum());
        assertEquals(1, CajaService.signoCheque("POS_" + CajaService.TIPO_COBRO_CXC_CHEQUE));
        assertEquals(-1, CajaService.signoCheque("POS_" + CajaService.TIPO_ANULACION_COBRO_CXC_CHEQUE));
        assertEquals(0, CajaService.signoCheque("POS_" + CajaService.TIPO_COBRO_CXC));
        assertEquals("Abono de cliente con cheque (CxC)", CajaService.nombreTipo("POS_" + CajaService.TIPO_COBRO_CXC_CHEQUE));
    }
}
