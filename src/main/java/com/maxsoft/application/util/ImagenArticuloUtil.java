package com.maxsoft.application.util;

import java.net.URI;
import java.net.URISyntaxException;

/**
 * URL de la foto de un artículo. Solo se guarda la dirección completa
 * (http:// o https://), nunca la imagen. Sin base de datos ni UI.
 */
public final class ImagenArticuloUtil {

    /** Largo de la columna articulo.ruta_img. */
    public static final int MAX_LARGO = 500;

    private ImagenArticuloUtil() {
    }

    /**
     * Deja la URL lista para guardar: sin espacios a los lados y null si está
     * vacía. Lanza IllegalArgumentException si no es una URL http/https válida.
     */
    public static String normalizar(String url) {
        if (url == null || url.isBlank()) {
            return null;
        }
        String limpia = url.trim();
        if (limpia.length() > MAX_LARGO) {
            throw new IllegalArgumentException("La URL de la imagen no puede pasar de " + MAX_LARGO + " caracteres.");
        }
        if (!esValida(limpia)) {
            throw new IllegalArgumentException("La URL de la imagen debe ser completa y empezar con http:// o https://"
                    + " (por ejemplo http://192.168.1.10:8082/fotos/arroz.jpg).");
        }
        return limpia;
    }

    /** true si es una URL http/https completa, con servidor y sin espacios. */
    public static boolean esValida(String url) {
        if (url == null || url.isBlank() || url.length() > MAX_LARGO || url.chars().anyMatch(Character::isWhitespace)) {
            return false;
        }
        try {
            URI uri = new URI(url);
            String esquema = uri.getScheme();
            return esquema != null
                    && (esquema.equalsIgnoreCase("http") || esquema.equalsIgnoreCase("https"))
                    && uri.getHost() != null && !uri.getHost().isBlank();
        } catch (URISyntaxException e) {
            return false;
        }
    }

    /** La URL si sirve para mostrarla; null si no hay o no es válida (se muestra el ícono). */
    public static String paraMostrar(String url) {
        return url != null && esValida(url.trim()) ? url.trim() : null;
    }

    /**
     * Texto apto para nombre de archivo: minúsculas, sin acentos, solo letras,
     * números y guiones, máximo 40 caracteres. "articulo" si queda vacío.
     */
    public static String slug(String texto) {
        if (texto == null) {
            return "articulo";
        }
        String s = java.text.Normalizer.normalize(texto, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(java.util.Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-+|-+$)", "");
        if (s.length() > 40) {
            s = s.substring(0, 40).replaceAll("-+$", "");
        }
        return s.isEmpty() ? "articulo" : s;
    }

    /**
     * Nombre del archivo de una foto subida: código, descripción y sello de
     * tiempo (cada subida es un archivo nuevo, así el navegador no muestra la
     * foto vieja de su caché). Sin código (artículo nuevo): "nuevo-...".
     */
    public static String nombreArchivo(Integer codigo, String descripcion, String sello) {
        String prefijo = codigo != null && codigo > 0 ? String.valueOf(codigo) : "nuevo";
        return prefijo + "-" + slug(descripcion) + "-" + sello + ".jpg";
    }
}
