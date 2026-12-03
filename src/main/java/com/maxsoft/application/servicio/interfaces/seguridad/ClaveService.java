package com.maxsoft.application.servicio.interfaces.seguridad;

/** Claves de los usuarios del sistema. */
public interface ClaveService {

    /**
     * El usuario cambia su propia clave: debe dar la actual. La nueva se
     * guarda cifrada y ya no se le pide cambiarla al entrar.
     *
     * @throws IllegalArgumentException si la actual no es correcta o la nueva
     *                                  no cumple (largo mínimo, igual a la
     *                                  actual, no coincide la confirmación)
     */
    void cambiarClave(String login, String actual, String nueva, String confirmacion);

    /** Si al usuario se le debe pedir una clave nueva antes de seguir. */
    boolean debeCambiarClave(String login);
}
