package com.maxsoft.application.servicio;

import com.maxsoft.application.enums.Parametro;
import com.maxsoft.application.servicio.interfaces.configuracion.ConfiguracionService;
import com.maxsoft.application.util.ImagenArticuloUtil;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Guarda la foto subida de un artículo en la carpeta de fotos del servidor
 * (la misma que sirve FotosArticulosConfig en /fotos/) y devuelve su URL
 * completa. La imagen se gira según el EXIF del celular, se reduce al lado
 * máximo configurado (por defecto 500 px) y se guarda como JPEG con la
 * calidad configurada: en la base de datos solo va la URL.
 */
@Service
public class FotoArticuloService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(FotoArticuloService.class);

    /**
     * Tamaño máximo del archivo que se acepta subir (igual que
     * spring.servlet.multipart.max-file-size).
     */
    public static final int TAMANO_MAXIMO = 15 * 1024 * 1024;

    private static final DateTimeFormatter SELLO = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final Path carpeta;
    private final String urlBase;
    /** Lado y calidad de la foto (Configuración → Impresión y fotos); null = los valores por defecto. */
    private final ConfiguracionService parametros;

    @Autowired
    public FotoArticuloService(
            @Value("${colmadom.fotos.carpeta:C:/colmadom/fotos}") String carpeta,
            @Value("${colmadom.fotos.url-base:}") String urlBase,
            @Value("${server.port:8082}") int puerto,
            ConfiguracionService parametros) {
        this.parametros = parametros;
        this.carpeta = Path.of(carpeta).toAbsolutePath().normalize();
        String base = urlBase == null || urlBase.isBlank()
                ? "http://" + ipDelServidor() + ":" + puerto + "/fotos/"
                : urlBase.trim();
        this.urlBase = base.endsWith("/") ? base : base + "/";
    }

    /** Sin configuración (pruebas): lado y calidad por defecto. */
    public FotoArticuloService(String carpeta, String urlBase, int puerto) {
        this(carpeta, urlBase, puerto, null);
    }

    private int parametro(Parametro p) {
        return parametros != null ? parametros.entero(p) : Integer.parseInt(p.getPorDefecto());
    }

    public String getUrlBase() {
        return urlBase;
    }

    /**
     * Guarda la imagen y devuelve la URL completa para el artículo.
     *
     * @throws IllegalArgumentException si el archivo no es una imagen que se pueda leer
     */
    public String guardar(byte[] datos, Integer codigo, String descripcion) throws IOException {
        if (datos == null || datos.length == 0) {
            throw new IllegalArgumentException("El archivo está vacío.");
        }
        if (datos.length > TAMANO_MAXIMO) {
            throw new IllegalArgumentException("La foto pasa de " + (TAMANO_MAXIMO / 1024 / 1024) + " MB.");
        }
        BufferedImage original;
        try {
            original = ImageIO.read(new ByteArrayInputStream(datos));
        } catch (IOException e) {
            original = null;
        }
        if (original == null) {
            throw new IllegalArgumentException("No se pudo leer la imagen. Use una foto JPG, PNG, GIF o BMP.");
        }
        BufferedImage lista = preparar(original, orientacionExif(datos), parametro(Parametro.FOTO_LADO_MAXIMO));
        float calidad = parametro(Parametro.FOTO_CALIDAD) / 100f;

        String nombre = ImagenArticuloUtil.nombreArchivo(codigo, descripcion, LocalDateTime.now().format(SELLO));
        Files.createDirectories(carpeta);
        Path destino = carpeta.resolve(nombre).normalize();
        if (!destino.getParent().equals(carpeta)) {
            throw new IllegalArgumentException("Nombre de archivo no válido.");
        }
        Path temporal = Files.createTempFile(carpeta, "subiendo-", ".tmp");
        try {
            try (OutputStream out = Files.newOutputStream(temporal)) {
                escribirJpeg(lista, out, calidad);
            }
            Files.move(temporal, destino, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporal);
        }
        log.info("Foto de artículo {} guardada en {}", codigo, destino);
        return urlBase + nombre;
    }

    /** Gira según la orientación EXIF, reduce al lado máximo y pone fondo blanco (sin transparencia). */
    static BufferedImage preparar(BufferedImage src, int orientacion, int ladoMaximo) {
        BufferedImage reducida = reducir(src, ladoMaximo);
        int w = reducida.getWidth();
        int h = reducida.getHeight();
        boolean gira = orientacion == 6 || orientacion == 8;
        BufferedImage out = new BufferedImage(gira ? h : w, gira ? w : h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        try {
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, out.getWidth(), out.getHeight());
            switch (orientacion) {
                case 3 -> { g.translate(w, h); g.rotate(Math.PI); }
                case 6 -> { g.translate(h, 0); g.rotate(Math.PI / 2); }
                case 8 -> { g.translate(0, w); g.rotate(-Math.PI / 2); }
                default -> { }
            }
            g.drawImage(reducida, 0, 0, null);
        } finally {
            g.dispose();
        }
        return out;
    }

    /** Reduce por mitades y termina con bicúbica: buena calidad aun desde fotos de 4000 px. */
    private static BufferedImage reducir(BufferedImage src, int ladoMaximo) {
        int w = src.getWidth();
        int h = src.getHeight();
        double escala = Math.min(1.0, (double) ladoMaximo / Math.max(w, h));
        int finalW = Math.max(1, (int) Math.round(w * escala));
        int finalH = Math.max(1, (int) Math.round(h * escala));
        BufferedImage actual = src;
        while (actual.getWidth() / 2 >= finalW && actual.getHeight() / 2 >= finalH) {
            actual = dibujar(actual, actual.getWidth() / 2, actual.getHeight() / 2);
        }
        return dibujar(actual, finalW, finalH);
    }

    private static BufferedImage dibujar(BufferedImage src, int w, int h) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(src, 0, 0, w, h, null);
        } finally {
            g.dispose();
        }
        return out;
    }

    private static void escribirJpeg(BufferedImage img, OutputStream out, float calidad) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        try (ImageOutputStream ios = ImageIO.createImageOutputStream(out)) {
            writer.setOutput(ios);
            ImageWriteParam p = writer.getDefaultWriteParam();
            p.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            p.setCompressionQuality(calidad);
            writer.write(null, new IIOImage(img, null, null), p);
        } finally {
            writer.dispose();
        }
    }

    /**
     * Orientación EXIF (1-8) de un JPEG; 1 si no hay o no es JPEG. Las fotos
     * de celular vienen "acostadas" con la marca de cómo girarlas.
     */
    static int orientacionExif(byte[] b) {
        if (b == null || b.length < 4 || (b[0] & 0xFF) != 0xFF || (b[1] & 0xFF) != 0xD8) {
            return 1;
        }
        int i = 2;
        while (i + 4 <= b.length) {
            if ((b[i] & 0xFF) != 0xFF) {
                return 1;
            }
            int marca = b[i + 1] & 0xFF;
            if (marca == 0xD9 || marca == 0xDA) {
                return 1;
            }
            int largo = ((b[i + 2] & 0xFF) << 8) | (b[i + 3] & 0xFF);
            int fin = Math.min(b.length, i + 2 + largo);
            int s = i + 4;
            if (marca == 0xE1 && s + 14 <= fin
                    && b[s] == 'E' && b[s + 1] == 'x' && b[s + 2] == 'i' && b[s + 3] == 'f'
                    && b[s + 4] == 0 && b[s + 5] == 0) {
                int t = s + 6;
                boolean le = b[t] == 'I';
                long ifd = t + leer32(b, t + 4, le);
                if (ifd < t || ifd + 2 > fin) {
                    return 1;
                }
                int n = leer16(b, (int) ifd, le);
                for (int k = 0; k < n; k++) {
                    int e = (int) ifd + 2 + k * 12;
                    if (e + 12 > fin) {
                        break;
                    }
                    if (leer16(b, e, le) == 0x0112) {
                        int v = leer16(b, e + 8, le);
                        return v >= 1 && v <= 8 ? v : 1;
                    }
                }
                return 1;
            }
            if (largo < 2) {
                return 1;
            }
            i += 2 + largo;
        }
        return 1;
    }

    private static int leer16(byte[] b, int p, boolean le) {
        return le ? (b[p] & 0xFF) | ((b[p + 1] & 0xFF) << 8)
                : ((b[p] & 0xFF) << 8) | (b[p + 1] & 0xFF);
    }

    private static long leer32(byte[] b, int p, boolean le) {
        long v = le ? (b[p] & 0xFFL) | ((b[p + 1] & 0xFFL) << 8) | ((b[p + 2] & 0xFFL) << 16) | ((b[p + 3] & 0xFFL) << 24)
                : ((b[p] & 0xFFL) << 24) | ((b[p + 1] & 0xFFL) << 16) | ((b[p + 2] & 0xFFL) << 8) | (b[p + 3] & 0xFFL);
        return v;
    }

    /** IP de esta PC en la red, para que las otras cajas vean la foto. */
    private static String ipDelServidor() {
        try {
            return InetAddress.getLocalHost().getHostAddress();
        } catch (IOException e) {
            return "localhost";
        }
    }
}
