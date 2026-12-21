package com.maxsoft.application.util;

/**
 * Días para marcar un lote como "vence pronto" (crítico) y "próximo a
 * vencer". Los pone la configuración (LOTE_DIAS_CRITICO y LOTE_DIAS_PROXIMO)
 * al cargar o guardar; varias pantallas los usan desde métodos estáticos.
 */
public final class VencimientoLoteUtil {

    public static final int CRITICO_INICIAL = 7;
    public static final int PROXIMO_INICIAL = 30;

    private static volatile int diasCritico = CRITICO_INICIAL;
    private static volatile int diasProximo = PROXIMO_INICIAL;

    private VencimientoLoteUtil() {
    }

    public static int diasCritico() {
        return diasCritico;
    }

    public static int diasProximo() {
        return diasProximo;
    }

    /** Solo la configuración los cambia; valores sin sentido vuelven a los de siempre. */
    public static synchronized void setDias(int critico, int proximo) {
        if (critico > 0 && proximo > critico) {
            diasCritico = critico;
            diasProximo = proximo;
        } else {
            diasCritico = CRITICO_INICIAL;
            diasProximo = PROXIMO_INICIAL;
        }
    }
}
