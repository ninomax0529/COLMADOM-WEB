package com.maxsoft.application.enums;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

/**
 * Parámetros de la configuración general. Cada uno define su sección, tipo,
 * valor por defecto y límites; en la tabla {@code parametro_sistema} solo se
 * guardan los que el administrador cambió (si no hay fila, vale el valor por
 * defecto, que es como trabajaba el sistema antes).
 * <p>
 * <b>Al agregar un parámetro, ponerlo al final de su sección; no renombrar
 * los existentes</b> (el nombre es la clave guardada en la base, máximo 60).
 */
public enum Parametro {

    // ---------------------------------------------------------------- Empresa
    // (nombre, dirección, teléfono, RNC y logo están en la tabla empresa)
    TICKET_PIE_LINEA1(GrupoParametro.EMPRESA, Tipo.TEXTO, "¡GRACIAS POR SU COMPRA!", null, "100",
            "Pie del ticket: línea 1",
            "Primera línea al final del ticket de venta, en negrita. Déjela en blanco para no imprimirla."),
    TICKET_PIE_LINEA2(GrupoParametro.EMPRESA, Tipo.TEXTO, "Revise su mercancía al recibir.", null, "100",
            "Pie del ticket: línea 2",
            "Segunda línea al final del ticket de venta (políticas de devolución, redes sociales, etc.)."
            + " Déjela en blanco para no imprimirla."),

    // ---------------------------------------------------------------- Ventas / POS
    POS_MAS_VENDIDOS_DIAS(GrupoParametro.VENTAS, Tipo.ENTERO, "30", "1", "365",
            "Días de ventas para «Más vendidos»",
            "El catálogo del POS ordena y elige los «Más vendidos» según las ventas de estos últimos días."),
    POS_MAS_VENDIDOS_MAXIMO(GrupoParametro.VENTAS, Tipo.ENTERO, "40", "5", "200",
            "Cantidad de «Más vendidos»",
            "Cuántos artículos muestra el POS en «Más vendidos», la vista con que abre el catálogo.");

    /** Cómo se escribe y valida el valor. */
    public enum Tipo {
        ENTERO, DECIMAL, TEXTO, BOOLEANO
    }

    private final GrupoParametro grupo;
    private final Tipo tipo;
    private final String porDefecto;
    /** Para ENTERO y DECIMAL: límites (null = sin límite). Para TEXTO: largo máximo en {@code maximo}. */
    private final String minimo;
    private final String maximo;
    private final String nombre;
    private final String ayuda;

    Parametro(GrupoParametro grupo, Tipo tipo, String porDefecto, String minimo, String maximo,
            String nombre, String ayuda) {
        this.grupo = grupo;
        this.tipo = tipo;
        this.porDefecto = porDefecto;
        this.minimo = minimo;
        this.maximo = maximo;
        this.nombre = nombre;
        this.ayuda = ayuda;
    }

    public GrupoParametro getGrupo() {
        return grupo;
    }

    public Tipo getTipo() {
        return tipo;
    }

    public String getPorDefecto() {
        return porDefecto;
    }

    public String getMinimo() {
        return minimo;
    }

    public String getMaximo() {
        return maximo;
    }

    public String getNombre() {
        return nombre;
    }

    public String getAyuda() {
        return ayuda;
    }

    /**
     * El valor escrito, limpio y validado, listo para guardar.
     *
     * @throws IllegalArgumentException con el mensaje para el usuario
     */
    public String normalizar(String valor) {
        String v = valor == null ? "" : valor.trim();
        switch (tipo) {
            case ENTERO -> {
                long n;
                try {
                    n = Long.parseLong(v.replace(",", ""));
                } catch (NumberFormatException ex) {
                    throw new IllegalArgumentException(nombre + ": escriba un número entero.");
                }
                if (minimo != null && n < Long.parseLong(minimo) || maximo != null && n > Long.parseLong(maximo)) {
                    throw new IllegalArgumentException(nombre + ": debe estar entre " + minimo + " y " + maximo + ".");
                }
                return Long.toString(n);
            }
            case DECIMAL -> {
                BigDecimal n;
                try {
                    n = new BigDecimal(v.replace(",", ""));
                } catch (NumberFormatException ex) {
                    throw new IllegalArgumentException(nombre + ": escriba un número.");
                }
                if (minimo != null && n.compareTo(new BigDecimal(minimo)) < 0
                        || maximo != null && n.compareTo(new BigDecimal(maximo)) > 0) {
                    throw new IllegalArgumentException(nombre + ": debe estar entre " + minimo + " y " + maximo + ".");
                }
                return n.stripTrailingZeros().toPlainString();
            }
            case BOOLEANO -> {
                if (!v.equalsIgnoreCase("true") && !v.equalsIgnoreCase("false")) {
                    throw new IllegalArgumentException(nombre + ": valor no válido.");
                }
                return Boolean.toString(Boolean.parseBoolean(v));
            }
            default -> {
                int largo = maximo != null ? Integer.parseInt(maximo) : 500;
                if (v.length() > largo) {
                    throw new IllegalArgumentException(nombre + ": admite hasta " + largo + " caracteres.");
                }
                return v;
            }
        }
    }

    /** Los parámetros de una sección, en el orden del catálogo. */
    public static List<Parametro> delGrupo(GrupoParametro grupo) {
        return Arrays.stream(values()).filter(p -> p.grupo == grupo).toList();
    }
}
