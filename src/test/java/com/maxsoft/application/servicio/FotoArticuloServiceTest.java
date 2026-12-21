package com.maxsoft.application.servicio;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FotoArticuloServiceTest {

    @TempDir
    Path carpeta;

    private static byte[] png(int w, int h) throws Exception {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }

    @Test
    void guardaJpegReducidoYDevuelveUrl() throws Exception {
        FotoArticuloService s = new FotoArticuloService(carpeta.toString(), "http://10.0.0.5:8082/fotos", 8082);
        String url = s.guardar(png(2000, 1000), 6, "ARROZ PIÑA De 1LB");

        assertTrue(url.startsWith("http://10.0.0.5:8082/fotos/6-arroz-pina-de-1lb-"), url);
        assertTrue(url.endsWith(".jpg"));
        Path archivo = carpeta.resolve(url.substring(url.lastIndexOf('/') + 1));
        BufferedImage leida = ImageIO.read(archivo.toFile());
        assertEquals(500, leida.getWidth());
        assertEquals(250, leida.getHeight());
        try (var lista = Files.list(carpeta)) {
            assertEquals(1, lista.count(), "no debe quedar el archivo temporal");
        }
    }

    @Test
    void usaElLadoConfigurado() throws Exception {
        var config = org.mockito.Mockito.mock(
                com.maxsoft.application.servicio.interfaces.configuracion.ConfiguracionService.class);
        org.mockito.Mockito.when(config.entero(com.maxsoft.application.enums.Parametro.FOTO_LADO_MAXIMO))
                .thenReturn(800);
        org.mockito.Mockito.when(config.entero(com.maxsoft.application.enums.Parametro.FOTO_CALIDAD))
                .thenReturn(70);
        FotoArticuloService s = new FotoArticuloService(carpeta.toString(), "http://x/fotos/", 8082, config);
        String url = s.guardar(png(2000, 1000), 7, "LECHE");
        BufferedImage leida = ImageIO.read(carpeta.resolve(url.substring(url.lastIndexOf('/') + 1)).toFile());
        assertEquals(800, leida.getWidth());
        assertEquals(400, leida.getHeight());
    }

    @Test
    void rechazaArchivoQueNoEsImagen() {
        FotoArticuloService s = new FotoArticuloService(carpeta.toString(), "http://x/fotos/", 8082);
        assertThrows(IllegalArgumentException.class, () -> s.guardar("hola".getBytes(), 1, "x"));
        assertThrows(IllegalArgumentException.class, () -> s.guardar(new byte[0], 1, "x"));
    }

    @Test
    void giraSegunOrientacionExif() {
        BufferedImage src = new BufferedImage(40, 20, BufferedImage.TYPE_INT_RGB);
        src.setRGB(0, 0, Color.RED.getRGB());
        BufferedImage girada = FotoArticuloService.preparar(src, 6, 500);
        assertEquals(20, girada.getWidth());
        assertEquals(40, girada.getHeight());
        // 90° a la derecha: la esquina superior izquierda pasa a la superior derecha
        assertEquals(Color.RED.getRGB(), girada.getRGB(19, 0));
        assertEquals(40, FotoArticuloService.preparar(src, 1, 500).getWidth());
    }

    @Test
    void leeOrientacionExif() {
        // JPEG mínimo: SOI + APP1 Exif (TIFF little-endian, 1 entrada 0x0112 = 6)
        byte[] b = {
            (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE1, 0x00, 0x22,
            'E', 'x', 'i', 'f', 0, 0,
            'I', 'I', 0x2A, 0x00, 0x08, 0x00, 0x00, 0x00,
            0x01, 0x00,
            0x12, 0x01, 0x03, 0x00, 0x01, 0x00, 0x00, 0x00, 0x06, 0x00, 0x00, 0x00,
            0x00, 0x00, 0x00, 0x00,
            (byte) 0xFF, (byte) 0xD9
        };
        assertEquals(6, FotoArticuloService.orientacionExif(b));
        assertEquals(1, FotoArticuloService.orientacionExif(new byte[]{1, 2, 3, 4}));
    }
}
