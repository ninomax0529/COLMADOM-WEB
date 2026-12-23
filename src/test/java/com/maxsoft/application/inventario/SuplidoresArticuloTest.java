package com.maxsoft.application.inventario;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.modelo.ArticuloProveedor;
import com.maxsoft.application.modelo.Proveedor;
import com.maxsoft.application.servicio.interfaces.inventario.ArticuloService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Lista de suplidores del artículo (principal + alternos). */
class SuplidoresArticuloTest {

    private static ArticuloProveedor fila(int codigo, String nombre) {
        Proveedor p = new Proveedor();
        p.setCodigo(codigo);
        p.setNombre(nombre);
        return new ArticuloProveedor(p);
    }

    @Test
    void listaValida() {
        ArticuloProveedor a = fila(1, "Comserva");
        a.setDescuento(new BigDecimal("5"));
        a.setCantidadMinima(new BigDecimal("12"));
        assertNull(ArticuloService.problemaSuplidores(List.of(a, fila(2, "Teófilo"))));
        assertNull(ArticuloService.problemaSuplidores(List.of()));
        assertNull(ArticuloService.problemaSuplidores(null));
    }

    @Test
    void suplidorRepetidoODatosFueraDeRango() {
        assertTrue(ArticuloService.problemaSuplidores(List.of(fila(1, "Comserva"), fila(1, "Comserva")))
                .contains("dos veces"));
        ArticuloProveedor d = fila(3, "Bepensa");
        d.setDescuento(new BigDecimal("101"));
        assertTrue(ArticuloService.problemaSuplidores(List.of(d)).contains("descuento"));
        ArticuloProveedor m = fila(4, "Nestlé");
        m.setCantidadMinima(new BigDecimal("-1"));
        assertTrue(ArticuloService.problemaSuplidores(List.of(m)).contains("negativa"));
        assertTrue(ArticuloService.problemaSuplidores(List.of(new ArticuloProveedor())).contains("sin suplidor"));
    }
}
