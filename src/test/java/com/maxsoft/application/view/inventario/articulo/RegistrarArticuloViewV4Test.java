package com.maxsoft.application.view.inventario.articulo;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** Mínimo (punto de reorden) y máximo del artículo. */
class RegistrarArticuloViewV4Test {

    @Test
    void elMaximoNoPuedeSerMenorQueElMinimo() {
        assertNull(RegistrarArticuloViewV4.problemaMinMax(new BigDecimal("5"), new BigDecimal("12")));
        assertNull(RegistrarArticuloViewV4.problemaMinMax(new BigDecimal("5"), new BigDecimal("5")));
        assertNotNull(RegistrarArticuloViewV4.problemaMinMax(new BigDecimal("5"), new BigDecimal("3")));
        // Sin máximo (vacío o 0) se repone hasta el mínimo
        assertNull(RegistrarArticuloViewV4.problemaMinMax(new BigDecimal("5"), null));
        assertNull(RegistrarArticuloViewV4.problemaMinMax(new BigDecimal("5"), BigDecimal.ZERO));
        assertNull(RegistrarArticuloViewV4.problemaMinMax(null, new BigDecimal("3")));
    }
}
