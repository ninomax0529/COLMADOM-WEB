package com.maxsoft.application.util;

import com.maxsoft.application.servicio.interfaces.venta.EfectivoInsuficienteException;
import java.util.Map;

/**
 * Mensajes de negocio con datos, que {@code ClaseUtil} muestra en un diálogo
 * centrado en vez de una notificación. Formato del texto:
 * <pre>
 * Título
 * Etiqueta: valor
 * Etiqueta: valor      (la última fila se resalta en rojo)
 * </pre>
 * Solo se reconocen los títulos registrados aquí, cada uno con su texto de ayuda.
 */
public final class MensajeDetallado {

    public static final String DOCUMENTO_YA_RECIBIDO = "Este documento ya fue recibido";

    private static final Map<String, String> AYUDA = Map.of(
            EfectivoInsuficienteException.TITULO,
            "Registre un fondo extra en la caja o hágalo a crédito.",
            DOCUMENTO_YA_RECIBIDO,
            "Si es otro conduce, verifique el número. Si hay que corregir la recepción anterior, anúlela primero.");

    private MensajeDetallado() {
    }

    /** Arma el mensaje: título y pares etiqueta, valor. */
    public static String de(String titulo, String... etiquetaValor) {
        StringBuilder sb = new StringBuilder(titulo);
        for (int i = 0; i + 1 < etiquetaValor.length; i += 2) {
            sb.append('\n').append(etiquetaValor[i]).append(": ").append(etiquetaValor[i + 1]);
        }
        return sb.toString();
    }

    /** ¿Es un mensaje que va en el diálogo? */
    public static boolean esMensaje(String mensaje) {
        if (mensaje == null) {
            return false;
        }
        int salto = mensaje.indexOf('\n');
        return salto > 0 && AYUDA.containsKey(mensaje.substring(0, salto));
    }

    /** Texto de ayuda que va debajo de los datos. */
    public static String ayuda(String titulo) {
        return AYUDA.getOrDefault(titulo, "");
    }
}
