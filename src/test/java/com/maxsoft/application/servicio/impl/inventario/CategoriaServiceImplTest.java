package com.maxsoft.application.servicio.impl.inventario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class CategoriaServiceImplTest {

    @Test
    void limpiaElNombre() {
        assertEquals("Frutas y Vegetales", CategoriaServiceImpl.limpiarNombre("  Frutas   y  Vegetales "));
    }

    @Test
    void rechazaNombreVacioOLargo() {
        assertThrows(IllegalArgumentException.class, () -> CategoriaServiceImpl.limpiarNombre("   "));
        assertThrows(IllegalArgumentException.class, () -> CategoriaServiceImpl.limpiarNombre(null));
        assertThrows(IllegalArgumentException.class, () -> CategoriaServiceImpl.limpiarNombre("x".repeat(46)));
    }
}
