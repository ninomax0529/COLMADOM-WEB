package com.maxsoft.application.servicio.interfaces.inventario;

import com.maxsoft.application.modelo.Categoria;
import java.util.List;

/** Categorías de artículos (filtran el catálogo del POS). */
public interface CategoriaService {

    /** Categorías habilitadas, en orden de creación. */
    List<Categoria> listarHabilitadas();

    /** Todas las de la tabla categoria (también las deshabilitadas), por nombre. */
    List<Categoria> listarTodas();

    /**
     * Devuelve la categoría con ese nombre (sin distinguir mayúsculas); si no
     * existe, la crea habilitada.
     */
    Categoria obtenerOCrear(String nombre, String usuario);

    /** Cuántos artículos tiene cada categoría (por código); las vacías no salen. */
    java.util.Map<Integer, Long> articulosPorCategoria();

    /**
     * Crea (codigo null) o actualiza el nombre y si está habilitada. El nombre
     * no puede repetirse (sin distinguir mayúsculas).
     *
     * @throws IllegalArgumentException si el nombre está vacío, es largo o ya existe
     */
    Categoria guardar(Integer codigo, String nombre, boolean habilitada, String usuario);

    /**
     * Borra una categoría sin artículos ni subcategorías.
     *
     * @throws IllegalArgumentException si la usan artículos (deshabilítela)
     */
    void eliminar(Integer codigo);
}
