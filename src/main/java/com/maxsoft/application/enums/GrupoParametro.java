package com.maxsoft.application.enums;

/** Secciones (pestañas) de la pantalla de Configuración. */
public enum GrupoParametro {
    EMPRESA("Empresa", 2),
    VENTAS("Ventas / POS", 3),
    DELIVERY("Delivery", 3),
    INVENTARIO("Inventario", 4),
    IMPRESION("Impresión y fotos", 5),
    SEGURIDAD("Seguridad", 5);

    private final String descripcion;
    /** Fase del plan en que se completa la sección (aviso mientras no tenga parámetros). */
    private final int fase;

    GrupoParametro(String descripcion, int fase) {
        this.descripcion = descripcion;
        this.fase = fase;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public int getFase() {
        return fase;
    }
}
