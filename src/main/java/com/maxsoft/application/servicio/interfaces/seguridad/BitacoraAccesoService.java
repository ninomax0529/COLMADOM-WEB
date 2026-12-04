package com.maxsoft.application.servicio.interfaces.seguridad;

import com.maxsoft.application.enums.EventoAcceso;
import com.maxsoft.application.modelo.BitacoraAcceso;
import java.time.LocalDate;
import java.util.List;

/**
 * Bitácora de acceso. Registrar nunca falla hacia afuera (un error solo va al
 * log) y se guarda en su propia transacción, así queda aunque la operación
 * que lo provocó se eche atrás (p. ej. una clave de supervisor incorrecta).
 */
public interface BitacoraAccesoService {

    /** Máximo de filas que muestra la pantalla. */
    int LIMITE_CONSULTA = 2000;

    /**
     * @param usuario el usuario escrito o afectado
     * @param ip      el equipo; si es null se toma de la petición actual
     */
    void registrar(EventoAcceso evento, String usuario, String detalle, String ip);

    /** Igual, tomando la IP de la petición actual. */
    default void registrar(EventoAcceso evento, String usuario, String detalle) {
        registrar(evento, usuario, detalle, null);
    }

    /**
     * Consulta para el administrador.
     *
     * @param usuario parte del usuario, o vacío para todos
     * @param evento  null para todos
     */
    List<BitacoraAcceso> buscar(LocalDate desde, LocalDate hasta, String usuario, EventoAcceso evento);
}
