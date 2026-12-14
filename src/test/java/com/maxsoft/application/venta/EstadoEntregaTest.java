package com.maxsoft.application.venta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.dto.PedidoEnCalleDTO;
import com.maxsoft.application.enums.EstadoEntrega;
import java.math.BigDecimal;
import java.util.Date;
import org.junit.jupiter.api.Test;

/** Seguimiento de la entrega de los pedidos de delivery (monitor, fase 2). */
class EstadoEntregaTest {

    @Test
    void sinEstadoEsEnRuta() {
        assertEquals(EstadoEntrega.EN_RUTA, EstadoEntrega.de(null));
        assertEquals(EstadoEntrega.EN_RUTA, EstadoEntrega.de(" "));
        assertEquals(EstadoEntrega.EN_RUTA, EstadoEntrega.de("RARO"));
        assertEquals(EstadoEntrega.ENTREGADO, EstadoEntrega.de("ENTREGADO"));
        assertEquals(EstadoEntrega.DEVUELTO, EstadoEntrega.de("DEVUELTO"));
    }

    @Test
    void cambiosPermitidos() {
        assertTrue(EstadoEntrega.EN_RUTA.puedePasarA(EstadoEntrega.ENTREGADO));
        assertTrue(EstadoEntrega.EN_RUTA.puedePasarA(EstadoEntrega.DEVUELTO));
        assertTrue(EstadoEntrega.ENTREGADO.puedePasarA(EstadoEntrega.EN_RUTA));
        assertTrue(EstadoEntrega.DEVUELTO.puedePasarA(EstadoEntrega.EN_RUTA));
        // No se salta de entregado a regresó (ni al revés) ni se repite el mismo
        assertFalse(EstadoEntrega.ENTREGADO.puedePasarA(EstadoEntrega.DEVUELTO));
        assertFalse(EstadoEntrega.DEVUELTO.puedePasarA(EstadoEntrega.ENTREGADO));
        assertFalse(EstadoEntrega.EN_RUTA.puedePasarA(EstadoEntrega.EN_RUTA));
        assertFalse(EstadoEntrega.ENTREGADO.puedePasarA(EstadoEntrega.ENTREGADO));
        assertThrows(IllegalStateException.class,
                () -> EstadoEntrega.ENTREGADO.validarCambio(EstadoEntrega.DEVUELTO, 10));
    }

    @Test
    void motivoDelRegresoObligatorio() {
        assertThrows(IllegalArgumentException.class, () -> EstadoEntrega.validarMotivo(null));
        assertThrows(IllegalArgumentException.class, () -> EstadoEntrega.validarMotivo(" no "));
        assertThrows(IllegalArgumentException.class, () -> EstadoEntrega.validarMotivo("x".repeat(201)));
        assertEquals("No estaba en casa", EstadoEntrega.validarMotivo("  No estaba en casa "));
    }

    private static PedidoEnCalleDTO pedido(boolean fiado, String monto, String pagaCon) {
        return new PedidoEnCalleDTO(1, 1, "X", null, fiado, new BigDecimal(monto), new Date(0),
                EstadoEntrega.EN_RUTA, null, pagaCon != null ? new BigDecimal(pagaCon) : null, null);
    }

    @Test
    void devueltaQueLlevaElMotorista() {
        assertEquals(new BigDecimal("65.00"), pedido(false, "435.00", "500.00").devuelta());
        assertNull(pedido(false, "435.00", "435.00").devuelta()); // exacto
        assertNull(pedido(false, "435.00", null).devuelta());     // no se indicó
        assertNull(pedido(true, "435.00", "500.00").devuelta());  // fiado no lleva devuelta
    }

    @Test
    void minutosQueTardoEnEntregar() {
        Date salida = new Date(1_000_000L);
        PedidoEnCalleDTO entregado = new PedidoEnCalleDTO(1, 1, "X", null, false, BigDecimal.TEN, salida,
                EstadoEntrega.ENTREGADO, new Date(salida.getTime() + 18 * 60_000L), null, null);
        assertEquals(18, entregado.minutosEntrega());
        assertEquals(-1, pedido(false, "10", null).minutosEntrega());
        // Estado null en el constructor = en ruta
        assertTrue(new PedidoEnCalleDTO(1, 1, "X", null, false, BigDecimal.TEN, salida,
                null, null, null, null).enRuta());
    }
}
