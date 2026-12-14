package com.maxsoft.application.enums;

/**
 * Seguimiento de un pedido de delivery mientras no se liquida.
 * <pre>
 * EN_RUTA ──Entregado──▶ ENTREGADO ──Deshacer──▶ EN_RUTA
 * EN_RUTA ──Regresó────▶ DEVUELTO  ──Reenviar──▶ EN_RUTA
 * </pre>
 * Un pedido DEVUELTO no se puede liquidar: se reenvía o se anula la factura.
 */
public enum EstadoEntrega {
    EN_RUTA("En ruta"),
    ENTREGADO("Entregado"),
    DEVUELTO("Regresó");

    /** Largo mínimo del motivo cuando el pedido regresa. */
    public static final int MIN_MOTIVO = 3;
    public static final int MAX_MOTIVO = 200;

    private final String etiqueta;

    EstadoEntrega(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    /** Lo guardado en la factura; null (facturas viejas o recién enviadas) = EN_RUTA. */
    public static EstadoEntrega de(String valor) {
        if (valor == null || valor.isBlank()) {
            return EN_RUTA;
        }
        try {
            return valueOf(valor.trim());
        } catch (IllegalArgumentException ex) {
            return EN_RUTA;
        }
    }

    /** Cambios permitidos; ver el diagrama de la clase. */
    public boolean puedePasarA(EstadoEntrega nuevo) {
        return switch (this) {
            case EN_RUTA -> nuevo == ENTREGADO || nuevo == DEVUELTO;
            case ENTREGADO, DEVUELTO -> nuevo == EN_RUTA;
        };
    }

    /**
     * @throws IllegalStateException si el cambio no está permitido
     */
    public void validarCambio(EstadoEntrega nuevo, Integer factura) {
        if (!puedePasarA(nuevo)) {
            throw new IllegalStateException("El pedido #" + factura + " está " + etiqueta.toLowerCase()
                    + ": no se puede marcar como «" + nuevo.etiqueta + "».");
        }
    }

    /** Motivo obligatorio cuando el pedido regresa sin entregar; devuelve el texto limpio. */
    public static String validarMotivo(String motivo) {
        String limpio = motivo == null ? "" : motivo.trim();
        if (limpio.length() < MIN_MOTIVO) {
            throw new IllegalArgumentException("Escriba por qué regresó el pedido (mínimo " + MIN_MOTIVO + " letras).");
        }
        if (limpio.length() > MAX_MOTIVO) {
            throw new IllegalArgumentException("El motivo no puede pasar de " + MAX_MOTIVO + " caracteres.");
        }
        return limpio;
    }
}
