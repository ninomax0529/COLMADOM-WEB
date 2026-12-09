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
        // Cajero: vender, mover caja, crear cliente desde el fiado, ver clientes, CxC (ver y cobrar)
        // y monitor de delivery (con cambiar estado)
        assertEquals(EnumSet.of(Permiso.VENTA_POS, Permiso.VENTA_MOVIMIENTO_CAJA, Permiso.VENTA_CLIENTE_RAPIDO,
                Permiso.CLIENTE_VER,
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
    void auditorVeTodasLasPantallasYNingunaAccion() {
        MatrizPermisos m = MatrizPermisos.predeterminada();
        for (Permiso p : Permiso.values()) {
            boolean esperado = p.getTipo() == Permiso.Tipo.VER
                    && (p.getModulo() != ModuloSistema.SEGURIDAD || p == Permiso.SEGURIDAD_BITACORA);
            assertEquals(esperado, m.tiene(RolUsuario.AUDITOR, p), p.name());
        }
        assertFalse(m.tiene(RolUsuario.AUDITOR, Permiso.VENTA_POS), "el auditor no vende");
    }

    @Test
    void auditorNuncaRecibeAccionesAunqueSeGuarden() {
        MatrizPermisos m = MatrizPermisos.resolver(Map.of(RolUsuario.AUDITOR,
                Map.of(Permiso.VENTA_ANULAR, true, Permiso.CXC_COBRAR, true, Permiso.CXC_VER, false)));
        assertFalse(m.tiene(RolUsuario.AUDITOR, Permiso.VENTA_ANULAR));
        assertFalse(m.tiene(RolUsuario.AUDITOR, Permiso.CXC_COBRAR));
        assertFalse(m.tiene(RolUsuario.AUDITOR, Permiso.CXC_VER), "una pantalla sí se le puede quitar");
    }

    @Test
    void auditorFueraDeLaEscalera() {
        for (RolUsuario r : RolUsuario.values()) {
            assertEquals(r == RolUsuario.AUDITOR, r.incluidos().contains(RolUsuario.AUDITOR), r.name());
        }
        assertEquals(java.util.List.of(RolUsuario.AUDITOR), RolUsuario.AUDITOR.incluidos());
        assertFalse(RolUsuario.AUDITOR.esSupervisor());
        assertTrue(RolUsuario.AUDITOR.soloLectura());
    }

    @Test
    void seguridadNuncaSeDaAOtroRol() {
        MatrizPermisos m = MatrizPermisos.resolver(Map.of(RolUsuario.SUPERVISOR,
                Map.of(Permiso.SEGURIDAD_USUARIOS, true)));
        assertFalse(m.tiene(RolUsuario.SUPERVISOR, Permiso.SEGURIDAD_USUARIOS));
        assertFalse(Permiso.SEGURIDAD_USUARIOS.isEditable());
        // La bitácora sí se puede asignar (solo mirar); por defecto Administrador y Auditor
        assertTrue(Permiso.SEGURIDAD_BITACORA.isEditable());
        MatrizPermisos pred = MatrizPermisos.predeterminada();
        assertTrue(pred.tiene(RolUsuario.AUDITOR, Permiso.SEGURIDAD_BITACORA));
        assertFalse(pred.tiene(RolUsuario.SUPERVISOR, Permiso.SEGURIDAD_BITACORA));
        assertTrue(MatrizPermisos.resolver(Map.of(RolUsuario.SUPERVISOR, Map.of(Permiso.SEGURIDAD_BITACORA, true)))
                .tiene(RolUsuario.SUPERVISOR, Permiso.SEGURIDAD_BITACORA));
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
