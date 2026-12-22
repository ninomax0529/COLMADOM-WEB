package com.maxsoft.application.view.compra.orden;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.maxsoft.application.modelo.Proveedor;
import org.junit.jupiter.api.Test;

/** La fecha de entrega propuesta usa los días del suplidor o, si no tiene, los generales. */
class OrdenDeCompraViewTest {

    @Test
    void diasDeEntrega() {
        Proveedor p = new Proveedor(1);
        assertEquals(7, OrdenDeCompraView.diasEntrega(null, 7)); // sin suplidor
        assertEquals(7, OrdenDeCompraView.diasEntrega(p, 7)); // suplidor sin días propios
        p.setDiasEntrega(3);
        assertEquals(3, OrdenDeCompraView.diasEntrega(p, 7));
        p.setDiasEntrega(0); // entrega el mismo día
        assertEquals(0, OrdenDeCompraView.diasEntrega(p, 7));
    }
}
