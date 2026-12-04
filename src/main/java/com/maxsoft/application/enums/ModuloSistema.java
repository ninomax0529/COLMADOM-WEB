package com.maxsoft.application.enums;

/** Módulos del sistema, para agrupar los permisos en la pantalla. */
public enum ModuloSistema {
    VENTA("Venta / POS"),
    CLIENTES("Clientes"),
    CXC("Cuentas por cobrar"),
    CXP("Cuentas por pagar"),
    COMPRAS("Compras"),
    INVENTARIO("Inventario"),
    DELIVERY("Delivery"),
    SEGURIDAD("Seguridad");

    private final String descripcion;

    ModuloSistema(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getDescripcion() {
        return descripcion;
    }
}
