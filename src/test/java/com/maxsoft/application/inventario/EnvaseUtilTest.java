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
        // 2 cascos a RD$ 300
        assertEquals(0, new BigDecimal("600").compareTo(EnvaseUtil.valor(2, new BigDecimal("300"))));
        assertEquals(0, BigDecimal.ZERO.compareTo(EnvaseUtil.valor(20, null)));
    }

    @Test
    void elCascoEsUnEnvaseAunqueLleve12() {
        assertEquals(1, EnvaseUtil.envasesLlevados(12, 12));
        assertEquals(2, EnvaseUtil.envasesLlevados(24, 12));
        assertEquals(1, EnvaseUtil.envasesLlevados(20, 12));
        // Sueltas que no completan un casco no cuentan
        assertEquals(0, EnvaseUtil.envasesLlevados(5, 12));
        // Garrafón: cada uno es un envase
        assertEquals(3, EnvaseUtil.envasesLlevados(3, 1));
    }

    @Test
    void seCobraCadaEnvaseQueNoTrajo() {
        assertEquals(0, EnvaseUtil.envasesACobrar(1, 1));
        assertEquals(1, EnvaseUtil.envasesACobrar(1, 0));
        assertEquals(1, EnvaseUtil.envasesACobrar(2, 1));
        assertEquals(0, EnvaseUtil.envasesACobrar(1, 3));
    }
}
