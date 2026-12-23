package com.maxsoft.application.servicio.impl.configuracion;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.enums.Parametro;
import com.maxsoft.application.modelo.ParametroSistema;
import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ConfiguracionServiceImplTest {

    @Test
    void cadaParametroEsValidoConSuValorPorDefectoYSuClaveCabe() {
        for (Parametro p : Parametro.values()) {
            assertEquals(p.getPorDefecto(), assertDoesNotThrow(() -> p.normalizar(p.getPorDefecto())), p.name());
            assertTrue(p.name().length() <= 60, p.name());
        }
    }

    @Test
    void validaEnterosYLimites() {
        Parametro p = Parametro.POS_MAS_VENDIDOS_DIAS;
        assertEquals("15", p.normalizar(" 15 "));
        assertThrows(IllegalArgumentException.class, () -> p.normalizar("0"));
        assertThrows(IllegalArgumentException.class, () -> p.normalizar("366"));
        assertThrows(IllegalArgumentException.class, () -> p.normalizar("abc"));
        assertThrows(IllegalArgumentException.class, () -> p.normalizar(""));
    }

    @Test
    void soloCambiaLoQueEsDistintoYValidaTodo() {
        Map<Parametro, String> actuales = new EnumMap<>(Parametro.class);
        actuales.put(Parametro.POS_MAS_VENDIDOS_DIAS, "30");
        actuales.put(Parametro.POS_MAS_VENDIDOS_MAXIMO, "40");

        Map<Parametro, String> nuevos = new EnumMap<>(Parametro.class);
        nuevos.put(Parametro.POS_MAS_VENDIDOS_DIAS, " 30 ");
        nuevos.put(Parametro.POS_MAS_VENDIDOS_MAXIMO, "60");
        assertEquals(Map.of(Parametro.POS_MAS_VENDIDOS_MAXIMO, "60"),
                ConfiguracionServiceImpl.cambios(actuales, nuevos));

        nuevos.put(Parametro.POS_MAS_VENDIDOS_DIAS, "999");
        assertThrows(IllegalArgumentException.class, () -> ConfiguracionServiceImpl.cambios(actuales, nuevos));
    }

    @Test
    void rojoDebeSerMayorQueAmarillo() {
        Map<Parametro, String> actuales = new EnumMap<>(Parametro.class);
        Map<Parametro, String> nuevos = new EnumMap<>(Parametro.class);
        nuevos.put(Parametro.DELIVERY_MINUTOS_AMARILLO, "40"); // igual al rojo por defecto
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> ConfiguracionServiceImpl.cambios(actuales, nuevos));
        assertTrue(ex.getMessage().contains("mayor"), ex.getMessage());

        nuevos.put(Parametro.DELIVERY_MINUTOS_ROJO, "60");
        assertEquals(Map.of(Parametro.DELIVERY_MINUTOS_AMARILLO, "40", Parametro.DELIVERY_MINUTOS_ROJO, "60"),
                ConfiguracionServiceImpl.cambios(actuales, nuevos));
    }

    @Test
    void reglasDeInventario() {
        Map<Parametro, String> actuales = new EnumMap<>(Parametro.class);
        Map<Parametro, String> nuevos = new EnumMap<>(Parametro.class);
        nuevos.put(Parametro.LOTE_DIAS_CRITICO, "30"); // igual al próximo por defecto
        assertThrows(IllegalArgumentException.class, () -> ConfiguracionServiceImpl.cambios(actuales, nuevos));
        nuevos.put(Parametro.LOTE_DIAS_PROXIMO, "45");
        assertDoesNotThrow(() -> ConfiguracionServiceImpl.cambios(actuales, nuevos));

        nuevos.put(Parametro.ABC_LIMITE_A, "96"); // mayor que el 95 de la B
        assertThrows(IllegalArgumentException.class, () -> ConfiguracionServiceImpl.cambios(actuales, nuevos));
        nuevos.put(Parametro.ABC_LIMITE_B, "98.5");
        assertDoesNotThrow(() -> ConfiguracionServiceImpl.cambios(actuales, nuevos));
    }

    @Test
    void diasDeVencimientoDeLotes() {
        try {
            com.maxsoft.application.util.VencimientoLoteUtil.setDias(10, 45);
            assertEquals(10, com.maxsoft.application.util.VencimientoLoteUtil.diasCritico());
            assertEquals(45, com.maxsoft.application.util.VencimientoLoteUtil.diasProximo());
            com.maxsoft.application.util.VencimientoLoteUtil.setDias(45, 10); // sin sentido: los de siempre
            assertEquals(7, com.maxsoft.application.util.VencimientoLoteUtil.diasCritico());
            assertEquals(30, com.maxsoft.application.util.VencimientoLoteUtil.diasProximo());
        } finally {
            com.maxsoft.application.util.VencimientoLoteUtil.setDias(7, 30);
        }
    }

    @Test
    void booleanosYSeguridad() {
        assertEquals("false", Parametro.POS_IMPRIMIR_TICKET.normalizar(" FALSE "));
        assertThrows(IllegalArgumentException.class, () -> Parametro.POS_IMPRIMIR_TICKET.normalizar("si"));
        assertEquals("0", Parametro.SEGURIDAD_MINUTOS_INACTIVIDAD.normalizar("0")); // 0 = no cierra
        assertThrows(IllegalArgumentException.class, () -> Parametro.SEGURIDAD_INTENTOS_MAXIMOS.normalizar("2"));
        assertThrows(IllegalArgumentException.class, () -> Parametro.SEGURIDAD_MINUTOS_BLOQUEO.normalizar("0"));
    }

    @Test
    void decimalesSeNormalizan() {
        assertEquals("18", Parametro.VENTA_ITBIS_POR_DEFECTO.normalizar("18.00"));
        assertEquals("16.5", Parametro.VENTA_ITBIS_POR_DEFECTO.normalizar("16.50"));
        assertThrows(IllegalArgumentException.class, () -> Parametro.VENTA_ITBIS_POR_DEFECTO.normalizar("0"));
        assertEquals("0", Parametro.POS_EXISTENCIA_POCA.normalizar("0.00"));
    }

    @Test
    void valorGuardadoNoValidoVuelveAlPorDefecto() {
        ParametroSistema fila = new ParametroSistema(Parametro.POS_MAS_VENDIDOS_MAXIMO.name());
        fila.setValor("1");
        assertEquals("40", ConfiguracionServiceImpl.vigente(Parametro.POS_MAS_VENDIDOS_MAXIMO, fila));
        fila.setValor("75");
        assertEquals("75", ConfiguracionServiceImpl.vigente(Parametro.POS_MAS_VENDIDOS_MAXIMO, fila));
        assertEquals("30", ConfiguracionServiceImpl.vigente(Parametro.POS_MAS_VENDIDOS_DIAS, null));
    }

    @Test
    void ventaDeLotesVencidosEsUnaDeSusOpciones() {
        Parametro p = Parametro.LOTE_VENTA_VENCIDO;
        assertEquals(Parametro.Tipo.OPCIONES, p.getTipo());
        assertEquals(Parametro.LoteVencido.SUPERVISOR, p.getPorDefecto()); // como era antes
        assertEquals(3, p.getOpciones().size());
        assertEquals("No se vende", p.getOpciones().get(Parametro.LoteVencido.BLOQUEAR));
        assertEquals("AVISAR", p.normalizar(" AVISAR "));
        assertThrows(IllegalArgumentException.class, () -> p.normalizar("PERMITIR"));

        ParametroSistema fila = new ParametroSistema(p.name());
        fila.setValor("OTRA");
        assertEquals(Parametro.LoteVencido.SUPERVISOR, ConfiguracionServiceImpl.vigente(p, fila));
    }
}
