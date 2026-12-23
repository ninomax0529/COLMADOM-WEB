package com.maxsoft.application.servicio.interfaces.inventario;

import java.util.List;

/**
 * La venta toma mercancía de lotes vencidos y Configuración dice «No se
 * vende»: se rechaza aunque haya un supervisor. El POS lo muestra en un
 * diálogo con los artículos afectados.
 */
public class LoteVencidoBloqueadoException extends IllegalStateException {

    private static final long serialVersionUID = 1L;

    private final List<String> lineas;

    public LoteVencidoBloqueadoException(List<String> lineas) {
        super("No se vende mercancía de lotes vencidos (Configuración):\n" + String.join("\n", lineas)
                + "\nQuite esa cantidad del ticket; lo vencido va a merma.");
        this.lineas = List.copyOf(lineas);
    }

    /** Una línea por artículo afectado, lista para mostrar. */
    public List<String> getLineas() {
        return lineas;
    }
}
