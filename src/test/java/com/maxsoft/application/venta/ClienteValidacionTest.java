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
    void laBusquedaMiraNombreApodoCedulaYCelular() {
        Cliente c = cliente("JOSEFINA ALMONTE", "034-0044420-8");
        c.setCodigo(17);
        c.setApodo("LA RUBIA");
        c.setCelular("809-280-4521");
        assertTrue(ClienteService.coincide(c, ""));
        assertTrue(ClienteService.coincide(c, "josefina"));
        assertTrue(ClienteService.coincide(c, "rubia"));
        assertTrue(ClienteService.coincide(c, "0340044"));
        assertTrue(ClienteService.coincide(c, "280-45"));
        assertTrue(ClienteService.coincide(c, "17"));
        assertTrue(!ClienteService.coincide(c, "ramon"));
        assertTrue(!ClienteService.coincide(c, "-"));
    }

    @Test
    void disponibleParaFiar() {
        Cliente c = cliente("X", null);
        assertNull(ClienteService.disponible(c)); // sin límite
        c.setLimiteCredito(new BigDecimal("2000"));
        c.setBalance(new BigDecimal("95"));
        assertEquals(0, new BigDecimal("1905").compareTo(ClienteService.disponible(c)));
        c.setBalance(new BigDecimal("2500"));
        assertEquals(0, BigDecimal.ZERO.compareTo(ClienteService.disponible(c))); // excedido: nada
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
