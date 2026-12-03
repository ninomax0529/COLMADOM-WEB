package com.maxsoft.application.enums;

/**
 * Rol de un usuario del sistema. Cada rol incluye lo del siguiente:
 * el administrador puede todo lo del supervisor, y el supervisor todo lo del
 * cajero.
 */
public enum RolUsuario {
    ADMINISTRADOR("Administrador"),
    SUPERVISOR("Supervisor"),
    CAJERO("Cajero");

    /** Nombres de rol para {@code @RolesAllowed} (sin el prefijo ROLE_). */
    public static final String R_ADMINISTRADOR = "ADMINISTRADOR";
    public static final String R_SUPERVISOR = "SUPERVISOR";
    public static final String R_CAJERO = "CAJERO";

    private final String descripcion;

    RolUsuario(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getDescripcion() {
        return descripcion;
    }

    /** Este rol y los que incluye (p. ej. ADMINISTRADOR → los tres). */
    public java.util.List<RolUsuario> incluidos() {
        return java.util.Arrays.stream(values()).filter(r -> r.ordinal() >= ordinal()).toList();
    }

    /** Puede autorizar como supervisor (lote vencido, etc.). */
    public boolean esSupervisor() {
        return this == ADMINISTRADOR || this == SUPERVISOR;
    }
}
