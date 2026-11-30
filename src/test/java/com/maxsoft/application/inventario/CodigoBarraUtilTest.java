package com.maxsoft.application.inventario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.maxsoft.application.util.CodigoBarraUtil;
import com.maxsoft.application.util.CodigoBarraUtil.Problema;
import com.maxsoft.application.util.CodigoBarraUtil.Tipo;
import org.junit.jupiter.api.Test;

class CodigoBarraUtilTest {

    @Test
    void reconoceEanValidos() {
        assertEquals(Tipo.EAN13, CodigoBarraUtil.tipo("7501031311309"));
        assertEquals(Tipo.EAN13, CodigoBarraUtil.tipo(" 4006381333931 "));
        assertEquals(Tipo.EAN8, CodigoBarraUtil.tipo("96385074"));
        assertEquals(Tipo.UPCA, CodigoBarraUtil.tipo("036000291452"));
    }

    @Test
    void eanConDigitoMaloVaEnCode128() {
        assertEquals(Tipo.CODE128, CodigoBarraUtil.tipo("7501031311308"));
        assertEquals(Tipo.CODE128, CodigoBarraUtil.tipo("200000000001"));
    }

    @Test
    void codigosInternosVanEnCode128() {
        assertEquals(Tipo.CODE128, CodigoBarraUtil.tipo("7100"));
        assertEquals(Tipo.CODE128, CodigoBarraUtil.tipo("53"));
        assertEquals(Tipo.CODE128, CodigoBarraUtil.tipo("ABC-12"));
    }

    @Test
    void invalidos() {
        assertEquals(Tipo.INVALIDO, CodigoBarraUtil.tipo(null));
        assertEquals(Tipo.INVALIDO, CodigoBarraUtil.tipo("   "));
        assertEquals(Tipo.INVALIDO, CodigoBarraUtil.tipo("AÑO"));
        assertEquals(Tipo.INVALIDO, CodigoBarraUtil.tipo("1".repeat(CodigoBarraUtil.MAXIMO_CODE128 + 1)));
    }

    @Test
    void codigoInternoEsEan13ValidoYUnico() {
        String c = CodigoBarraUtil.codigoInterno(200, 75);
        assertEquals("2000000000756", c);
        assertEquals(Tipo.EAN13, CodigoBarraUtil.tipo(c));
        assertEquals(Tipo.EAN13, CodigoBarraUtil.tipo(CodigoBarraUtil.codigoInterno(201, 75)));
        assertFalse(c.equals(CodigoBarraUtil.codigoInterno(200, 76)));
        assertThrows(IllegalArgumentException.class, () -> CodigoBarraUtil.codigoInterno(300, 1));
        assertThrows(IllegalArgumentException.class, () -> CodigoBarraUtil.codigoInterno(200, -1));
    }

    @Test
    void problemaDelCodigo() {
        assertEquals(Problema.SIN_CODIGO, CodigoBarraUtil.problema(null, false, false));
        assertEquals(Problema.SIN_CODIGO, CodigoBarraUtil.problema(" ", false, false));
        assertEquals(Problema.NO_VALIDO, CodigoBarraUtil.problema("AÑO", false, false));
        assertEquals(Problema.REPETIDO, CodigoBarraUtil.problema("7100", true, true));
        assertEquals(Problema.MUY_CORTO, CodigoBarraUtil.problema("1", false, true));
        assertEquals(Problema.CHOCA_CON_INTERNO, CodigoBarraUtil.problema("5100", false, true));
        assertNull(CodigoBarraUtil.problema("7501031311309", false, false));
        assertNull(CodigoBarraUtil.problema("7100", false, false));
    }

    @Test
    void digitoVerificador() {
        assertEquals(9, CodigoBarraUtil.digitoVerificador("750103131130"));
        assertEquals(1, CodigoBarraUtil.digitoVerificador("400638133393"));
        assertTrue(CodigoBarraUtil.digitoValido("4006381333931"));
        assertFalse(CodigoBarraUtil.digitoValido("4006381333932"));
    }
}
