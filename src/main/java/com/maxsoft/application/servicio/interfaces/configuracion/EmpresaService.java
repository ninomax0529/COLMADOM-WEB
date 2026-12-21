package com.maxsoft.application.servicio.interfaces.configuracion;

/**
 * Datos del negocio (tabla empresa, un solo registro). Los tickets, facturas
 * y reportes los leen de ahí, así que un cambio sale en la próxima impresión.
 */
public interface EmpresaService {

    /** Los datos actuales (vacíos si todavía no hay registro). */
    DatosEmpresa datos();

    /** El logo actual, o null si no tiene. */
    byte[] logo();

    /**
     * Guarda lo que cambió y anota cada cambio en el historial de la
     * configuración.
     *
     * @param logoNuevo imagen nueva (PNG o JPG), o null para no cambiarla
     * @param quitarLogo true para dejar la empresa sin logo
     * @return cuántos datos cambiaron
     * @throws IllegalArgumentException si algún dato o el logo no es válido
     */
    int guardar(DatosEmpresa datos, byte[] logoNuevo, boolean quitarLogo, String usuario);
}
