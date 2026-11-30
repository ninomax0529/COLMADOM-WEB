package com.maxsoft.application.util;

/**
 * Formato de etiqueta elegido en la vista de impresión, guardado como texto
 * en el navegador de la PC para que la próxima vez salga igual.
 *
 * <p>Texto: {@code v1;ancho;alto;porFila;rollo;nombre;presentacion;codigo;precio}
 * con los booleanos como 1/0.
 */
public record ConfiguracionEtiqueta(int ancho, int alto, int porFila, boolean rollo,
        boolean nombre, boolean presentacion, boolean codigo, boolean precio) {

    private static final String VERSION = "v1";
    private static final int CAMPOS = 9;

    public String aTexto() {
        return String.join(";", VERSION, String.valueOf(ancho), String.valueOf(alto), String.valueOf(porFila),
                b(rollo), b(nombre), b(presentacion), b(codigo), b(precio));
    }

    /** La configuración guardada, o null si no hay o no se entiende (se usan los valores por defecto). */
    public static ConfiguracionEtiqueta desdeTexto(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        String[] p = texto.trim().split(";");
        if (p.length != CAMPOS || !VERSION.equals(p[0])) {
            return null;
        }
        try {
            int ancho = Integer.parseInt(p[1]);
            int alto = Integer.parseInt(p[2]);
            int porFila = Integer.parseInt(p[3]);
            if (ancho <= 0 || alto <= 0 || porFila <= 0) {
                return null;
            }
            return new ConfiguracionEtiqueta(ancho, alto, porFila,
                    bool(p[4]), bool(p[5]), bool(p[6]), bool(p[7]), bool(p[8]));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static String b(boolean v) {
        return v ? "1" : "0";
    }

    private static boolean bool(String s) {
        if ("1".equals(s)) {
            return true;
        }
        if ("0".equals(s)) {
            return false;
        }
        throw new IllegalArgumentException("Booleano no válido: " + s);
    }
}
