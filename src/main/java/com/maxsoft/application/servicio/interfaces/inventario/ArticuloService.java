/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.maxsoft.application.servicio.interfaces.inventario;

import com.maxsoft.application.dto.ArticuloRegistroDTO;
import com.maxsoft.application.modelo.Articulo;
import java.util.List;

/**
 *
 * @author Maximiliano
 */
public interface ArticuloService {

    Articulo guardar(Articulo art);

    Articulo buscarPorCodigo(int codigo);

    void eliminarArticulo(int codigo);

    List<Articulo> getLista();
    
    Articulo guardarArticuloCompleto(ArticuloRegistroDTO dto);

    /** Los suplidores del artículo, el principal (prioridad 1) primero. */
    List<com.maxsoft.application.modelo.ArticuloProveedor> suplidoresDe(Integer articulo);

    /**
     * Qué está mal en la lista de suplidores de un artículo (null si nada):
     * sin suplidor, repetido, descuento fuera de 0–100 o mínimo negativo.
     */
    static String problemaSuplidores(List<com.maxsoft.application.modelo.ArticuloProveedor> lista) {
        if (lista == null) {
            return null;
        }
        java.util.Set<Integer> vistos = new java.util.HashSet<>();
        for (com.maxsoft.application.modelo.ArticuloProveedor ap : lista) {
            if (ap.getProveedor() == null || ap.getProveedor().getCodigo() == null) {
                return "Hay una fila de suplidor sin suplidor.";
            }
            String nombre = ap.getProveedor().getNombre();
            if (!vistos.add(ap.getProveedor().getCodigo())) {
                return "El suplidor «" + nombre + "» está dos veces en la lista.";
            }
            if (ap.getDescuento() != null && (ap.getDescuento().signum() < 0
                    || ap.getDescuento().compareTo(java.math.BigDecimal.valueOf(100)) > 0)) {
                return "El descuento de «" + nombre + "» debe estar entre 0 y 100.";
            }
            if (ap.getCantidadMinima() != null && ap.getCantidadMinima().signum() < 0) {
                return "La cantidad mínima de «" + nombre + "» no puede ser negativa.";
            }
        }
        return null;
    }

}
