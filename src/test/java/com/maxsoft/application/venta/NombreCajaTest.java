package com.maxsoft.application.venta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.maxsoft.application.servicio.interfaces.venta.CajaService;
import org.junit.jupiter.api.Test;

/** El nombre de una caja se guarda limpio y en mayúsculas. */
class NombreCajaTest {

    @Test
    void normalizaEspaciosYMayusculas() {
        assertEquals("CAJA 02", CajaService.validarNombreCaja("  caja   02 "));
        assertEquals("MOSTRADOR", CajaService.validarNombreCaja("Mostrador"));
    }

    @Test
    void rechazaVacioOMuyLargo() {
        assertThrows(IllegalArgumentException.class, () -> CajaService.validarNombreCaja(null));
        assertThrows(IllegalArgumentException.class, () -> CajaService.validarNombreCaja("   "));
        assertThrows(IllegalArgumentException.class,
                () -> CajaService.validarNombreCaja("X".repeat(CajaService.MAX_NOMBRE_CAJA + 1)));
    }
}
