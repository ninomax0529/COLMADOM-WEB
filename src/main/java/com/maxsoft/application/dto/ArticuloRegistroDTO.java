/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.maxsoft.application.dto;

import com.maxsoft.application.modelo.Articulo;
import com.maxsoft.application.modelo.ArticuloAlmacen;
import com.maxsoft.application.modelo.ArticuloEmpaque;

import java.io.Serializable;
import java.util.List;

public class ArticuloRegistroDTO implements Serializable {

    private Articulo articulo;
    private List<ArticuloAlmacen> almacenes; // 🔥 Ahora soporta múltiples almacenes
    private List<ArticuloEmpaque> empaques;

    public ArticuloRegistroDTO() {
    }

    public ArticuloRegistroDTO(Articulo articulo, List<ArticuloAlmacen> almacenes, List<ArticuloEmpaque> empaques) {
        this.articulo = articulo;
        this.almacenes = almacenes;
        this.empaques = empaques;
    }

    public Articulo getArticulo() { return articulo; }
    public void setArticulo(Articulo articulo) { this.articulo = articulo; }

    public List<ArticuloAlmacen> getAlmacenes() { return almacenes; }
    public void setAlmacenes(List<ArticuloAlmacen> almacenes) { this.almacenes = almacenes; }

    public List<ArticuloEmpaque> getEmpaques() { return empaques; }
    public void setEmpaques(List<ArticuloEmpaque> empaques) { this.empaques = empaques; }

    /** Presentaciones guardadas que se quitaron en la ficha y nunca se usaron: se borran al guardar. */
    private List<Integer> empaquesABorrar = new java.util.ArrayList<>();

    public List<Integer> getEmpaquesABorrar() { return empaquesABorrar; }
    public void setEmpaquesABorrar(List<Integer> empaquesABorrar) {
        this.empaquesABorrar = empaquesABorrar != null ? empaquesABorrar : new java.util.ArrayList<>();
    }

    /**
     * Suplidores del artículo en orden de prioridad (el primero es el
     * principal). null = no se tocan los que tiene.
     */
    private List<com.maxsoft.application.modelo.ArticuloProveedor> proveedores;

    public List<com.maxsoft.application.modelo.ArticuloProveedor> getProveedores() { return proveedores; }
    public void setProveedores(List<com.maxsoft.application.modelo.ArticuloProveedor> proveedores) {
        this.proveedores = proveedores;
    }
}