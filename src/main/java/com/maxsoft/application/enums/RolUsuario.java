package com.maxsoft.application.enums;

/**
 * Rol de un usuario del sistema. Administrador, Supervisor y Cajero forman
 * una escalera: el administrador incluye al supervisor y el supervisor al
 * cajero. El Auditor queda fuera de la escalera: es de solo lectura (nunca
 * tiene permisos de tipo Acción) y no incluye ni es incluido por otro rol.
 * <p>
 * <b>El nombre se guarda en usuario.rol y permiso_rol.rol: no renombrar.</b>
 */
public enum RolUsuario {
    ADMINISTRADOR("Administrador"),
    SUPERVISOR("Supervisor"),
    CAJERO("Cajero"),
    AUDITOR("Auditor");

    /** Nombres de rol para {@code @RolesAllowed} (sin el prefijo ROLE_). */
    public static final String R_ADMINISTRADOR = "ADMINISTRADOR";
    public static final String R_SUPERVISOR = "SUPERVISOR";
    public static final String R_CAJERO = "CAJERO";
    public static final String R_AUDITOR = "AUDITOR";

    private final String descripcion;

    RolUsuario(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getDescripcion() {
        return descripcion;
    }

    /** Este rol y los que incluye (p. ej. ADMINISTRADOR → los tres de la escalera). */
    public java.util.List<RolUsuario> incluidos() {
        return switch (this) {
            case ADMINISTRADOR -> java.util.List.of(ADMINISTRADOR, SUPERVISOR, CAJERO);
            case SUPERVISOR -> java.util.List.of(SUPERVISOR, CAJERO);
            case CAJERO -> java.util.List.of(CAJERO);
            case AUDITOR -> java.util.List.of(AUDITOR);
        };
    }

    /** Puede autorizar como supervisor (lote vencido, etc.). */
    public boolean esSupervisor() {
        return this == ADMINISTRADOR || this == SUPERVISOR;
    }

    /** Solo puede mirar: nunca tiene permisos de tipo Acción. */
    public boolean soloLectura() {
        return this == AUDITOR;
    }
}
