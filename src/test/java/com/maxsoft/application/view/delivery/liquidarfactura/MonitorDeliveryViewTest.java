package com.maxsoft.application.view.delivery.liquidarfactura;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.dto.PedidoEnCalleDTO;
import java.math.BigDecimal;
import java.util.Date;
import org.junit.jupiter.api.Test;

class MonitorDeliveryViewTest {

    /** Los minutos por defecto de la configuración. */
    private static final MonitorDeliveryView.Semaforo SEMAFORO = new MonitorDeliveryView.Semaforo(20, 40);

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
    void colorSegunTiempoYEstado() {
        long ahora = 100_000_000L;
        java.util.function.LongFunction<PedidoEnCalleDTO> fuera = min -> new PedidoEnCalleDTO(1, 1, "X", null,
                false, BigDecimal.TEN, new Date(ahora - min * 60_000L));
        assertEquals("md-verde", MonitorDeliveryView.claseColor(fuera.apply(19), ahora, SEMAFORO));
        assertEquals("md-amarillo", MonitorDeliveryView.claseColor(fuera.apply(20), ahora, SEMAFORO));
        assertEquals("md-amarillo", MonitorDeliveryView.claseColor(fuera.apply(39), ahora, SEMAFORO));
        assertEquals("md-rojo", MonitorDeliveryView.claseColor(fuera.apply(40), ahora, SEMAFORO));
        // Con otros minutos configurados
        var corto = new MonitorDeliveryView.Semaforo(10, 15);
        assertEquals("md-amarillo", MonitorDeliveryView.claseColor(fuera.apply(10), ahora, corto));
        assertEquals("md-rojo", MonitorDeliveryView.claseColor(fuera.apply(15), ahora, corto));
        // Entregado o regresado: ya no cuenta el tiempo
        PedidoEnCalleDTO entregado = new PedidoEnCalleDTO(1, 1, "X", null, false, BigDecimal.TEN,
                new Date(0), com.maxsoft.application.enums.EstadoEntrega.ENTREGADO, new Date(), null, null);
        assertEquals("md-entregado", MonitorDeliveryView.claseColor(entregado, ahora, SEMAFORO));
        // En ruta primero, luego los que regresaron y al final los entregados
        assertTrue(MonitorDeliveryView.ordenEstado(com.maxsoft.application.enums.EstadoEntrega.EN_RUTA)
                < MonitorDeliveryView.ordenEstado(com.maxsoft.application.enums.EstadoEntrega.DEVUELTO));
        assertTrue(MonitorDeliveryView.ordenEstado(com.maxsoft.application.enums.EstadoEntrega.DEVUELTO)
                < MonitorDeliveryView.ordenEstado(com.maxsoft.application.enums.EstadoEntrega.ENTREGADO));
    }

    @Test
    void avisaSoloLosQuePasanARojo() {
        long ahora = 100_000_000L;
        PedidoEnCalleDTO verde = new PedidoEnCalleDTO(1, 1, "X", null, false, BigDecimal.TEN,
                new Date(ahora - 10 * 60_000L));
        PedidoEnCalleDTO rojo = new PedidoEnCalleDTO(2, 1, "X", null, false, BigDecimal.TEN,
                new Date(ahora - 45 * 60_000L));
        PedidoEnCalleDTO otroRojo = new PedidoEnCalleDTO(3, 1, "X", null, false, BigDecimal.TEN,
                new Date(ahora - 50 * 60_000L));
        PedidoEnCalleDTO entregadoViejo = new PedidoEnCalleDTO(4, 1, "X", null, false, BigDecimal.TEN,
                new Date(0), com.maxsoft.application.enums.EstadoEntrega.ENTREGADO, new Date(), null, null);
        var todos = java.util.List.of(verde, rojo, otroRojo, entregadoViejo);
        assertEquals(java.util.List.of(2, 3),
                MonitorDeliveryView.nuevosRojos(todos, java.util.Set.of(), ahora, SEMAFORO));
        // El #2 ya se avisó: solo el #3
        assertEquals(java.util.List.of(3),
                MonitorDeliveryView.nuevosRojos(todos, java.util.Set.of(2), ahora, SEMAFORO));
    }

    @Test
    void promedioDeEntrega() {
        var p = com.maxsoft.application.dto.PromedioEntregaDTO.de(java.util.List.of(10L, 20L, 25L));
        assertEquals(3, p.entregas());
        assertEquals(18, p.minutos()); // 55 / 3 = 18.3
        // Descarta tiempos negativos y entregas olvidadas (más de 6 horas)
        var q = com.maxsoft.application.dto.PromedioEntregaDTO.de(java.util.List.of(-5L, 30L, 500L));
        assertEquals(1, q.entregas());
        assertEquals(30, q.minutos());
        assertNull(com.maxsoft.application.dto.PromedioEntregaDTO.de(java.util.List.of(-1L)));
        // General: pesado por entregas -> (10*1 + 30*3) / 4 = 25
        var general = MonitorDeliveryView.promedioGeneral(java.util.List.of(
                new com.maxsoft.application.dto.PromedioEntregaDTO(1, 10),
                new com.maxsoft.application.dto.PromedioEntregaDTO(3, 30)));
        assertEquals(4, general.entregas());
        assertEquals(25, general.minutos());
        assertNull(MonitorDeliveryView.promedioGeneral(java.util.List.of()));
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
