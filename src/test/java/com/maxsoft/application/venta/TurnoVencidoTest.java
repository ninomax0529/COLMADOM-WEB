package com.maxsoft.application.venta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.servicio.interfaces.venta.CajaService;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

/** La caja diaria no queda abierta para otro día: vence a la hora de corte. */
class TurnoVencidoTest {

    @Test
    void venceALaHoraDeCorteDelDiaSiguiente() {
        // Abierta el 18 a las 9:47 a.m., corte 4 → vale hasta el 19 a las 4:00 a.m.
        assertEquals(LocalDateTime.of(2026, 12, 19, 4, 0),
                CajaService.venceEl(LocalDateTime.of(2026, 12, 18, 9, 47), 4));
        // Abierta a las 11 p.m.: también hasta el día siguiente a las 4 a.m.
        assertEquals(LocalDateTime.of(2026, 12, 19, 4, 0),
                CajaService.venceEl(LocalDateTime.of(2026, 12, 18, 23, 0), 4));
        // Abierta de madrugada antes del corte: es del día anterior, vence esa misma madrugada
        assertEquals(LocalDateTime.of(2026, 12, 19, 4, 0),
                CajaService.venceEl(LocalDateTime.of(2026, 12, 19, 1, 30), 4));
        // Corte a medianoche: vence al empezar el día siguiente
        assertEquals(LocalDateTime.of(2026, 12, 19, 0, 0),
                CajaService.venceEl(LocalDateTime.of(2026, 12, 18, 7, 0), 0));
    }

    @Test
    void elAvisoVaDeLaHoraDeAvisoALaDeCorte() {
        // Aviso 22, corte 4: de 10 p.m. a 3:59 a.m.
        assertFalse(CajaService.esHoraDeAviso(LocalDateTime.of(2026, 12, 18, 21, 59), 22, 4));
        assertTrue(CajaService.esHoraDeAviso(LocalDateTime.of(2026, 12, 18, 22, 0), 22, 4));
        assertTrue(CajaService.esHoraDeAviso(LocalDateTime.of(2026, 12, 19, 3, 30), 22, 4));
        assertFalse(CajaService.esHoraDeAviso(LocalDateTime.of(2026, 12, 19, 4, 0), 22, 4));
        // Sin pasar la medianoche: aviso 20, corte 23
        assertTrue(CajaService.esHoraDeAviso(LocalDateTime.of(2026, 12, 18, 21, 0), 20, 23));
        assertFalse(CajaService.esHoraDeAviso(LocalDateTime.of(2026, 12, 18, 23, 30), 20, 23));
        assertFalse(CajaService.esHoraDeAviso(LocalDateTime.of(2026, 12, 18, 12, 0), 4, 4));
    }

    @Test
    void tiempoAbiertaLegible() {
        LocalDateTime a = LocalDateTime.of(2026, 12, 18, 9, 47);
        assertEquals("45 min", CajaService.tiempoAbierta(a, a.plusMinutes(45)));
        assertEquals("3 h 20 min", CajaService.tiempoAbierta(a, a.plusMinutes(200)));
        assertEquals("5 h", CajaService.tiempoAbierta(a, a.plusHours(5)));
        assertEquals("1 día 2 h", CajaService.tiempoAbierta(a, a.plusHours(26)));
        assertEquals("4 días", CajaService.tiempoAbierta(a, a.plusDays(4)));
    }

    @Test
    void enElTurnoVencidoSoloSeLiquidaElDelivery() {
        assertTrue(CajaService.sePermiteEnTurnoVencido(CajaService.TIPO_DELIVERY));
        assertTrue(CajaService.sePermiteEnTurnoVencido(CajaService.TIPO_DELIVERY_TARJETA));
        assertTrue(CajaService.sePermiteEnTurnoVencido(CajaService.TIPO_ANULACION_DELIVERY_CHEQUE));
        assertTrue(CajaService.sePermiteEnTurnoVencido(CajaService.TIPO_ABONO_MOTORISTA));
        assertFalse(CajaService.sePermiteEnTurnoVencido(CajaService.TIPO_VENTA));
        assertFalse(CajaService.sePermiteEnTurnoVencido(CajaService.TIPO_COBRO_CXC));
        assertFalse(CajaService.sePermiteEnTurnoVencido(CajaService.TIPO_FONDO_EXTRA));
        assertFalse(CajaService.sePermiteEnTurnoVencido(null));
    }
}
