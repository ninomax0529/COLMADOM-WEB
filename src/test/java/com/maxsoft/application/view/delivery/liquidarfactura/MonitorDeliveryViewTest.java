package com.maxsoft.application.view.delivery.liquidarfactura;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.maxsoft.application.dto.PedidoEnCalleDTO;
import java.math.BigDecimal;
import java.util.Date;
import org.junit.jupiter.api.Test;

class MonitorDeliveryViewTest {

    @Test
    void tiempoFuera() {
        assertEquals("0 min", MonitorDeliveryView.tiempo(0));
        assertEquals("59 min", MonitorDeliveryView.tiempo(59));
        assertEquals("1 h 05 min", MonitorDeliveryView.tiempo(65));
        assertEquals("2 h 00 min", MonitorDeliveryView.tiempo(120));
    }

    @Test
    void minutosDesdeLaSalida() {
        long ahora = 10_000_000L;
        PedidoEnCalleDTO p = new PedidoEnCalleDTO(1, 1, "X", null, false, BigDecimal.TEN,
                new Date(ahora - 25 * 60_000L));
        assertEquals(25, p.minutosFuera(ahora));
        // Sin hora o con hora en el futuro: 0
        assertEquals(0, new PedidoEnCalleDTO(1, 1, "X", null, false, BigDecimal.TEN, null).minutosFuera(ahora));
        assertEquals(0, new PedidoEnCalleDTO(1, 1, "X", null, false, BigDecimal.TEN,
                new Date(ahora + 60_000L)).minutosFuera(ahora));
    }

    @Test
    void enlaceDeWhatsAppConCodigoDePais() {
        assertEquals("https://wa.me/18095551234", MonitorDeliveryView.enlaceWhatsApp("809-555-1234"));
        assertEquals("https://wa.me/18295551234", MonitorDeliveryView.enlaceWhatsApp("(829) 555 1234"));
        assertEquals("https://wa.me/18495551234", MonitorDeliveryView.enlaceWhatsApp("+1 849 555 1234"));
        assertNull(MonitorDeliveryView.enlaceWhatsApp("555-1234"));
        assertNull(MonitorDeliveryView.enlaceWhatsApp(""));
        assertNull(MonitorDeliveryView.enlaceWhatsApp(null));
    }
}
