package com.maxsoft.application.inventario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.maxsoft.application.util.ConfiguracionEtiqueta;
import org.junit.jupiter.api.Test;

class ConfiguracionEtiquetaTest {

    @Test
    void idaYVuelta() {
        ConfiguracionEtiqueta c = new ConfiguracionEtiqueta(40, 25, 4, false, true, false, true, true);
        assertEquals("v1;40;25;4;0;1;0;1;1", c.aTexto());
        assertEquals(c, ConfiguracionEtiqueta.desdeTexto(c.aTexto()));
    }

    @Test
    void textoMaloSeIgnora() {
        assertNull(ConfiguracionEtiqueta.desdeTexto(null));
        assertNull(ConfiguracionEtiqueta.desdeTexto(""));
        assertNull(ConfiguracionEtiqueta.desdeTexto("v2;40;25;4;0;1;0;1;1"));
        assertNull(ConfiguracionEtiqueta.desdeTexto("v1;40;25;4;0;1;0;1"));
        assertNull(ConfiguracionEtiqueta.desdeTexto("v1;abc;25;4;0;1;0;1;1"));
        assertNull(ConfiguracionEtiqueta.desdeTexto("v1;40;25;0;0;1;0;1;1"));
        assertNull(ConfiguracionEtiqueta.desdeTexto("v1;40;25;4;si;1;0;1;1"));
    }
}
