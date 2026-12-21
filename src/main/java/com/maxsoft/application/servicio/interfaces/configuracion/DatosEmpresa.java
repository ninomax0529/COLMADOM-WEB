package com.maxsoft.application.servicio.interfaces.configuracion;

import java.util.Arrays;
import java.util.regex.Pattern;

/**
 * Datos del negocio que salen en tickets, facturas y reportes (tabla
 * empresa). El logo va aparte porque es una imagen.
 */
public record DatosEmpresa(String nombre, String direccion, String telefono, String rnc) {

    /** Logo de hasta 1 MB (la columna es MEDIUMBLOB). */
    public static final int LOGO_MAXIMO_BYTES = 1024 * 1024;

    private static final Pattern RNC = Pattern.compile("[0-9-]+");
    private static final Pattern TELEFONO = Pattern.compile("[0-9()+\\-. /]+");

    /**
     * Cada dato de la empresa, con la clave con que se anota su cambio en el
     * historial de la configuración.
     */
    public enum Campo {
        NOMBRE("EMPRESA_NOMBRE", "Nombre del negocio"),
        DIRECCION("EMPRESA_DIRECCION", "Dirección"),
        TELEFONO("EMPRESA_TELEFONO", "Teléfono"),
        RNC("EMPRESA_RNC", "RNC o cédula"),
        LOGO("EMPRESA_LOGO", "Logo");

        private final String clave;
        private final String nombre;

        Campo(String clave, String nombre) {
            this.clave = clave;
            this.nombre = nombre;
        }

        public String getClave() {
            return clave;
        }

        public String getNombre() {
            return nombre;
        }

        /** El campo de esa clave del historial, o null si no es de la empresa. */
        public static Campo deClave(String clave) {
            return Arrays.stream(values()).filter(c -> c.clave.equals(clave)).findFirst().orElse(null);
        }
    }

    public String valor(Campo c) {
        return switch (c) {
            case NOMBRE -> nombre;
            case DIRECCION -> direccion;
            case TELEFONO -> telefono;
            case RNC -> rnc;
            case LOGO -> throw new IllegalArgumentException("El logo no es un texto");
        };
    }

    /**
     * Los datos limpios (sin espacios de más) y validados.
     *
     * @throws IllegalArgumentException con el mensaje para el usuario
     */
    public DatosEmpresa normalizado() {
        String n = obligatorio(nombre, Campo.NOMBRE, 120);
        String d = obligatorio(direccion, Campo.DIRECCION, 200);
        String t = obligatorio(telefono, Campo.TELEFONO, 25);
        if (!TELEFONO.matcher(t).matches()) {
            throw new IllegalArgumentException("Teléfono: use solo números, espacios, guiones o paréntesis.");
        }
        String r = obligatorio(rnc, Campo.RNC, 15);
        if (!RNC.matcher(r).matches()) {
            throw new IllegalArgumentException("RNC o cédula: use solo números y guiones.");
        }
        return new DatosEmpresa(n, d, t, r);
    }

    private static String obligatorio(String valor, Campo c, int largo) {
        String v = valor == null ? "" : valor.trim().replaceAll("\\s+", " ");
        if (v.isEmpty()) {
            throw new IllegalArgumentException(c.getNombre() + ": es obligatorio.");
        }
        if (v.length() > largo) {
            throw new IllegalArgumentException(c.getNombre() + ": admite hasta " + largo + " caracteres.");
        }
        return v;
    }
}
