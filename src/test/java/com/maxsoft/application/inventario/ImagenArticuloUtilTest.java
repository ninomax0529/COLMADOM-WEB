package com.maxsoft.application.inventario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.util.ImagenArticuloUtil;
import org.junit.jupiter.api.Test;

class ImagenArticuloUtilTest {

    @Test
    void nombreDeArchivoDeFotoSubida() {
        assertEquals("6-arroz-pinco-de-1lb-20261218103000.jpg",
                ImagenArticuloUtil.nombreArchivo(6, "  ARROZ PINCO DE 1LB ", "20261218103000"));
        assertEquals("nuevo-cafe-santo-domingo-1.jpg",
                ImagenArticuloUtil.nombreArchivo(null, "Café Santo Domingo", "1"));
        assertEquals("articulo", ImagenArticuloUtil.slug("../\\ ¿?"));
        assertEquals(40, ImagenArticuloUtil.slug("a".repeat(60)).length());
    }

    @Test
    void aceptaUrlsHttpYHttpsDelServidorLocal() {
        assertEquals("http://192.168.1.10:8082/fotos/arroz.jpg",
                ImagenArticuloUtil.normalizar("  http://192.168.1.10:8082/fotos/arroz.jpg "));
        assertTrue(ImagenArticuloUtil.esValida("https://servidor/fotos/leche%20rica.png"));
        assertTrue(ImagenArticuloUtil.esValida("http://localhost:8082/fotos/a.webp"));
    }

    @Test
    void vaciaEsSinFoto() {
        assertNull(ImagenArticuloUtil.normalizar(null));
        assertNull(ImagenArticuloUtil.normalizar("   "));
        assertNull(ImagenArticuloUtil.paraMostrar(""));
    }

    @Test
    void rechazaLoQueNoEsUnaUrlCompleta() {
        for (String mala : new String[]{"arroz.jpg", "/fotos/arroz.jpg", "javascript:alert(1)",
            "data:image/png;base64,AAAA", "file:///C:/fotos/a.jpg", "ftp://servidor/a.jpg",
            "http://", "http://servidor/mi foto.jpg"}) {
            assertFalse(ImagenArticuloUtil.esValida(mala), mala);
            assertThrows(IllegalArgumentException.class, () -> ImagenArticuloUtil.normalizar(mala), mala);
            assertNull(ImagenArticuloUtil.paraMostrar(mala), mala);
        }
    }

    @Test
    void rechazaUrlsMuyLargas() {
        String larga = "http://servidor/" + "a".repeat(ImagenArticuloUtil.MAX_LARGO);
        assertThrows(IllegalArgumentException.class, () -> ImagenArticuloUtil.normalizar(larga));
    }
}
