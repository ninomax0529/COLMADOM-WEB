package com.maxsoft.application.enums;

/** Qué pasó en un registro de la bitácora de acceso. */
public enum EventoAcceso {
    ENTRADA("Entró", false),
    CLAVE_INCORRECTA("Clave incorrecta", true),
    BLOQUEADO("Bloqueado", true),
    DESHABILITADO("Deshabilitado", true),
    SALIDA("Salió", false),
    SESION_VENCIDA("Sesión vencida por inactividad", false),
    AUTORIZACION("Autorización de supervisor", false),
    AUTORIZACION_FALLIDA("Autorización fallida", true),
    CAMBIO_CLAVE("Cambió su clave", false),
    CLAVE_RESTABLECIDA("Clave restablecida", false),
    PERMISOS_CAMBIADOS("Cambio de permisos", false);

    private final String descripcion;
    /** Se resalta en la pantalla (fallos y bloqueos). */
    private final boolean alerta;

    EventoAcceso(String descripcion, boolean alerta) {
        this.descripcion = descripcion;
        this.alerta = alerta;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public boolean isAlerta() {
        return alerta;
    }
}
