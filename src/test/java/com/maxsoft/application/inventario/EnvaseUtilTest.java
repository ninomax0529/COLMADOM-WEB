package com.maxsoft.application.inventario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.maxsoft.application.util.EnvaseUtil;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class EnvaseUtilTest {

    @Test
    void entranYSalenVacios() {
        assertEquals(30, EnvaseUtil.nuevoSaldo(24, 6));
        assertEquals(18, EnvaseUtil.nuevoSaldo(24, -6));
        assertEquals(0, EnvaseUtil.nuevoSaldo(6, -6));
    }

    @Test
    void noQuedanVaciosNegativos() {
        assertThrows(IllegalArgumentException.class, () -> EnvaseUtil.nuevoSaldo(5, -6));
    }

    @Test
    void conteoDaLaDiferencia() {
        assertEquals(-4, EnvaseUtil.diferenciaConteo(24, 20));
        assertEquals(6, EnvaseUtil.diferenciaConteo(0, 6));
        assertEquals(0, EnvaseUtil.diferenciaConteo(10, 10));
        assertThrows(IllegalArgumentException.class, () -> EnvaseUtil.diferenciaConteo(10, -1));
    }

    @Test
    void valorDeLosVacios() {
        assertEquals(0, new BigDecimal("300.00").compareTo(EnvaseUtil.valor(20, new BigDecimal("15.00"))));
        assertEquals(0, BigDecimal.ZERO.compareTo(EnvaseUtil.valor(20, null)));
    }
}
