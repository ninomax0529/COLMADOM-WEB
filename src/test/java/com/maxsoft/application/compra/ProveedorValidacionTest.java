package com.maxsoft.application.compra;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.modelo.Proveedor;
import com.maxsoft.application.servicio.interfaces.compra.ProveedorService;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** Datos del suplidor: nombre obligatorio, RNC/cédula, email y rangos. */
class ProveedorValidacionTest {

    private static Proveedor proveedor(String nombre, String rnc) {
        Proveedor p = new Proveedor();
        p.setNombre(nombre);
        p.setRnc(rnc);
        return p;
    }

    @Test
    void elRncSeGuardaSinGuiones() {
        assertEquals("09200017508", ProveedorService.normalizarRnc("092-0001750-8"));
        assertEquals("109011002", ProveedorService.normalizarRnc(" 1-09-01100-2 "));
        assertNull(ProveedorService.normalizarRnc("  "));
        assertNull(ProveedorService.normalizarRnc(null));
    }

    @Test
    void datosValidos() {
        assertNull(ProveedorService.problema(proveedor("Comserva, SRL", "109011002"))); // RNC
        assertNull(ProveedorService.problema(proveedor("Samuel Grullón", "092-0001750-8"))); // cédula
        assertNull(ProveedorService.problema(proveedor("Colmado informal", null))); // sin RNC
    }

    @Test
    void laBusquedaMiraNombreRncTelefonoYContacto() {
        Proveedor p = proveedor("Comserva, SRL", "109011002");
        p.setCodigo(7);
        p.setTelefono("(809) 572-1234");
        p.setContacto("Luis Peña");
        assertTrue(ProveedorService.coincide(p, null));
        assertTrue(ProveedorService.coincide(p, "comser"));
        assertTrue(ProveedorService.coincide(p, "1-09-011"));
        assertTrue(ProveedorService.coincide(p, "809-572"));
        assertTrue(ProveedorService.coincide(p, "peña"));
        assertTrue(ProveedorService.coincide(p, "7"));
        assertTrue(!ProveedorService.coincide(p, "teofilo"));
        assertTrue(!ProveedorService.coincide(p, "-"));
    }

    @Test
    void datosInvalidos() {
        assertTrue(ProveedorService.problema(proveedor("  ", null)).contains("nombre"));
        assertTrue(ProveedorService.problema(proveedor("X", "n/a")).contains("RNC"));
        assertTrue(ProveedorService.problema(proveedor("X", "8095726258")).contains("RNC")); // 10 dígitos
        Proveedor e = proveedor("X", null);
        e.setEmail("ventas.comserva.com");
        assertTrue(ProveedorService.problema(e).contains("email"));
        Proveedor d = proveedor("X", null);
        d.setDiasEntrega(200);
        assertTrue(ProveedorService.problema(d).contains("días"));
        Proveedor l = proveedor("X", null);
        l.setLimiteCredito(new BigDecimal("-1"));
        assertTrue(ProveedorService.problema(l).contains("límite"));
    }
}
