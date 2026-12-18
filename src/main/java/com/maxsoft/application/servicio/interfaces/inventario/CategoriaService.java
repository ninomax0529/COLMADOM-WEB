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
}
