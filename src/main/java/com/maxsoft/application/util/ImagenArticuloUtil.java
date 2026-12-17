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
}
