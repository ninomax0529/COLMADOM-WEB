package com.maxsoft.application.servicio.interfaces.venta;

import java.math.BigDecimal;

/**
 * No hay en la gaveta el efectivo para sacar un monto (compra de contado,
 * pago a proveedor, reembolso, etc.). Es un IllegalStateException para que
 * los catch que ya existen la sigan atrapando; el mensaje empieza con
 * {@link #TITULO} y trae una línea por dato, y {@code ClaseUtil} lo muestra
 * centrado en un diálogo en lugar de una notificación.
 */
public class EfectivoInsuficienteException extends IllegalStateException {

    public static final String TITULO = "Efectivo insuficiente en caja";

    private final String operacion;
    private final BigDecimal necesario;
    private final BigDecimal disponible;

    public EfectivoInsuficienteException(String operacion, BigDecimal necesario, BigDecimal disponible) {
        super(mensaje(operacion, necesario, disponible));
        this.operacion = operacion;
        this.necesario = necesario;
        this.disponible = disponible;
    }

    /** "Efectivo insuficiente en caja\nPara: ...\nSe necesita: RD$ ...\nHay en caja: RD$ ...\nFalta: RD$ ..." */
    static String mensaje(String operacion, BigDecimal necesario, BigDecimal disponible) {
        BigDecimal hay = disponible != null ? disponible.max(BigDecimal.ZERO) : BigDecimal.ZERO;
        BigDecimal falta = necesario.subtract(hay).max(BigDecimal.ZERO);
        return TITULO
                + "\nPara: " + operacion
                + "\nSe necesita: RD$ " + String.format("%,.2f", necesario)
                + "\nHay en caja: RD$ " + String.format("%,.2f", hay)
                + "\nFalta: RD$ " + String.format("%,.2f", falta);
    }

    /** ¿Es el mensaje de esta excepción? (los views solo pasan el texto). */
    public static boolean esMensaje(String mensaje) {
        return mensaje != null && mensaje.startsWith(TITULO + "\n");
    }

    public String getOperacion() {
        return operacion;
    }

    public BigDecimal getNecesario() {
        return necesario;
    }

    public BigDecimal getDisponible() {
        return disponible;
    }
}
