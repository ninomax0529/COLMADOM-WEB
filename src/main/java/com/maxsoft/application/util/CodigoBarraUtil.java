package com.maxsoft.application.util;

/**
 * Qué simbología usar para imprimir un código de barras, sin BD ni UI.
 *
 * <p>Los códigos del fabricante (EAN-13, EAN-8, UPC-A) se imprimen en su
 * formato solo si su dígito verificador cuadra; cualquier otro texto ASCII
 * (códigos internos, o un EAN mal digitado) va en Code128, que el escáner
 * lee igual.
 */
public final class CodigoBarraUtil {

    /** Simbología con que se imprime el código. */
    public enum Tipo {
        EAN13("EAN-13"), EAN8("EAN-8"), UPCA("UPC-A"), CODE128("Code128"), INVALIDO("No válido");

        private final String nombre;

        Tipo(String nombre) {
            this.nombre = nombre;
        }

        public String getNombre() {
            return nombre;
        }
    }

    /** Code128 sin abusar: más largo que esto la etiqueta pequeña no se lee. */
    public static final int MAXIMO_CODE128 = 40;

    /**
     * Prefijos GS1 de "circulación restringida" (200-299): códigos para uso
     * dentro del negocio, que nunca chocan con los de un fabricante.
     */
    public static final int PREFIJO_INTERNO_MIN = 200;
    public static final int PREFIJO_INTERNO_MAX = 299;

    /** Más corto que esto se confunde con los códigos internos de los empaques. */
    public static final int MINIMO_RECOMENDADO = 4;

    /** Por qué el código de una presentación hay que corregirlo. */
    public enum Problema {
        SIN_CODIGO("Sin código"),
        NO_VALIDO("No se puede imprimir"),
        REPETIDO("Repetido en otra presentación"),
        MUY_CORTO("Muy corto"),
        CHOCA_CON_INTERNO("Igual al código interno de otra presentación");

        private final String descripcion;

        Problema(String descripcion) {
            this.descripcion = descripcion;
        }

        public String getDescripcion() {
            return descripcion;
        }
    }

    private CodigoBarraUtil() {
    }

    /** Tipo con que se imprime {@code codigo} (sin espacios alrededor). */
    public static Tipo tipo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            return Tipo.INVALIDO;
        }
        String c = codigo.trim();
        if (c.chars().allMatch(Character::isDigit)) {
            if (c.length() == 13 && digitoValido(c)) {
                return Tipo.EAN13;
            }
            if (c.length() == 8 && digitoValido(c)) {
                return Tipo.EAN8;
            }
            if (c.length() == 12 && digitoValido(c)) {
                return Tipo.UPCA;
            }
        }
        if (c.length() > MAXIMO_CODE128 || !c.chars().allMatch(ch -> ch >= 32 && ch < 127)) {
            return Tipo.INVALIDO;
        }
        return Tipo.CODE128;
    }

    /**
     * Dígito verificador GS1 (EAN-8, UPC-A, EAN-13) de los dígitos dados SIN
     * el verificador: desde la derecha se multiplica por 3, 1, 3, 1...
     */
    public static int digitoVerificador(String digitos) {
        int suma = 0;
        boolean tres = true;
        for (int i = digitos.length() - 1; i >= 0; i--) {
            int d = digitos.charAt(i) - '0';
            suma += tres ? d * 3 : d;
            tres = !tres;
        }
        return (10 - suma % 10) % 10;
    }

    /**
     * Código interno EAN-13: prefijo (200-299) + código del empaque en 9
     * dígitos + dígito verificador. Único por empaque y prefijo.
     */
    public static String codigoInterno(int prefijo, int empaqueId) {
        if (prefijo < PREFIJO_INTERNO_MIN || prefijo > PREFIJO_INTERNO_MAX) {
            throw new IllegalArgumentException("Prefijo interno fuera de 200-299: " + prefijo);
        }
        if (empaqueId < 0 || empaqueId > 999_999_999) {
            throw new IllegalArgumentException("Código de empaque fuera de rango: " + empaqueId);
        }
        String sinDigito = prefijo + String.format("%09d", empaqueId);
        return sinDigito + digitoVerificador(sinDigito);
    }

    /**
     * Problema del código de una presentación, o null si está bien. Se
     * reporta el primero en este orden: sin código, no se puede imprimir,
     * repetido, muy corto, igual al código interno de otra presentación.
     *
     * @param repetido otra presentación tiene el mismo código
     * @param chocaConInterno es igual al código interno (ID) de otra
     *     presentación: al escanear gana el código de barras y la etiqueta
     *     interna de la otra deja de funcionar
     */
    public static Problema problema(String codigo, boolean repetido, boolean chocaConInterno) {
        if (codigo == null || codigo.isBlank()) {
            return Problema.SIN_CODIGO;
        }
        if (tipo(codigo) == Tipo.INVALIDO) {
            return Problema.NO_VALIDO;
        }
        if (repetido) {
            return Problema.REPETIDO;
        }
        if (codigo.trim().length() < MINIMO_RECOMENDADO) {
            return Problema.MUY_CORTO;
        }
        if (chocaConInterno) {
            return Problema.CHOCA_CON_INTERNO;
        }
        return null;
    }

    /** true si el último dígito es el verificador correcto de los anteriores. */
    public static boolean digitoValido(String codigo) {
        int ultimo = codigo.charAt(codigo.length() - 1) - '0';
        return digitoVerificador(codigo.substring(0, codigo.length() - 1)) == ultimo;
    }
}
