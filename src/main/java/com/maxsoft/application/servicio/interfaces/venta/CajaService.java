/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.maxsoft.application.servicio.interfaces.venta;

import com.maxsoft.application.dto.ResumenCajaDTO;
import com.maxsoft.application.modelo.CajaTurno;
import com.maxsoft.application.modelo.MovimientosCaja;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CajaService {

    /*
     * Tipos de movimiento para registrarMovimientoPos (se guardan con prefijo "POS_").
     * Convención de montos: positivo = entra efectivo a la gaveta, negativo = sale.
     */
    String TIPO_VENTA = "VENTA";
    String TIPO_ANULACION_VENTA = "ANULACION_VENTA";
    String TIPO_DEVOLUCION = "DEVOLUCION";
    /** Se le devuelve al cliente el depósito de los envases (casco, garrafón) que trae: sale efectivo. */
    String TIPO_DEVOLUCION_DEPOSITO = "DEVOLUCION_DEPOSITO";
    String TIPO_DELIVERY = "DELIVERY";
    /** Reverso de una liquidación de delivery anulada: el efectivo sale (negativo). */
    String TIPO_ANULACION_DELIVERY = "ANULACION_DELIVERY";
    /** Pago en efectivo de un motorista a su deuda (faltantes): entra a la gaveta. */
    String TIPO_ABONO_MOTORISTA = "ABONO_MOTORISTA";
    String TIPO_PAGO_PROVEEDOR = "PAGO_PROVEEDOR";
    /** Reverso de un pago a proveedor (anulación de recibo de egreso): el efectivo vuelve. */
    String TIPO_ANULACION_PAGO_PROVEEDOR = "ANULACION_PAGO_PROVEEDOR";
    /** Reembolso en efectivo de un proveedor por una devolución de mercancía: entra a la gaveta. */
    String TIPO_REEMBOLSO_PROVEEDOR = "REEMBOLSO_PROVEEDOR";
    /** Reverso de un reembolso de proveedor (devolución anulada): el efectivo sale. */
    String TIPO_ANULACION_REEMBOLSO_PROVEEDOR = "ANULACION_REEMBOLSO_PROVEEDOR";
    /** Abonos / pagos en efectivo de clientes a su libreta (CxC). */
    String TIPO_COBRO_CXC = "COBRO_CXC";
    /** Reverso de un cobro CxC en efectivo (anulación de recibo de ingreso): el efectivo sale. */
    String TIPO_ANULACION_COBRO_CXC = "ANULACION_COBRO_CXC";
    /** Efectivo que se agrega a la gaveta con el turno abierto (fondo extra / cambio). */
    String TIPO_FONDO_EXTRA = "FONDO_EXTRA";
    /** Texto de la opción en el diálogo de movimientos de caja. */
    String OPCION_FONDO_EXTRA = "Entrada de Efectivo (Fondo Extra)";

    /** Parte de una venta de contado cobrada con tarjeta: no entra a la gaveta (referencia). */
    String TIPO_VENTA_TARJETA = "VENTA_TARJETA";
    /** Parte de una venta de contado cobrada por transferencia: no entra a la gaveta (referencia). */
    String TIPO_VENTA_TRANSFERENCIA = "VENTA_TRANSFERENCIA";
    /** Reverso de lo cobrado con tarjeta al anular la venta. */
    String TIPO_ANULACION_VENTA_TARJETA = "ANULACION_VENTA_TARJETA";
    /** Reverso de lo cobrado por transferencia al anular la venta. */
    String TIPO_ANULACION_VENTA_TRANSFERENCIA = "ANULACION_VENTA_TRANSFERENCIA";
    /** Abono de cliente (CxC) cobrado con tarjeta: no entra a la gaveta (referencia). */
    String TIPO_COBRO_CXC_TARJETA = "COBRO_CXC_TARJETA";
    /** Abono de cliente (CxC) cobrado por transferencia: no entra a la gaveta (referencia). */
    String TIPO_COBRO_CXC_TRANSFERENCIA = "COBRO_CXC_TRANSFERENCIA";
    String TIPO_ANULACION_COBRO_CXC_TARJETA = "ANULACION_COBRO_CXC_TARJETA";
    String TIPO_ANULACION_COBRO_CXC_TRANSFERENCIA = "ANULACION_COBRO_CXC_TRANSFERENCIA";
    /** Abono de cliente (CxC) pagado con cheque: no es efectivo (referencia). */
    String TIPO_COBRO_CXC_CHEQUE = "COBRO_CXC_CHEQUE";
    String TIPO_ANULACION_COBRO_CXC_CHEQUE = "ANULACION_COBRO_CXC_CHEQUE";
    /** Liquidación de delivery: lo que los clientes pagaron con tarjeta, transferencia o cheque (referencia). */
    String TIPO_DELIVERY_TARJETA = "DELIVERY_TARJETA";
    String TIPO_DELIVERY_TRANSFERENCIA = "DELIVERY_TRANSFERENCIA";
    String TIPO_DELIVERY_CHEQUE = "DELIVERY_CHEQUE";
    String TIPO_ANULACION_DELIVERY_TARJETA = "ANULACION_DELIVERY_TARJETA";
    String TIPO_ANULACION_DELIVERY_TRANSFERENCIA = "ANULACION_DELIVERY_TRANSFERENCIA";
    String TIPO_ANULACION_DELIVERY_CHEQUE = "ANULACION_DELIVERY_CHEQUE";
    /** Devolución de venta reembolsada por el datáfono o por transferencia (referencia, no sale de la gaveta). */
    String TIPO_DEVOLUCION_TARJETA = "DEVOLUCION_TARJETA";
    String TIPO_DEVOLUCION_TRANSFERENCIA = "DEVOLUCION_TRANSFERENCIA";

    /**
     * +1 si el movimiento suma a lo cobrado con tarjeta (referencia, no toca
     * la gaveta), -1 si lo resta (anulación), 0 si no es de tarjeta. El avance
     * de efectivo no está aquí: además saca efectivo de la gaveta.
     */
    static int signoTarjeta(String tipo) {
        if (tipo == null) {
            return 0;
        }
        return switch (tipo) {
            case "POS_" + TARJETA_CONSUMO, "POS_" + TIPO_VENTA_TARJETA, "POS_" + TIPO_COBRO_CXC_TARJETA,
                    "POS_" + TIPO_DELIVERY_TARJETA -> 1;
            case "POS_" + TARJETA_ANULACION, "POS_" + TIPO_ANULACION_VENTA_TARJETA,
                    "POS_" + TIPO_ANULACION_COBRO_CXC_TARJETA, "POS_" + TIPO_ANULACION_DELIVERY_TARJETA,
                    "POS_" + TIPO_DEVOLUCION_TARJETA -> -1;
            default -> 0;
        };
    }

    /** Igual que {@link #signoTarjeta} pero para lo cobrado por transferencia. */
    static int signoTransferencia(String tipo) {
        if (tipo == null) {
            return 0;
        }
        return switch (tipo) {
            case "POS_" + TIPO_VENTA_TRANSFERENCIA, "POS_" + TIPO_COBRO_CXC_TRANSFERENCIA,
                    "POS_" + TIPO_DELIVERY_TRANSFERENCIA -> 1;
            case "POS_" + TIPO_ANULACION_VENTA_TRANSFERENCIA, "POS_" + TIPO_ANULACION_COBRO_CXC_TRANSFERENCIA,
                    "POS_" + TIPO_ANULACION_DELIVERY_TRANSFERENCIA, "POS_" + TIPO_DEVOLUCION_TRANSFERENCIA -> -1;
            default -> 0;
        };
    }

    /** Igual que {@link #signoTarjeta} pero para lo cobrado con cheque. */
    static int signoCheque(String tipo) {
        if (tipo == null) {
            return 0;
        }
        return switch (tipo) {
            case "POS_" + TIPO_COBRO_CXC_CHEQUE, "POS_" + TIPO_DELIVERY_CHEQUE -> 1;
            case "POS_" + TIPO_ANULACION_COBRO_CXC_CHEQUE, "POS_" + TIPO_ANULACION_DELIVERY_CHEQUE -> -1;
            default -> 0;
        };
    }

    /** Tipo de movimiento de referencia para lo cobrado con tarjeta o transferencia; null si es efectivo o cheque. */
    static String tipoReferencia(com.maxsoft.application.enums.FormaPago forma, String tipoTarjeta, String tipoTransferencia) {
        return tipoReferencia(forma, tipoTarjeta, tipoTransferencia, null);
    }

    /** Tipo de movimiento de referencia para tarjeta, transferencia o cheque; null si es efectivo. */
    static String tipoReferencia(com.maxsoft.application.enums.FormaPago forma, String tipoTarjeta,
            String tipoTransferencia, String tipoCheque) {
        if (forma == null) {
            return null;
        }
        return switch (forma) {
            case TARJETA -> tipoTarjeta;
            case TRANSFERENCIA -> tipoTransferencia;
            case CHEQUE -> tipoCheque;
            default -> null;
        };
    }

    // Operaciones con tarjeta registradas desde el diálogo de movimientos POS
    String TARJETA_CONSUMO = "Consumo con Tarjeta / Datáfono";
    String TARJETA_AVANCE = "Avance de Efectivo con Tarjeta";
    String TARJETA_ANULACION = "Anulación de Voucher";

    CajaTurno guardar(CajaTurno obj);

    /**
     * Calcula el resumen del turno (efectivo esperado, tarjeta, etc.) a partir
     * de sus movimientos de caja.
     */
    ResumenCajaDTO obtenerResumenCaja(Integer cajaTurnoId);

    /**
     * Verifica que en la gaveta haya efectivo suficiente (según los movimientos
     * del turno) para sacar el monto indicado; si no, lanza IllegalStateException.
     */
    void validarEfectivoDisponible(Integer cajaTurnoId, BigDecimal monto, String operacion);

    /**
     * Registra una entrada de efectivo a la caja abierta (fondo extra), con su
     * motivo y quién lo entrega. El id del movimiento es el número del comprobante.
     */
    MovimientosCaja registrarFondoExtra(BigDecimal monto, String motivo, String usuario);

    /** Ticket (HTML de 80 mm) del comprobante de un fondo extra, listo para imprimir. */
    String generarComprobanteFondoExtraHtml(Long movimientoId);

    /**
     * Ticket (HTML de 80 mm) del cierre de un turno: entradas, salidas, esperado,
     * contado, diferencia y cobros que no son efectivo. Con la caja abierta sale
     * como corte parcial. Con {@code reimpresion} un cierre sale marcado "REIMPRESIÓN".
     */
    String generarTicketCierreHtml(Long cajaTurnoId, boolean reimpresion);

    /** Turnos de caja abiertos entre las dos fechas (inclusive), del más reciente al más antiguo. */
    List<CajaTurno> getTurnos(java.time.LocalDate desde, java.time.LocalDate hasta);

    /** Movimientos de un turno en orden cronológico. */
    List<MovimientosCaja> getMovimientos(Long cajaTurnoId);

    /** Nombre legible de un tipo de movimiento (p. ej. "POS_VENTA" -> "Venta"). */
    static String nombreTipo(String tipo) {
        if (tipo == null) {
            return "";
        }
        return switch (tipo) {
            case "POS_" + TIPO_VENTA -> "Venta";
            case "POS_" + TIPO_ANULACION_VENTA -> "Anulación de venta";
            case "POS_" + TIPO_DEVOLUCION -> "Devolución";
            case "POS_" + TIPO_DEVOLUCION_DEPOSITO -> "Devolución de depósito (envases)";
            case "POS_" + TIPO_DELIVERY -> "Liquidación delivery";
            case "POS_" + TIPO_ANULACION_DELIVERY -> "Anulación liquidación delivery";
            case "POS_" + TIPO_ABONO_MOTORISTA -> "Abono de motorista (faltante)";
            case "POS_" + TIPO_PAGO_PROVEEDOR -> "Pago a proveedor";
            case "POS_" + TIPO_ANULACION_PAGO_PROVEEDOR -> "Anulación pago proveedor";
            case "POS_" + TIPO_REEMBOLSO_PROVEEDOR -> "Reembolso de proveedor (devolución)";
            case "POS_" + TIPO_ANULACION_REEMBOLSO_PROVEEDOR -> "Anulación reembolso de proveedor";
            case "POS_" + TIPO_COBRO_CXC -> "Abono de cliente (CxC)";
            case "POS_" + TIPO_ANULACION_COBRO_CXC -> "Anulación abono (CxC)";
            case "POS_" + TIPO_FONDO_EXTRA -> "Fondo extra";
            case "POS_" + TIPO_VENTA_TARJETA -> "Venta con tarjeta";
            case "POS_" + TIPO_VENTA_TRANSFERENCIA -> "Venta por transferencia";
            case "POS_" + TIPO_ANULACION_VENTA_TARJETA -> "Anulación de venta con tarjeta";
            case "POS_" + TIPO_ANULACION_VENTA_TRANSFERENCIA -> "Anulación de venta por transferencia";
            case "POS_" + TIPO_COBRO_CXC_TARJETA -> "Abono de cliente con tarjeta (CxC)";
            case "POS_" + TIPO_COBRO_CXC_TRANSFERENCIA -> "Abono de cliente por transferencia (CxC)";
            case "POS_" + TIPO_ANULACION_COBRO_CXC_TARJETA -> "Anulación abono con tarjeta (CxC)";
            case "POS_" + TIPO_ANULACION_COBRO_CXC_TRANSFERENCIA -> "Anulación abono por transferencia (CxC)";
            case "POS_" + TIPO_COBRO_CXC_CHEQUE -> "Abono de cliente con cheque (CxC)";
            case "POS_" + TIPO_ANULACION_COBRO_CXC_CHEQUE -> "Anulación abono con cheque (CxC)";
            case "POS_" + TIPO_DELIVERY_TARJETA -> "Liquidación delivery con tarjeta";
            case "POS_" + TIPO_DELIVERY_TRANSFERENCIA -> "Liquidación delivery por transferencia";
            case "POS_" + TIPO_DELIVERY_CHEQUE -> "Liquidación delivery con cheque";
            case "POS_" + TIPO_ANULACION_DELIVERY_TARJETA -> "Anulación liquidación delivery con tarjeta";
            case "POS_" + TIPO_ANULACION_DELIVERY_TRANSFERENCIA -> "Anulación liquidación delivery por transferencia";
            case "POS_" + TIPO_ANULACION_DELIVERY_CHEQUE -> "Anulación liquidación delivery con cheque";
            case "POS_" + TIPO_DEVOLUCION_TARJETA -> "Devolución por el datáfono";
            case "POS_" + TIPO_DEVOLUCION_TRANSFERENCIA -> "Devolución por transferencia";
            case "POS_" + TARJETA_CONSUMO -> "Tarjeta: consumo";
            case "POS_" + TARJETA_AVANCE -> "Tarjeta: avance de efectivo";
            case "POS_" + TARJETA_ANULACION -> "Tarjeta: anulación voucher";
            case "RETIRO" -> "Retiro";
            case "GASTO_MENOR" -> "Gasto menor";
            case "INGRESO_EXTRA" -> "Ingreso extra";
            default -> tipo.startsWith("POS_") ? tipo.substring(4) : tipo;
        };
    }

    /**
     * Cuánto cambia el efectivo de la gaveta con este movimiento (positivo
     * entra, negativo sale, cero si no toca efectivo). Misma regla que el
     * resumen/cierre de caja.
     */
    static BigDecimal efectoEnGaveta(MovimientosCaja m) {
        BigDecimal monto = m.getMonto() != null ? m.getMonto() : BigDecimal.ZERO;
        String tipo = m.getTipo() != null ? m.getTipo() : "";
        String desc = m.getDescripcion() != null ? m.getDescripcion() : "";
        // Tarjeta, transferencia y cheque: referencia, no tocan el efectivo de la gaveta
        if (signoTarjeta(tipo) != 0 || signoTransferencia(tipo) != 0 || signoCheque(tipo) != 0) {
            return BigDecimal.ZERO;
        }
        return switch (tipo) {
            case "POS_" + TARJETA_AVANCE, "POS_" + TIPO_PAGO_PROVEEDOR, "POS_" + TIPO_ANULACION_DELIVERY,
                    "RETIRO", "GASTO_MENOR" -> monto.abs().negate();
            case "POS_" + TIPO_ANULACION_PAGO_PROVEEDOR, "POS_" + TIPO_FONDO_EXTRA, "POS_" + TIPO_ABONO_MOTORISTA,
                    "INGRESO_EXTRA" -> monto.abs();
            default -> (desc.startsWith("Egreso por compra") || "POS_SALIDA DE DINERO".equals(tipo))
                    ? monto.abs().negate() : monto;
        };
    }

    /** true si es una venta (o su anulación) cobrada por transferencia: no toca la gaveta. */
    static boolean esTransferencia(String tipo) {
        return signoTransferencia(tipo) != 0;
    }

    /** true si es un abono (o su anulación) pagado con cheque: no toca el efectivo. */
    static boolean esCheque(String tipo) {
        return signoCheque(tipo) != 0;
    }

    /** true si el movimiento es de tarjeta (no mueve efectivo de la gaveta, salvo el avance). */
    static boolean esTarjeta(String tipo) {
        return ("POS_" + TARJETA_CONSUMO).equals(tipo) || ("POS_" + TARJETA_ANULACION).equals(tipo)
                || ("POS_" + TARJETA_AVANCE).equals(tipo);
    }

    /**
     * Cierra el turno: recalcula el efectivo esperado con los movimientos
     * reales y guarda el conteo y la diferencia (sobrante/faltante). Si hay
     * diferencia, la observación (el motivo) es obligatoria.
     */
    CajaTurno cerrarCaja(Integer cajaTurnoId, String cajeroCierre, BigDecimal montoContado, String observacion);

    /**
     * Pedidos de delivery que siguen sin liquidar ("#145 · Pedro · Juan Pérez ·
     * RD$ 435.00"). Con alguno pendiente no se puede cerrar la caja.
     */
    java.util.List<String> pedidosDeliverySinLiquidar();

    /** Mínimo de caracteres del motivo cuando hay sobrante o faltante. */
    int MIN_OBSERVACION_CIERRE = 5;
    int MAX_OBSERVACION_CIERRE = 300;

    /**
     * Valida y limpia la observación del cierre: obligatoria (mínimo
     * {@link #MIN_OBSERVACION_CIERRE} caracteres) si la diferencia no es cero;
     * si cuadra, es opcional. Devuelve null si queda vacía.
     */
    static String validarObservacionCierre(BigDecimal diferencia, String observacion) {
        String obs = observacion != null ? observacion.trim() : "";
        boolean hayDiferencia = diferencia != null && diferencia.signum() != 0;
        if (hayDiferencia && obs.length() < MIN_OBSERVACION_CIERRE) {
            throw new IllegalArgumentException("Hay " + (diferencia.signum() > 0 ? "sobrante" : "faltante")
                    + ": escriba el motivo de la diferencia (mínimo " + MIN_OBSERVACION_CIERRE + " caracteres).");
        }
        if (obs.length() > MAX_OBSERVACION_CIERRE) {
            throw new IllegalArgumentException("La observación no puede pasar de " + MAX_OBSERVACION_CIERRE
                    + " caracteres.");
        }
        return obs.isEmpty() ? null : obs;
    }

    /** Largo máximo del nombre de una caja (columna caja.nombre). */
    int MAX_NOMBRE_CAJA = 40;

    /**
     * Nombre de caja normalizado (sin espacios de más, en mayúsculas), o
     * error si está vacío o es muy largo.
     */
    static String validarNombreCaja(String nombre) {
        String n = nombre == null ? "" : nombre.trim().replaceAll("\\s+", " ").toUpperCase(java.util.Locale.ROOT);
        if (n.isEmpty()) {
            throw new IllegalArgumentException("Escriba el nombre de la caja.");
        }
        if (n.length() > MAX_NOMBRE_CAJA) {
            throw new IllegalArgumentException("El nombre de la caja no puede pasar de " + MAX_NOMBRE_CAJA + " caracteres.");
        }
        return n;
    }

    /** Tope del fondo inicial: lo que cabe en la columna (decimal 12,2). */
    BigDecimal MAX_FONDO_APERTURA = new BigDecimal("9999999999.99");

    /**
     * Fondo inicial válido para abrir la caja (cero o más, hasta 2 decimales),
     * con escala 2; si no, error con un mensaje para el cajero.
     */
    /**
     * Valida el efectivo contado al cerrar: cero o más, hasta 2 decimales y que
     * quepa en la base (mismo límite que el fondo). Lo devuelve con 2 decimales.
     */
    static BigDecimal validarEfectivoContado(BigDecimal contado) {
        if (contado == null) throw new IllegalArgumentException("Escriba el efectivo que contó en la gaveta (puede ser 0).");
        if (contado.signum() < 0) throw new IllegalArgumentException("El efectivo contado no puede ser negativo.");
        if (contado.stripTrailingZeros().scale() > 2) throw new IllegalArgumentException("El efectivo contado lleva como máximo 2 decimales (centavos).");
        if (contado.compareTo(MAX_FONDO_APERTURA) > 0) throw new IllegalArgumentException("El efectivo contado RD$ " + String.format("%,.2f", contado) + " es demasiado grande: revise el monto.");
        return contado.setScale(2, java.math.RoundingMode.UNNECESSARY);
    }

    static BigDecimal validarFondoApertura(BigDecimal fondo) {
        if (fondo == null) {
            throw new IllegalArgumentException("Escriba el fondo inicial (puede ser 0).");
        }
        if (fondo.signum() < 0) {
            throw new IllegalArgumentException("El fondo inicial no puede ser negativo.");
        }
        if (fondo.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("El fondo inicial lleva como máximo 2 decimales (centavos).");
        }
        if (fondo.compareTo(MAX_FONDO_APERTURA) > 0) {
            throw new IllegalArgumentException("El fondo inicial RD$ " + String.format("%,.2f", fondo)
                    + " es demasiado grande: revise el monto.");
        }
        return fondo.setScale(2, java.math.RoundingMode.UNNECESSARY);
    }

    // ------------------------------------------------------------------
    // Turno vencido: la caja diaria no puede quedar abierta para otro día
    // ------------------------------------------------------------------

    /**
     * Hasta cuándo vale un turno abierto a esa hora: la hora de corte del día
     * siguiente a su día de trabajo. Si se abrió de madrugada, antes del
     * corte, es del día anterior (un colmado que trabaja hasta la 1 a.m.).
     * Con corte 4: abierto el 18 a las 9 a.m. → vence el 19 a las 4 a.m.;
     * abierto el 19 a la 1 a.m. → también vence el 19 a las 4 a.m.
     */
    static LocalDateTime venceEl(LocalDateTime apertura, int horaCorte) {
        java.time.LocalDate diaDeTrabajo = apertura.getHour() < horaCorte
                ? apertura.toLocalDate().minusDays(1) : apertura.toLocalDate();
        return diaDeTrabajo.plusDays(1).atTime(horaCorte, 0);
    }

    /**
     * Movimientos que se permiten en un turno vencido: los de liquidar el
     * delivery que salió de ese turno (su dinero es de ese día y sin
     * liquidarlo no se puede cerrar la caja).
     */
    static boolean sePermiteEnTurnoVencido(String tipo) {
        return tipo != null && (tipo.startsWith(TIPO_DELIVERY) || tipo.startsWith(TIPO_ANULACION_DELIVERY)
                || TIPO_ABONO_MOTORISTA.equals(tipo));
    }

    /**
     * Si a esta hora toca recordar que se cierre la caja: desde la hora de
     * aviso hasta la de corte (puede pasar la medianoche: 22 → 4).
     */
    static boolean esHoraDeAviso(LocalDateTime ahora, int horaAviso, int horaCorte) {
        int h = ahora.getHour();
        if (horaAviso == horaCorte) {
            return false;
        }
        return horaAviso < horaCorte ? h >= horaAviso && h < horaCorte : h >= horaAviso || h < horaCorte;
    }

    /** «3 h 20 min», «45 min», «2 días 5 h»: cuánto lleva abierto un turno. */
    static String tiempoAbierta(LocalDateTime apertura, LocalDateTime ahora) {
        long min = Math.max(0, java.time.Duration.between(apertura, ahora).toMinutes());
        long dias = min / 1440;
        long horas = (min % 1440) / 60;
        long minutos = min % 60;
        if (dias > 0) {
            return dias + (dias == 1 ? " día" : " días") + (horas > 0 ? " " + horas + " h" : "");
        }
        if (horas > 0) {
            return horas + " h" + (minutos > 0 ? " " + minutos + " min" : "");
        }
        return minutos + " min";
    }

    /** Cuándo vence el turno (según la hora de corte de la Configuración). */
    LocalDateTime vencimiento(CajaTurno turno);

    /** Turno ya cerrado, pero después de su hora de corte. */
    boolean cerradoConAtraso(CajaTurno turno);

    /** Ya es hora de recordar que se cierre este turno abierto (y aún no vence). */
    boolean tocaAvisoDeCierre(CajaTurno turno);

    /** Los turnos abiertos que ya pasaron su hora de corte (de todas las cajas). */
    List<CajaTurno> turnosVencidos();

    /** El turno sigue abierto y ya pasó su hora de corte. */
    boolean estaVencido(CajaTurno turno);

    /**
     * Error si el turno está vencido y la Configuración bloquea la caja
     * vencida: solo se puede cerrar (y liquidar su delivery).
     */
    void exigirVigente(CajaTurno turno);

    /** Mensaje para el usuario sobre un turno vencido. */
    String mensajeVencido(CajaTurno turno);

    /**
     * El turno abierto de la caja de esta computadora. Si la computadora no
     * eligió caja y hay una sola activa, es la de esa caja.
     */
    Optional<CajaTurno> obtenerCajaAbierta();

    /** La caja de esta computadora (o la única activa); vacío si hay que elegirla. */
    Optional<com.maxsoft.application.modelo.Caja> cajaDeEstaTerminal();

    /** Si hay varias cajas activas y esta computadora todavía no eligió la suya. */
    boolean hayQueElegirCaja();

    /** Esta computadora cobra en esa caja desde ahora (la recuerda el navegador). */
    void elegirCajaDeEstaTerminal(Integer codigoCaja);

    /** Cajas activas, por nombre. */
    List<com.maxsoft.application.modelo.Caja> cajasActivas();

    /** Todas las cajas (activas e inactivas), por nombre. */
    List<com.maxsoft.application.modelo.Caja> todasLasCajas();

    /** La caja de la que salió una factura (por su turno); null si no se sabe. */
    com.maxsoft.application.modelo.Caja cajaDeFactura(com.maxsoft.application.modelo.FacturaDeVenta factura);

    /**
     * Si la factura salió de esa caja. Con caja null, o si no se sabe de qué
     * caja salió la factura, cuenta como de la caja.
     */
    default boolean esDeLaCaja(com.maxsoft.application.modelo.FacturaDeVenta factura,
            com.maxsoft.application.modelo.Caja caja) {
        if (caja == null) {
            return true;
        }
        com.maxsoft.application.modelo.Caja deFactura = cajaDeFactura(factura);
        return deFactura == null || deFactura.getCodigo().equals(caja.getCodigo());
    }

    /**
     * Nota para un movimiento hecho en una caja distinta a la de la factura,
     * p. ej. " (venta de CAJA 01)"; vacío si es la misma caja o no se sabe.
     */
    default String notaOtraCaja(com.maxsoft.application.modelo.FacturaDeVenta factura, CajaTurno turno, String que) {
        com.maxsoft.application.modelo.Caja origen = cajaDeFactura(factura);
        if (origen == null || turno == null || turno.getCaja() == null
                || origen.getCodigo().equals(turno.getCaja().getCodigo())) {
            return "";
        }
        return " (" + que + " de " + origen.getEtiqueta() + ")";
    }

    /** Turnos abiertos ahora en todas las cajas. */
    List<CajaTurno> turnosAbiertos();

    /** Etiqueta de la caja («CAJA 01») de cada turno, en una sola consulta. */
    java.util.Map<Long, String> etiquetasDeTurnos(java.util.Collection<Long> turnos);

    /** Crea o renombra una caja, o la activa/desactiva. */
    com.maxsoft.application.modelo.Caja guardarCaja(com.maxsoft.application.modelo.Caja caja);

    CajaTurno abrirCaja(BigDecimal montoApertura, String cajero, String observaciones);

    /**
     * Abre un turno en la caja elegida (activa y sin turno abierto) y deja a
     * esta computadora cobrando en ella.
     */
    CajaTurno abrirCaja(Integer codigoCaja, BigDecimal montoApertura, String cajero, String observaciones);

    /** Fondos de apertura de los últimos turnos de la caja de esta computadora (el más reciente primero). */
    List<BigDecimal> fondosRecientes();

    /** Fondos de apertura de los últimos turnos de esa caja (el más reciente primero). */
    List<BigDecimal> fondosRecientes(Integer codigoCaja);

    /** Cuántas veces el fondo de siempre (la mediana de los recientes) se considera inusual. */
    int VECES_FONDO_INUSUAL = 3;

    /**
     * El fondo de siempre: la mediana de los fondos recientes (un día raro no
     * la mueve); null si no hay historia.
     */
    static BigDecimal fondoHabitual(List<BigDecimal> recientes) {
        if (recientes == null) {
            return null;
        }
        List<BigDecimal> orden = recientes.stream().filter(java.util.Objects::nonNull).sorted().toList();
        if (orden.isEmpty()) {
            return null;
        }
        int n = orden.size();
        return n % 2 == 1 ? orden.get(n / 2)
                : orden.get(n / 2 - 1).add(orden.get(n / 2)).divide(BigDecimal.valueOf(2), 2, java.math.RoundingMode.HALF_UP);
    }

    /** El fondo pasa de {@link #VECES_FONDO_INUSUAL} veces el habitual (p. ej. un cero de más). */
    static boolean fondoInusual(BigDecimal fondo, BigDecimal habitual) {
        return fondo != null && habitual != null && habitual.signum() > 0
                && fondo.compareTo(habitual.multiply(BigDecimal.valueOf(VECES_FONDO_INUSUAL))) > 0;
    }

    /** Texto fijo que versiones anteriores guardaban en todos los turnos (no era una observación real). */
    String OBSERVACION_ANTIGUA = "Apertura con monto mayor";

    /** La observación que escribió el cajero al abrir; null si no hay (o es la nota fija antigua). */
    static String observacionApertura(CajaTurno turno) {
        String o = turno != null ? turno.getObservaciones() : null;
        return o == null || o.isBlank() || OBSERVACION_ANTIGUA.equals(o.trim()) ? null : o.trim();
    }

    MovimientosCaja registrarMovimiento(Integer cajaTurnoId, String tipo, BigDecimal monto, String descripcion, String usuario);

    /**
     * Cierra el turno contando el efectivo por billetes y monedas: el contado
     * es la suma del desglose (denominación → cantidad) y se guarda una fila
     * por denominación contada. Por lo demás, igual que
     * {@link #cerrarCaja(Integer, String, BigDecimal, String)}.
     */
    CajaTurno cerrarCajaConDesglose(Integer cajaTurnoId, String cajeroCierre,
            java.util.Map<Integer, Integer> conteo, String observacion);

    /** Billetes dominicanos, de mayor a menor. */
    List<Integer> BILLETES = List.of(2000, 1000, 500, 200, 100, 50, 20);

    /** Monedas dominicanas, de mayor a menor. */
    List<Integer> MONEDAS = List.of(25, 10, 5, 1);

    /** Tope de unidades de una denominación (evita un error de tecleo enorme). */
    int MAX_CANTIDAD_DENOMINACION = 100_000;

    /** Si la denominación es un billete o moneda dominicana. */
    static boolean esDenominacion(Integer valor) {
        return valor != null && (BILLETES.contains(valor) || MONEDAS.contains(valor));
    }

    /**
     * Valida el desglose (solo denominaciones dominicanas y cantidades de 0 a
     * {@link #MAX_CANTIDAD_DENOMINACION}; sin cantidad cuenta como 0) y
     * devuelve el total con 2 decimales.
     */
    static BigDecimal totalDesglose(java.util.Map<Integer, Integer> conteo) {
        if (conteo == null) {
            throw new IllegalArgumentException("Falta el conteo por billetes y monedas.");
        }
        BigDecimal total = BigDecimal.ZERO;
        for (java.util.Map.Entry<Integer, Integer> e : conteo.entrySet()) {
            if (!esDenominacion(e.getKey())) {
                throw new IllegalArgumentException("RD$ " + e.getKey() + " no es un billete ni una moneda dominicana.");
            }
            int cantidad = e.getValue() != null ? e.getValue() : 0;
            if (cantidad < 0) {
                throw new IllegalArgumentException("La cantidad de RD$ " + e.getKey() + " no puede ser negativa.");
            }
            if (cantidad > MAX_CANTIDAD_DENOMINACION) {
                throw new IllegalArgumentException("La cantidad de RD$ " + e.getKey() + " (" + cantidad
                        + ") es demasiado grande: revise el conteo.");
            }
            total = total.add(BigDecimal.valueOf((long) e.getKey() * cantidad));
        }
        return validarEfectivoContado(total);
    }

      CajaTurno cerrarCaja(CajaTurno caja);


    // ... tus otros métodos anteriores ...
    MovimientosCaja registrarMovimientoPos(Integer cajaTurnoId, String tipoPos, BigDecimal monto, String descripcion, String usuario);
}
