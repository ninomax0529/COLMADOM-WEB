package com.maxsoft.application.venta;

import com.maxsoft.application.util.BalanzaUtil;
import com.maxsoft.application.util.BalanzaUtil.Valor;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BalanzaUtilTest {

    @Test
    void etiquetaConPrecio() {
        // 20 | PLU 00085 | RD$ 010.00 | verificador 8
        BalanzaUtil.Lectura l = BalanzaUtil.leer("2000085010008", Valor.PRECIO).orElseThrow();
        assertEquals(85, l.plu());
        assertEquals(0, new BigDecimal("10.00").compareTo(l.valor()));
        // Papa a RD$ 60: 10 / 60 = 0.1667 lb
        assertEquals(new BigDecimal("0.1667"), BalanzaUtil.cantidad(l, Valor.PRECIO, new BigDecimal("60")));
    }

    @Test
    void etiquetaConPeso() {
        // 20 | PLU 00085 | 1.667 lb | verificador 3
        BalanzaUtil.Lectura l = BalanzaUtil.leer("2000085016673", Valor.PESO).orElseThrow();
        assertEquals(85, l.plu());
        assertEquals(new BigDecimal("1.667"), BalanzaUtil.cantidad(l, Valor.PESO, new BigDecimal("60")));
    }

    @Test
    void rechazaLoQueNoEsEtiquetaDeBalanza() {
        assertTrue(BalanzaUtil.leer("2000085010007", Valor.PRECIO).isEmpty(), "verificador malo");
        assertTrue(BalanzaUtil.leer("7460001234565", Valor.PRECIO).isEmpty(), "producto normal");
        assertTrue(BalanzaUtil.leer("100", Valor.PRECIO).isEmpty());
        assertTrue(BalanzaUtil.leer(null, Valor.PRECIO).isEmpty());
        BalanzaUtil.Lectura l = BalanzaUtil.leer("2000085010008", Valor.PRECIO).orElseThrow();
        assertNull(BalanzaUtil.cantidad(l, Valor.PRECIO, BigDecimal.ZERO), "sin precio");
    }

    @Test
    void valorDeLaConfiguracion() {
        assertEquals(Valor.PESO, Valor.de(" peso "));
        assertEquals(Valor.PRECIO, Valor.de(null));
        assertEquals(Valor.PRECIO, Valor.de("otro"));
    }
}
