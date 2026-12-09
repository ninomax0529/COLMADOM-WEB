package com.maxsoft.application.venta;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.maxsoft.application.view.componente.pos.DialogoSeleccionCliente;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/** Texto de "debe desde" en la ficha del fiado. Sin base de datos. */
class AntiguedadDeudaTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 8);

    @Test
    void deHoyYDeAyer() {
        assertEquals("08/12/2026 (hoy)", DialogoSeleccionCliente.textoAntiguedad(HOY, HOY));
        assertEquals("07/12/2026 (ayer)", DialogoSeleccionCliente.textoAntiguedad(HOY.minusDays(1), HOY));
    }

    @Test
    void variosDiasYCambioDeMes() {
        assertEquals("23/10/2026 (hace 46 días)",
                DialogoSeleccionCliente.textoAntiguedad(LocalDate.of(2026, 10, 23), HOY));
    }
}
