package com.maxsoft.application.servicio.interfaces.cxp;

import com.maxsoft.application.modelo.FacturaDeCompra;
import java.math.BigDecimal;
import java.util.List;

/**
 * Anular una factura de compra con todo lo que movió: sus pagos (el efectivo
 * vuelve a la caja y el crédito a las notas de crédito) y, si vino de una
 * recepción, la recepción completa (inventario, costo, orden de compra y vacíos).
 */
public interface AnulacionFacturaCompraService {

    /** Lo que va a pasar si se anula, y lo que lo impide. No cambia nada. */
    Previa previa(Integer factura);

    /** Anula la factura y todo lo que movió, en una sola transacción. El motivo es obligatorio. */
    FacturaDeCompra anular(Integer factura, String motivo, String usuario);

    /**
     * Vista previa de la anulación.
     *
     * @param efectos lo que se va a hacer, una línea por movimiento
     * @param bloqueos lo que impide anular (vacía si se puede)
     * @param efectivoACaja dinero que vuelve a la gaveta
     */
    record Previa(Integer factura, String titulo, List<String> efectos, List<String> bloqueos,
            BigDecimal efectivoACaja) {

        public boolean puedeAnular() {
            return bloqueos.isEmpty();
        }
    }
}
