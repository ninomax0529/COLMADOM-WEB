package com.maxsoft.application.seguridad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.enums.ModuloSistema;
import com.maxsoft.application.enums.Permiso;
import com.maxsoft.application.enums.RolUsuario;
import com.maxsoft.application.util.MatrizPermisos;
import java.util.EnumSet;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MatrizPermisosTest {

    @Test
    void administradorTieneTodoSiempre() {
        MatrizPermisos m = MatrizPermisos.resolver(Map.of(RolUsuario.ADMINISTRADOR,
                Map.of(Permiso.VENTA_ANULAR, false)));
        assertEquals(EnumSet.allOf(Permiso.class), m.permisosDe(RolUsuario.ADMINISTRADOR));
    }

    @Test
    void predeterminadaEsLaMatrizDeLaFase5() {
        MatrizPermisos m = MatrizPermisos.predeterminada();
        // Cajero: vender, mover caja, ver clientes, CxC (ver y cobrar) y monitor de delivery (con cambiar estado)
        assertEquals(EnumSet.of(Permiso.VENTA_POS, Permiso.VENTA_MOVIMIENTO_CAJA, Permiso.CLIENTE_VER,
                Permiso.CXC_VER, Permiso.CXC_COBRAR, Permiso.DELIVERY_MONITOR, Permiso.DELIVERY_CAMBIAR_ESTADO),
                m.permisosDe(RolUsuario.CAJERO));
        // Supervisor: todo menos Seguridad
        for (Permiso p : Permiso.values()) {
            assertEquals(p.getModulo() != ModuloSistema.SEGURIDAD, m.tiene(RolUsuario.SUPERVISOR, p), p.name());
        }
    }

    @Test
    void elCambioGuardadoManda() {
        MatrizPermisos m = MatrizPermisos.resolver(Map.of(
                RolUsuario.CAJERO, Map.of(Permiso.INV_ARTICULOS_VER, true, Permiso.CXC_COBRAR, false),
                RolUsuario.SUPERVISOR, Map.of(Permiso.CXP_PAGAR, false)));
        assertTrue(m.tiene(RolUsuario.CAJERO, Permiso.INV_ARTICULOS_VER));
        assertFalse(m.tiene(RolUsuario.CAJERO, Permiso.CXC_COBRAR));
        assertTrue(m.tiene(RolUsuario.CAJERO, Permiso.VENTA_POS), "lo no cambiado sigue el predeterminado");
        assertFalse(m.tiene(RolUsuario.SUPERVISOR, Permiso.CXP_PAGAR));
    }

    @Test
    void seguridadNuncaSeDaAOtroRol() {
        MatrizPermisos m = MatrizPermisos.resolver(Map.of(RolUsuario.SUPERVISOR,
                Map.of(Permiso.SEGURIDAD_USUARIOS, true)));
        assertFalse(m.tiene(RolUsuario.SUPERVISOR, Permiso.SEGURIDAD_USUARIOS));
        assertFalse(Permiso.SEGURIDAD_USUARIOS.isEditable());
    }

    @Test
    void cadaModuloTienePermisosYLosNombresCabenEnLaColumna() {
        for (ModuloSistema mod : ModuloSistema.values()) {
            assertFalse(Permiso.delModulo(mod).isEmpty(), mod.name());
        }
        for (Permiso p : Permiso.values()) {
            assertTrue(p.name().length() <= 40, p.name());
        }
    }
}
