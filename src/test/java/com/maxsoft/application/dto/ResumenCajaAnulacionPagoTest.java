package com.maxsoft.application.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** El pago a proveedor y su anulación van en líneas separadas y el esperado no cambia. */
class ResumenCajaAnulacionPagoTest {

    @Test
    void laAnulacionDelPagoSeVeAparteYDevuelveElEfectivo() {
        BigDecimal z = BigDecimal.ZERO;
        ResumenCajaDTO r = new ResumenCajaDTO(new BigDecimal("1000"), z, new BigDecimal("70"), z, new BigDecimal("500"),
                new BigDecimal("-566.40"), z, z, z, z, z, z)
                .conAnulacionesPagosProveedores(new BigDecimal("566.40"));

        assertEquals(0, new BigDecimal("-566.40").compareTo(r.getPagosProveedores()));
        assertEquals(0, new BigDecimal("566.40").compareTo(r.getAnulacionesPagosProveedores()));
        assertEquals(0, new BigDecimal("1570").compareTo(r.getEfectivoEsperado()));
    }

    @Test
    void laDevolucionAClienteSeVeAparteYSaleDelEsperado() {
        BigDecimal z = BigDecimal.ZERO;
        ResumenCajaDTO r = new ResumenCajaDTO(new BigDecimal("1000"), z, new BigDecimal("300"), z, z, z, z, z, z, z, z, z)
                .conDevolucionesVentas(new BigDecimal("-120"));

        assertEquals(0, new BigDecimal("300").compareTo(r.getVentasEfectivo()));
        assertEquals(0, new BigDecimal("-120").compareTo(r.getDevolucionesVentas()));
        assertEquals(0, new BigDecimal("1180").compareTo(r.getEfectivoEsperado()));
    }

    @Test
    void laVentaAnuladaSeVeAparteYSaleDelEsperado() {
        BigDecimal z = BigDecimal.ZERO;
        ResumenCajaDTO r = new ResumenCajaDTO(new BigDecimal("1000"), z, new BigDecimal("500"), z, z, z, z, z, z, z, z, z)
                .conAnulacionesVentas(new BigDecimal("-200"));

        assertEquals(0, new BigDecimal("500").compareTo(r.getVentasEfectivo()));
        assertEquals(0, new BigDecimal("-200").compareTo(r.getAnulacionesVentas()));
        assertEquals(0, new BigDecimal("1300").compareTo(r.getEfectivoEsperado()));
    }
}
