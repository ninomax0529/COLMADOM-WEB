package com.maxsoft.application.view.componente.pos;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.maxsoft.application.modelo.Articulo;
import com.maxsoft.application.modelo.ArticuloEmpaque;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MasVendidosTest {

    private static ArticuloEmpaque empaque(int codigoEmpaque, int codigoArticulo) {
        Articulo a = new Articulo();
        a.setCodigo(codigoArticulo);
        ArticuloEmpaque ae = new ArticuloEmpaque();
        ae.setCodigo(codigoEmpaque);
        ae.setArticulo(a);
        return ae;
    }

    @Test
    void sumaPresentacionesOrdenaYCorta() {
        // Artículo 9: unidad (5 ventas) + paquete (4) = 9; artículo 27: 7; 38: 1; 2: nunca
        List<ArticuloEmpaque> catalogo = List.of(
                empaque(100, 9), empaque(101, 9), empaque(200, 27), empaque(300, 38), empaque(400, 2));
        Map<Integer, Long> veces = Map.of(100, 5L, 101, 4L, 200, 7L, 300, 1L);

        assertEquals(List.of(9, 27, 38),
                List.copyOf(PanelProductos.articulosDeMayorRotacion(catalogo, veces, 40)));
        assertEquals(List.of(9, 27),
                List.copyOf(PanelProductos.articulosDeMayorRotacion(catalogo, veces, 2)));
    }

    @Test
    void sinVentasNoHayMasVendidos() {
        assertEquals(0, PanelProductos.articulosDeMayorRotacion(
                List.of(empaque(1, 1)), Map.of(), 40).size());
    }
}
