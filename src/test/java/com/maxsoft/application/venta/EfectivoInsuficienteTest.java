package com.maxsoft.application.venta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.servicio.interfaces.venta.EfectivoInsuficienteException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** Mensaje único de efectivo insuficiente en caja (se muestra en un diálogo centrado). */
class EfectivoInsuficienteTest {

    @Test
    void mensajeConUnaLineaPorDato() {
        var ex = new EfectivoInsuficienteException("pagar la compra de contado",
                new BigDecimal("5000"), new BigDecimal("1250.50"));
        assertEquals("Efectivo insuficiente en caja"
                + "\nPara: pagar la compra de contado"
                + "\nSe necesita: RD$ 5,000.00"
                + "\nHay en caja: RD$ 1,250.50"
                + "\nFalta: RD$ 3,749.50", ex.getMessage());
        assertTrue(EfectivoInsuficienteException.esMensaje(ex.getMessage()));
        // Sigue siendo IllegalStateException para los catch que ya existen
        assertTrue(ex instanceof IllegalStateException);
    }

    @Test
    void cajaEnNegativoSeMuestraEnCero() {
        var ex = new EfectivoInsuficienteException("x", new BigDecimal("100"), new BigDecimal("-40"));
        assertTrue(ex.getMessage().contains("Hay en caja: RD$ 0.00"));
        assertTrue(ex.getMessage().endsWith("Falta: RD$ 100.00"));
    }

    @Test
    void documentoYaRecibidoVaEnElMismoDialogo() {
        String m = com.maxsoft.application.util.MensajeDetallado.de(
                com.maxsoft.application.util.MensajeDetallado.DOCUMENTO_YA_RECIBIDO,
                "Proveedor", "Presidente", "N° conduce / NCF", "5214", "Recibido en", "Recepción #45 del 07/12/2026");
        assertEquals("Este documento ya fue recibido\nProveedor: Presidente\nN° conduce / NCF: 5214"
                + "\nRecibido en: Recepción #45 del 07/12/2026", m);
        assertTrue(com.maxsoft.application.util.MensajeDetallado.esMensaje(m));
        assertTrue(com.maxsoft.application.util.MensajeDetallado.esMensaje(
                new EfectivoInsuficienteException("x", BigDecimal.TEN, BigDecimal.ONE).getMessage()));
        assertFalse(com.maxsoft.application.util.MensajeDetallado.esMensaje("Otro error\ncon salto"));
    }

    @Test
    void otrosMensajesNoSonDeEfectivo() {
        assertFalse(EfectivoInsuficienteException.esMensaje(null));
        assertFalse(EfectivoInsuficienteException.esMensaje("Debe abrir una caja"));
        assertFalse(EfectivoInsuficienteException.esMensaje("Efectivo insuficiente en caja"));
    }
}
