package com.maxsoft.application.dto;

import java.math.BigDecimal;
import java.util.Date;

/**
 * Una orden de compra en la consulta: solo lo que se muestra en la lista, sin
 * el detalle (que se carga al abrir la orden).
 */
public record OrdenCompraResumenDTO(Integer codigo, String numero, Integer proveedorCodigo, String proveedor,
        Date fecha, Date fechaEntrega, String estado, String completada, Boolean anulada, String comentario,
        BigDecimal subtotal, BigDecimal totalItbis, BigDecimal total, String origen) {

    /** Generada por la reposición (punto de reorden), con el botón o la automática nocturna. */
    public boolean esReposicion() {
        return "REPOSICION".equalsIgnoreCase(origen) || esAutomatica();
    }

    /** Generada por la reposición automática nocturna, sin que nadie la pidiera. */
    public boolean esAutomatica() {
        return "AUTOMATICA".equalsIgnoreCase(origen);
    }

    public boolean esAnulada() {
        return Boolean.TRUE.equals(anulada);
    }

    public boolean esCompletada() {
        return "SI".equalsIgnoreCase(completada) || "COMPLETADA".equalsIgnoreCase(estado);
    }

    /** Ya se recibió una parte y todavía le queda mercancía por recibir. */
    public boolean esParcial() {
        return !esAnulada() && !esCompletada() && "PARCIAL".equalsIgnoreCase(estado);
    }

    public boolean esPendiente() {
        return !esAnulada() && !esCompletada() && !esParcial();
    }

    /** El número, o el código si la orden no tiene. */
    public String numeroVisible() {
        return numero != null && !numero.isBlank() ? numero : "#" + codigo;
    }
}
