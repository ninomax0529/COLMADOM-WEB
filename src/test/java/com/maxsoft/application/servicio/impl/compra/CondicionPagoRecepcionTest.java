package com.maxsoft.application.servicio.impl.compra;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.modelo.CondicionPago;
import com.maxsoft.application.modelo.Proveedor;
import com.maxsoft.application.modelo.RecepcionMercancia;
import com.maxsoft.application.modelo.TipoSuplidor;
import org.junit.jupiter.api.Test;

/** Al proveedor informal se le paga de contado: el crédito ya no se cambia sin avisar. */
class CondicionPagoRecepcionTest {

    private static RecepcionMercancia recepcion(int tipoSuplidor, int condicion) {
        Proveedor p = new Proveedor(1);
        p.setNombre("Samuel Grullón");
        p.setTipoSuplidor(new TipoSuplidor(tipoSuplidor));
        RecepcionMercancia r = new RecepcionMercancia();
        r.setProveedor(p);
        r.setCondicionPago(new CondicionPago(condicion));
        return r;
    }

    @Test
    void informalACreditoSeRechaza() {
        var ex = assertThrows(IllegalArgumentException.class,
                () -> RecepcionMercanciaServiceImpl.validarCondicionPago(recepcion(2, 2)));
        assertTrue(ex.getMessage().contains("informal"));
    }

    @Test
    void informalDeContadoYFormalACreditoPasan() {
        assertDoesNotThrow(() -> RecepcionMercanciaServiceImpl.validarCondicionPago(recepcion(2, 1)));
        assertDoesNotThrow(() -> RecepcionMercanciaServiceImpl.validarCondicionPago(recepcion(1, 2)));
    }

    @Test
    void sinCondicionSeRechaza() {
        RecepcionMercancia r = recepcion(1, 1);
        r.setCondicionPago(null);
        assertThrows(IllegalArgumentException.class, () -> RecepcionMercanciaServiceImpl.validarCondicionPago(r));
    }
}
