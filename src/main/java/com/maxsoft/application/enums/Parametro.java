package com.maxsoft.application.enums;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

/**
 * Parámetros de la configuración general. Cada uno define su sección, tipo,
 * valor por defecto y límites; en la tabla {@code parametro_sistema} solo se
 * guardan los que el administrador cambió (si no hay fila, vale el valor por
 * defecto, que es como trabajaba el sistema antes).
 * <p>
 * <b>Al agregar un parámetro, ponerlo al final de su sección; no renombrar
 * los existentes</b> (el nombre es la clave guardada en la base, máximo 60).
 */
public enum Parametro {

    // ---------------------------------------------------------------- Empresa
    // (nombre, dirección, teléfono, RNC y logo están en la tabla empresa)
    TICKET_PIE_LINEA1(GrupoParametro.EMPRESA, Tipo.TEXTO, "¡GRACIAS POR SU COMPRA!", null, "100",
            "Pie del ticket: línea 1",
            "Primera línea al final del ticket de venta, en negrita. Déjela en blanco para no imprimirla."),
    TICKET_PIE_LINEA2(GrupoParametro.EMPRESA, Tipo.TEXTO, "Revise su mercancía al recibir.", null, "100",
            "Pie del ticket: línea 2",
            "Segunda línea al final del ticket de venta (políticas de devolución, redes sociales, etc.)."
            + " Déjela en blanco para no imprimirla."),

    // ---------------------------------------------------------------- Ventas / POS
    POS_MAS_VENDIDOS_DIAS(GrupoParametro.VENTAS, Tipo.ENTERO, "30", "1", "365",
            "Días de ventas para «Más vendidos»",
            "El catálogo del POS ordena y elige los «Más vendidos» según las ventas de estos últimos días."),
    POS_MAS_VENDIDOS_MAXIMO(GrupoParametro.VENTAS, Tipo.ENTERO, "40", "5", "200",
            "Cantidad de «Más vendidos»",
            "Cuántos artículos muestra el POS en «Más vendidos», la vista con que abre el catálogo."),
    VENTA_ITBIS_POR_DEFECTO(GrupoParametro.VENTAS, Tipo.DECIMAL, "18", "1", "30",
            "Tasa de ITBIS por defecto (%)",
            "Se cobra en los artículos gravados que no tienen tasa propia y es la que se propone al crear"
            + " un artículo. No cambia la tasa de los artículos que ya tienen una."),
    POS_DIAS_DEUDA_VIEJA(GrupoParametro.VENTAS, Tipo.ENTERO, "30", "1", "365",
            "Días para considerar vieja una deuda",
            "Al fiar en el POS, si el cliente debe desde hace más de estos días, «Debe desde» sale en rojo."),
    LOTE_VENTA_VENCIDO(GrupoParametro.VENTAS, LoteVencido.SUPERVISOR,
            "Venta de mercancía de lotes vencidos",
            "Qué pasa al vender cuando lo vigente no alcanza y la mercancía saldría de un lote vencido."
            + " «No se vende»: se rechaza la venta, ni con clave (lo vencido va a merma). «Con clave de"
            + " supervisor»: se vende solo si un supervisor la autoriza. «Se vende con aviso»: se vende, el"
            + " cajero ve el aviso y queda anotado en la venta.",
            LoteVencido.BLOQUEAR, "No se vende",
            LoteVencido.SUPERVISOR, "Con clave de supervisor",
            LoteVencido.AVISAR, "Se vende con aviso"),
    CXC_LIMITE_INICIAL(GrupoParametro.VENTAS, Tipo.DECIMAL, "500", "0", "1000000",
            "Límite de crédito de los clientes nuevos (RD$)",
            "Con este límite nace todo cliente nuevo, también el que crea el cajero en el POS. A un cliente"
            + " sin límite solo se le fía con la clave de un supervisor; con límite 0 no se le fía."),
    POS_EXISTENCIA_POCA(GrupoParametro.VENTAS, Tipo.DECIMAL, "5", "0", "1000",
            "Existencia «poca» por defecto",
            "La tarjeta del POS avisa en naranja cuando queda esta cantidad o menos. Solo se usa si ni el"
            + " mostrador ni el artículo tienen mínimo."),
    CAJA_HORA_CORTE(GrupoParametro.VENTAS, Tipo.ENTERO, "4", "0", "23",
            "Caja: hora de corte del día (0–23)",
            "Un turno de caja vale hasta esta hora del día siguiente a su día de trabajo. Con 4, un turno"
            + " abierto hoy debe cerrarse antes de las 4:00 a.m. de mañana (deja trabajar pasada la medianoche)."),
    CAJA_HORA_AVISO(GrupoParametro.VENTAS, Tipo.ENTERO, "22", "0", "23",
            "Caja: hora de recordar el cierre (0–23)",
            "Desde esta hora, el POS muestra una franja recordando cerrar la caja antes de la hora de corte."
            + " Con 22, el aviso sale desde las 10:00 p.m."),
    CAJA_BLOQUEAR_VENCIDA(GrupoParametro.VENTAS, Tipo.BOOLEANO, "true", null, null,
            "Caja: bloquear el turno vencido",
            "Pasada la hora de corte, el turno abierto solo permite cerrarlo (y liquidar su delivery): no se"
            + " vende ni se cobra en él hasta cerrarlo con su conteo. Si lo desactiva, solo se avisa."),

    // ---------------------------------------------------------------- Delivery
    DELIVERY_MINUTOS_AMARILLO(GrupoParametro.DELIVERY, Tipo.ENTERO, "20", "1", "600",
            "Minutos para pasar a amarillo",
            "En el Monitor de Deliveries, un pedido en la calle se pone amarillo desde estos minutos."),
    DELIVERY_MINUTOS_ROJO(GrupoParametro.DELIVERY, Tipo.ENTERO, "40", "2", "600",
            "Minutos para pasar a rojo",
            "Desde estos minutos el pedido se pone rojo y el monitor avisa con sonido. Debe ser mayor que"
            + " los de amarillo."),
    DELIVERY_MINUTOS_ALERTA_LIQUIDACION(GrupoParametro.DELIVERY, Tipo.ENTERO, "60", "1", "1440",
            "Minutos de alerta al liquidar",
            "En la liquidación de motoristas, el tiempo en ruta de un pedido sale en rojo desde estos minutos."),

    // ---------------------------------------------------------------- Inventario
    // Lotes y vencimientos
    LOTE_DIAS_CRITICO(GrupoParametro.INVENTARIO, Tipo.ENTERO, "7", "1", "90",
            "Lotes: días para «vence pronto»",
            "Un lote que vence en estos días o menos sale como crítico (alerta del módulo, análisis de merma"
            + " y «Lotes y vencimientos»)."),
    LOTE_DIAS_PROXIMO(GrupoParametro.INVENTARIO, Tipo.ENTERO, "30", "2", "365",
            "Lotes: días para «próximo a vencer»",
            "Un lote que vence en estos días o menos sale como próximo a vencer. Debe ser mayor que los de"
            + " «vence pronto»."),
    // Clasificación ABC (se aplica en el próximo cálculo: 2:00 a.m. o «Recalcular»)
    ABC_DIAS_PERIODO(GrupoParametro.INVENTARIO, Tipo.ENTERO, "90", "7", "730",
            "ABC: días de ventas que se analizan",
            "La clasificación ABC y la demanda diaria se calculan con las ventas de estos últimos días."),
    ABC_LIMITE_A(GrupoParametro.INVENTARIO, Tipo.DECIMAL, "80", "50", "98",
            "ABC: % acumulado de la clase A",
            "Los artículos que suman hasta este % de las ventas (y de la rotación) son clase A."),
    ABC_LIMITE_B(GrupoParametro.INVENTARIO, Tipo.DECIMAL, "95", "51", "99.9",
            "ABC: % acumulado de la clase B",
            "Hasta este % son clase B; el resto, C. Debe ser mayor que el de la clase A."),
    ABC_DIAS_NUEVO(GrupoParametro.INVENTARIO, Tipo.ENTERO, "30", "1", "365",
            "ABC: días para considerar nuevo un artículo",
            "Un artículo creado hace menos de estos días sale como «Nuevo» en vez de A, B o C."),
    ABC_DIAS_REPOSICION(GrupoParametro.INVENTARIO, Tipo.ENTERO, "7", "1", "90",
            "Mínimo sugerido: días de reposición",
            "Cada cuántos días llega el proveedor. El mínimo sugerido cubre la venta de estos días más los"
            + " de seguridad de la clase (un artículo nuevo usa los de la clase B)."),
    ABC_SEGURIDAD_A(GrupoParametro.INVENTARIO, Tipo.ENTERO, "3", "0", "60",
            "Mínimo sugerido: días de seguridad clase A",
            "Días extra de venta que se guardan para no quedarse sin los artículos A."),
    ABC_SEGURIDAD_B(GrupoParametro.INVENTARIO, Tipo.ENTERO, "2", "0", "60",
            "Mínimo sugerido: días de seguridad clase B", "Días extra de venta para los artículos B."),
    ABC_SEGURIDAD_C(GrupoParametro.INVENTARIO, Tipo.ENTERO, "1", "0", "60",
            "Mínimo sugerido: días de seguridad clase C", "Días extra de venta para los artículos C."),
    ABC_COMPRA_A(GrupoParametro.INVENTARIO, Tipo.ENTERO, "7", "1", "180",
            "Máximo sugerido: días de venta que se compran (A)",
            "El máximo sugerido es el mínimo más estos días de venta: cada cuánto se repone un artículo A."),
    ABC_COMPRA_B(GrupoParametro.INVENTARIO, Tipo.ENTERO, "10", "1", "180",
            "Máximo sugerido: días de venta que se compran (B)", "Igual, para los artículos B."),
    ABC_COMPRA_C(GrupoParametro.INVENTARIO, Tipo.ENTERO, "15", "1", "180",
            "Máximo sugerido: días de venta que se compran (C)", "Igual, para los artículos C."),
    // Conteo cíclico
    CONTEO_DIAS_A(GrupoParametro.INVENTARIO, Tipo.ENTERO, "7", "1", "365",
            "Conteo cíclico: cada cuántos días se cuenta un A",
            "Los artículos A se vuelven a contar cuando pasan estos días desde su último conteo."),
    CONTEO_DIAS_B(GrupoParametro.INVENTARIO, Tipo.ENTERO, "30", "1", "365",
            "Conteo cíclico: cada cuántos días se cuenta un B", "Igual, para los artículos B."),
    CONTEO_DIAS_C(GrupoParametro.INVENTARIO, Tipo.ENTERO, "90", "1", "365",
            "Conteo cíclico: cada cuántos días se cuenta un C", "Igual, para los artículos C."),
    CONTEO_POR_DIA(GrupoParametro.INVENTARIO, Tipo.ENTERO, "10", "1", "200",
            "Conteo cíclico: artículos por día",
            "Cuántos artículos propone contar el conteo cíclico cada día."),
    // Compras
    COMPRA_DIAS_ENTREGA(GrupoParametro.INVENTARIO, Tipo.ENTERO, "7", "0", "180",
            "Órdenes de compra: días de entrega",
            "La orden de compra propone como fecha de entrega la de la orden más estos días. Un suplidor con"
            + " sus propios «Días de entrega» usa los suyos."),
    COMPRA_REPOSICION_AUTOMATICA(GrupoParametro.INVENTARIO, Tipo.BOOLEANO, "false", null, null,
            "Generar órdenes de reposición cada noche",
            "A las 2:30 a.m. (o al encender la PC si estaba apagada) se crea una orden PENDIENTE por suplidor"
            + " con los artículos en su mínimo, como el botón «Generar» de Compras → Reposición. Los artículos"
            + " sin suplidor o sin presentación de compra se quedan para hacerlos a mano."),
    COMPRA_ELEGIR_MAS_BARATO(GrupoParametro.INVENTARIO, Tipo.BOOLEANO, "false", null, null,
            "Reposición: proponer el suplidor más barato",
            "En Compras → Reposición, si otro suplidor de la lista del artículo lo vendió más barato la última"
            + " vez (por unidad y con su descuento), la línea se propone con él en vez del principal. Se puede"
            + " cambiar en la pantalla. La reposición nocturna sigue el orden de la lista."),

    // ---------------------------------------------------------------- Impresión y fotos
    POS_IMPRIMIR_TICKET(GrupoParametro.IMPRESION, Tipo.BOOLEANO, "true", null, null,
            "Imprimir el ticket al facturar",
            "El POS imprime el ticket al cobrar, al fiar y al enviar un delivery. Si lo desactiva, el ticket"
            + " se imprime solo cuando el cliente lo pida, con «Reimprimir» (Alt+P)."),
    FOTO_LADO_MAXIMO(GrupoParametro.IMPRESION, Tipo.ENTERO, "500", "200", "1600",
            "Fotos: tamaño en píxeles",
            "Lado mayor con que se guarda la foto de un artículo. Más grande se ve más nítida pero pesa más y"
            + " el catálogo del POS carga más lento. Solo cambia las fotos que se suban después."),
    FOTO_CALIDAD(GrupoParametro.IMPRESION, Tipo.ENTERO, "85", "50", "100",
            "Fotos: calidad (%)",
            "Calidad JPEG de la foto guardada. Menos calidad, archivo más liviano. Solo cambia las fotos que"
            + " se suban después."),

    // ---------------------------------------------------------------- Seguridad
    SEGURIDAD_MINUTOS_INACTIVIDAD(GrupoParametro.SEGURIDAD, Tipo.ENTERO, "15", "0", "480",
            "Minutos sin uso para cerrar la sesión",
            "Si nadie usa la pantalla en estos minutos, la sesión se cierra (un minuto antes avisa). 0 = no"
            + " se cierra nunca. En el POS no se cierra. Vale para las pantallas que se abran después."),
    SEGURIDAD_INTENTOS_MAXIMOS(GrupoParametro.SEGURIDAD, Tipo.ENTERO, "5", "3", "20",
            "Intentos fallidos para bloquear",
            "Después de estas claves incorrectas seguidas (al entrar o como supervisor en el POS) el usuario"
            + " queda bloqueado."),
    SEGURIDAD_MINUTOS_BLOQUEO(GrupoParametro.SEGURIDAD, Tipo.ENTERO, "15", "1", "1440",
            "Minutos de bloqueo",
            "Cuánto dura el bloqueo por intentos fallidos. Un administrador lo puede quitar antes desde"
            + " Usuarios.");

    /** Cómo se escribe y valida el valor. OPCIONES: uno de una lista fija ({@link #getOpciones()}). */
    public enum Tipo {
        ENTERO, DECIMAL, TEXTO, BOOLEANO, OPCIONES
    }

    /** Valores de {@link #LOTE_VENTA_VENCIDO}. */
    public static final class LoteVencido {

        public static final String BLOQUEAR = "BLOQUEAR";
        public static final String SUPERVISOR = "SUPERVISOR";
        public static final String AVISAR = "AVISAR";

        private LoteVencido() {
        }
    }

    /** Para OPCIONES: valor guardado → texto que ve el usuario, en orden. */
    private final java.util.Map<String, String> opciones;

    /** Parámetro de tipo OPCIONES: pares valor, etiqueta. */
    Parametro(GrupoParametro grupo, String porDefecto, String nombre, String ayuda, String... valoresYEtiquetas) {
        this.grupo = grupo;
        this.tipo = Tipo.OPCIONES;
        this.porDefecto = porDefecto;
        this.minimo = null;
        this.maximo = null;
        this.nombre = nombre;
        this.ayuda = ayuda;
        java.util.Map<String, String> m = new java.util.LinkedHashMap<>();
        for (int i = 0; i + 1 < valoresYEtiquetas.length; i += 2) {
            m.put(valoresYEtiquetas[i], valoresYEtiquetas[i + 1]);
        }
        this.opciones = java.util.Collections.unmodifiableMap(m);
    }

    /** Para OPCIONES: valor → etiqueta (vacío para los demás tipos). */
    public java.util.Map<String, String> getOpciones() {
        return opciones;
    }

    private final GrupoParametro grupo;
    private final Tipo tipo;
    private final String porDefecto;
    /** Para ENTERO y DECIMAL: límites (null = sin límite). Para TEXTO: largo máximo en {@code maximo}. */
    private final String minimo;
    private final String maximo;
    private final String nombre;
    private final String ayuda;

    Parametro(GrupoParametro grupo, Tipo tipo, String porDefecto, String minimo, String maximo,
            String nombre, String ayuda) {
        this.grupo = grupo;
        this.tipo = tipo;
        this.porDefecto = porDefecto;
        this.minimo = minimo;
        this.maximo = maximo;
        this.nombre = nombre;
        this.ayuda = ayuda;
        this.opciones = java.util.Map.of();
    }

    public GrupoParametro getGrupo() {
        return grupo;
    }

    public Tipo getTipo() {
        return tipo;
    }

    public String getPorDefecto() {
        return porDefecto;
    }

    public String getMinimo() {
        return minimo;
    }

    public String getMaximo() {
        return maximo;
    }

    public String getNombre() {
        return nombre;
    }

    public String getAyuda() {
        return ayuda;
    }

    /**
     * El valor escrito, limpio y validado, listo para guardar.
     *
     * @throws IllegalArgumentException con el mensaje para el usuario
     */
    public String normalizar(String valor) {
        String v = valor == null ? "" : valor.trim();
        switch (tipo) {
            case ENTERO -> {
                long n;
                try {
                    n = Long.parseLong(v.replace(",", ""));
                } catch (NumberFormatException ex) {
                    throw new IllegalArgumentException(nombre + ": escriba un número entero.");
                }
                if (minimo != null && n < Long.parseLong(minimo) || maximo != null && n > Long.parseLong(maximo)) {
                    throw new IllegalArgumentException(nombre + ": debe estar entre " + minimo + " y " + maximo + ".");
                }
                return Long.toString(n);
            }
            case DECIMAL -> {
                BigDecimal n;
                try {
                    n = new BigDecimal(v.replace(",", ""));
                } catch (NumberFormatException ex) {
                    throw new IllegalArgumentException(nombre + ": escriba un número.");
                }
                if (minimo != null && n.compareTo(new BigDecimal(minimo)) < 0
                        || maximo != null && n.compareTo(new BigDecimal(maximo)) > 0) {
                    throw new IllegalArgumentException(nombre + ": debe estar entre " + minimo + " y " + maximo + ".");
                }
                return n.stripTrailingZeros().toPlainString();
            }
            case BOOLEANO -> {
                if (!v.equalsIgnoreCase("true") && !v.equalsIgnoreCase("false")) {
                    throw new IllegalArgumentException(nombre + ": valor no válido.");
                }
                return Boolean.toString(Boolean.parseBoolean(v));
            }
            case OPCIONES -> {
                if (!opciones.containsKey(v)) {
                    throw new IllegalArgumentException(nombre + ": elija una de las opciones.");
                }
                return v;
            }
            default -> {
                int largo = maximo != null ? Integer.parseInt(maximo) : 500;
                if (v.length() > largo) {
                    throw new IllegalArgumentException(nombre + ": admite hasta " + largo + " caracteres.");
                }
                return v;
            }
        }
    }

    /**
     * Reglas entre parámetros, sobre los valores que quedarían vigentes.
     *
     * @throws IllegalArgumentException con el mensaje para el usuario
     */
    public static void validarConjunto(java.util.Map<Parametro, String> vigentes) {
        long amarillo = Long.parseLong(vigentes.get(DELIVERY_MINUTOS_AMARILLO));
        long rojo = Long.parseLong(vigentes.get(DELIVERY_MINUTOS_ROJO));
        if (rojo <= amarillo) {
            throw new IllegalArgumentException(DELIVERY_MINUTOS_ROJO.nombre + " (" + rojo + ") debe ser mayor que "
                    + DELIVERY_MINUTOS_AMARILLO.nombre.toLowerCase() + " (" + amarillo + ").");
        }
        long critico = Long.parseLong(vigentes.get(LOTE_DIAS_CRITICO));
        long proximo = Long.parseLong(vigentes.get(LOTE_DIAS_PROXIMO));
        if (proximo <= critico) {
            throw new IllegalArgumentException(LOTE_DIAS_PROXIMO.nombre + " (" + proximo
                    + ") debe ser mayor que los de «vence pronto» (" + critico + ").");
        }
        java.math.BigDecimal a = new java.math.BigDecimal(vigentes.get(ABC_LIMITE_A));
        java.math.BigDecimal b = new java.math.BigDecimal(vigentes.get(ABC_LIMITE_B));
        if (b.compareTo(a) <= 0) {
            throw new IllegalArgumentException(ABC_LIMITE_B.nombre + " (" + b.toPlainString()
                    + ") debe ser mayor que el de la clase A (" + a.toPlainString() + ").");
        }
    }

    /** Los parámetros de una sección, en el orden del catálogo. */
    public static List<Parametro> delGrupo(GrupoParametro grupo) {
        return Arrays.stream(values()).filter(p -> p.grupo == grupo).toList();
    }
}
