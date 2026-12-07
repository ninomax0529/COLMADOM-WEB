/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.maxsoft.application.servicio.interfaces.inventario;

import com.maxsoft.application.modelo.ArticuloEmpaque;
import java.util.List;
import java.util.Optional;

public interface ArticuloEmpaqueService {

    List<ArticuloEmpaque> getArticuloEmpaqueParaVenta();

    /**
     * Veces que se vendió cada presentación en los últimos {@code dias} días
     * (código de ArticuloEmpaque → líneas de factura no anuladas). Las que no
     * se vendieron no aparecen en el mapa.
     */
    java.util.Map<Integer, Long> vecesVendidoUltimosDias(int dias);

    /** Las presentaciones activas del artículo (las que se pueden comprar, vender o mover). */
    List<ArticuloEmpaque> getPorArticulo(Integer codArticulo);

    /** Todas, también las inactivas (para la ficha del artículo). */
    List<ArticuloEmpaque> getPorArticuloTodas(Integer codArticulo);

    /** Si la presentación ya se usó en algún documento o en el kardex (no se puede borrar). */
    boolean enUso(Integer codigo);

    Optional<ArticuloEmpaque> getPorCodigoBarra(String codigoBarra);

    Optional<ArticuloEmpaque> getEmpaqueBase(Integer codArticulo);

    ArticuloEmpaque guardar(ArticuloEmpaque empaque);

    void guardarLista(List<ArticuloEmpaque> empaques, String usuario);
    List<ArticuloEmpaque> buscarPorDescripcionEfectivo(String filtro);
    
    void actualizarCodigoBarra(Integer empaqueId, String nuevoCodigo);

    /** Todas las presentaciones (con artículo y unidad), para revisar sus códigos de barras. */
    List<ArticuloEmpaque> listarTodos();

    /**
     * Le asigna a la presentación un código de barras interno único (EAN-13
     * que empieza por 2, de uso dentro del negocio) y lo devuelve.
     */
    String asignarCodigoInterno(Integer empaqueId);

    // AGREGA ESTA LÍNEA:
    List<ArticuloEmpaque> buscarPorDescripcionEfectivoPaginado(String filtro, int offset, int limit);
    
    

    void eliminar(Integer codigo);
}
