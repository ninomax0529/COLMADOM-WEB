package com.maxsoft.application.servicio.impl.configuracion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.enums.Parametro;
import com.maxsoft.application.servicio.interfaces.configuracion.DatosEmpresa;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class EmpresaServiceImplTest {

    @Test
    void normalizaYValidaLosDatos() {
        DatosEmpresa d = new DatosEmpresa("  Colmado   La Esquina ", " C/ 1 #10 ", "809-555-1234", " 1-01-23456-7 ")
                .normalizado();
        assertEquals("Colmado La Esquina", d.nombre());
        assertEquals("C/ 1 #10", d.direccion());
        assertEquals("1-01-23456-7", d.rnc());

        assertThrows(IllegalArgumentException.class,
                () -> new DatosEmpresa(" ", "C/ 1", "809", "101").normalizado());
        assertThrows(IllegalArgumentException.class,
                () -> new DatosEmpresa("A", "C/ 1", "809", "RNC-1").normalizado());
        assertThrows(IllegalArgumentException.class,
                () -> new DatosEmpresa("A", "C/ 1", "llamar", "101").normalizado());
        assertThrows(IllegalArgumentException.class,
                () -> new DatosEmpresa("A".repeat(121), "C/ 1", "809", "101").normalizado());
    }

    @Test
    void clavesDelHistorialNoChocanConParametros() {
        for (DatosEmpresa.Campo c : DatosEmpresa.Campo.values()) {
            assertTrue(c.getClave().length() <= 60);
            assertSame(c, DatosEmpresa.Campo.deClave(c.getClave()));
            assertTrue(Arrays.stream(Parametro.values()).noneMatch(p -> p.name().equals(c.getClave())));
        }
        assertNull(DatosEmpresa.Campo.deClave("POS_MAS_VENDIDOS_DIAS"));
    }

    @Test
    void logoChicoQuedaIgualYGrandeSeAchica() throws Exception {
        byte[] chico = png(200, 80);
        assertSame(chico, EmpresaServiceImpl.prepararLogo(chico));

        byte[] grande = png(1800, 600);
        BufferedImage r = ImageIO.read(new ByteArrayInputStream(EmpresaServiceImpl.prepararLogo(grande)));
        assertEquals(EmpresaServiceImpl.LOGO_ANCHO_MAXIMO, r.getWidth());
        assertEquals(200, r.getHeight());

        assertThrows(IllegalArgumentException.class,
                () -> EmpresaServiceImpl.prepararLogo("no soy imagen".getBytes()));
    }

    @Test
    void descripcionDelLogo() {
        assertEquals("Sin logo", EmpresaServiceImpl.descripcionLogo(null));
        assertEquals("Imagen de 9 KB", EmpresaServiceImpl.descripcionLogo(new byte[8972]));
    }

    private static byte[] png(int ancho, int alto) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_RGB), "png", out);
        return out.toByteArray();
    }
}
