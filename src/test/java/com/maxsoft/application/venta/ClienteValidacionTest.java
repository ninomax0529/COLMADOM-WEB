package com.maxsoft.application.venta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.modelo.Cliente;
import com.maxsoft.application.servicio.interfaces.venta.ClienteService;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** Datos del cliente: nombre obligatorio en mayúsculas, cédula y límite. */
class ClienteValidacionTest {

    private static Cliente cliente(String nombre, String cedula) {
        Cliente c = new Cliente();
        c.setNombre(nombre);
        c.setCedula(cedula);
        return c;
    }

    @Test
    void elNombreSeGuardaEnMayusculasYSinEspaciosDeMas() {
        assertEquals("JOSEFINA ALMONTE", ClienteService.normalizarNombre("  josefina   Almonte "));
        assertNull(ClienteService.normalizarNombre("   "));
    }

    @Test
    void laCedulaSinGuionesYLosCerosDeRellenoCuentanComoVacia() {
        assertEquals("03400444208", ClienteService.normalizarCedula("034-0044420-8"));
        assertNull(ClienteService.normalizarCedula("00"));
        assertNull(ClienteService.normalizarCedula("0000"));
        assertNull(ClienteService.normalizarCedula(" "));
        assertNull(ClienteService.normalizarCedula(null));
    }

    @Test
    void datosValidos() {
        assertNull(ClienteService.problema(cliente("Maximiliano Almonte", "034-0044420-8")));
        assertNull(ClienteService.problema(cliente("Publico General", "00")));
        assertNull(ClienteService.problema(cliente("Ramon Perez", "")));
        assertNull(ClienteService.problema(cliente("Empresa X", "101001577"))); // RNC
    }

    @Test
    void datosInvalidos() {
        assertTrue(ClienteService.problema(cliente(" ", null)).contains("nombre"));
        assertTrue(ClienteService.problema(cliente("X", "034-0044420")).contains("cédula"));
        assertTrue(ClienteService.problema(cliente("X", "abc")).contains("cédula"));
        Cliente c = cliente("X", null);
        c.setLimiteCredito(new BigDecimal("-5"));
        assertTrue(ClienteService.problema(c).contains("límite"));
    }
}
