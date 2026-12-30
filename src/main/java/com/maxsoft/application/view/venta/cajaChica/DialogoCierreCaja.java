package com.maxsoft.application.view.venta.cajaChica;

import com.maxsoft.application.dto.ResumenCajaDTO;
import com.maxsoft.application.modelo.CajaTurno;
import com.maxsoft.application.servicio.interfaces.venta.CajaService;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

/**
 * Cierre y arqueo del turno de caja. El efectivo esperado se calcula en
 * {@link CajaService#obtenerResumenCaja(Integer)} con los movimientos reales del
 * turno (ventas, anulaciones, devoluciones, delivery, pagos a proveedores...).
 * Estilo visual en themes/gestion-colmadom/views/dialogo-caja.css (clases dc-*).
 */
public class DialogoCierreCaja extends Dialog {

    private static final DecimalFormat MONEDA_FORMAT = new DecimalFormat("#,##0.00");
    private static final DateTimeFormatter F_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mm a");

    private final Runnable onCierreExitoso;

    public DialogoCierreCaja(CajaService cajaService, String usuario, Runnable onCierreExitoso) {

        this.onCierreExitoso = onCierreExitoso;

        addClassNames("dc-dialogo", "dc-cierre", "pos-dialogo");
        setHeaderTitle("Cierre y Arqueo de Caja");
        setWidth("1180px");
        setMaxWidth("98vw");

        Optional<CajaTurno> turnoOpt = cajaService.obtenerCajaAbierta();
        if (turnoOpt.isEmpty()) {
            Div vacio = new Div(new Span("No hay un turno de caja abierto."));
            vacio.addClassName("dc-vacio");
            add(vacio);
            getFooter().add(new Button("Cerrar", e -> close()));
            return;
        }
        CajaTurno turno = turnoOpt.get();
        Integer turnoId = turno.getId().intValue();

        // ---------- Banda superior: datos del turno ----------
        // La caja que se está cerrando, bien visible (con varias cajas, cada una cierra lo suyo)
        if (turno.getCaja() != null) {
            setHeaderTitle("Cierre y Arqueo de " + turno.getCaja().getEtiqueta());
        }
        Div banda = DialogoCajaEstilo.banda(VaadinIcon.LOCK,
                (turno.getCaja() != null ? "Cerrando " + turno.getCaja().getEtiqueta() + " · " : "") + "Turno #" + turno.getId(),
                "Abierto: " + (turno.getFechaApertura() != null ? turno.getFechaApertura().format(F_FECHA) : "")
                + (turno.getCajeroApertura() != null ? "  ·  Cajero: " + turno.getCajeroApertura() : "")
                // La nota que dejó el cajero al abrir (p. ej. fondo con monedas de más)
                + java.util.Optional.ofNullable(CajaService.observacionApertura(turno))
                        .map(o -> "  ·  Nota de apertura: " + o).orElse(""));

        // Turno y efectivo esperado lado a lado; entradas, salidas y referencias
        // en tres columnas: todo cabe en la ventana sin barra de desplazamiento
        cabecera.add(banda);
        cabecera.addClassName("dc-cierre-cabecera");
        columnas.addClassNames("dc-columnas", "dc-columnas-3");
        pintarResumen(cajaService.obtenerResumenCaja(turnoId));

        construirConteo(cajaService, turno, turnoId, usuario);
    }

    /** Efectivo esperado en pantalla (se actualiza si cambia antes de cerrar). */
    private BigDecimal efectivoEsperado = BigDecimal.ZERO;
    private final Div cabecera = new Div();
    private final Div columnas = new Div();
    private Div billete;

    /** Pinta (o vuelve a pintar) el efectivo esperado y las columnas del resumen. */
    private void pintarResumen(ResumenCajaDTO r) {
        efectivoEsperado = r.getEfectivoEsperado();

        // ---------- Billete principal: efectivo esperado ----------
        if (billete != null) {
            cabecera.remove(billete);
        }
        billete = DialogoCajaEstilo.billeteGrande("Efectivo esperado en gaveta", formatear(efectivoEsperado));
        cabecera.add(billete);

        // ---------- Entradas y salidas ----------
        Div entradas = columna("Entradas de efectivo", "dc-col-entradas", VaadinIcon.ARROW_CIRCLE_DOWN,
                fila(VaadinIcon.PIGGY_BANK, "Fondo inicial", r.getFondoInicial()),
                fila(VaadinIcon.PLUS_CIRCLE, "Fondo extra", r.getFondoExtra()),
                fila(VaadinIcon.CART, "Ventas en efectivo", r.getVentasEfectivo()),
                fila(VaadinIcon.TRUCK, "Cobros de delivery", r.getCobrosDelivery()),
                fila(VaadinIcon.USER_CHECK, "Abonos de clientes (CxC)", r.getCobrosCxc()),
                fila(VaadinIcon.ARROW_BACKWARD, "Reembolsos de proveedores", r.getReembolsosProveedores()),
                fila(VaadinIcon.BAN, "Pagos a proveedores anulados", r.getAnulacionesPagosProveedores()));
        Div salidas = columna("Salidas de efectivo", "dc-col-salidas", VaadinIcon.ARROW_CIRCLE_UP,
                fila(VaadinIcon.PACKAGE, "Pagos a proveedores", r.getPagosProveedores()),
                fila(VaadinIcon.BAN, "Ventas anuladas", r.getAnulacionesVentas()),
                fila(VaadinIcon.ARROW_BACKWARD, "Devoluciones a clientes", r.getDevolucionesVentas()),
                fila(VaadinIcon.RECYCLE, "Depósitos de envases devueltos", r.getDepositosDevueltos()),
                fila(VaadinIcon.EXCHANGE, "Avances con tarjeta", r.getAvancesEfectivo()),
                fila(VaadinIcon.ELLIPSIS_DOTS_H, "Otros movimientos", r.getOtrosMovimientos()));
        // Cobros que no son efectivo: solo referencia, no están en la gaveta
        Div referencias = columna("No es efectivo (referencia)", "dc-col-ref", VaadinIcon.CREDIT_CARD,
                fila(VaadinIcon.CREDIT_CARD, "Cobrado con tarjeta", r.getVentasTarjeta()),
                fila(VaadinIcon.EXCHANGE, "Cobrado por transferencia", r.getVentasTransferencia()),
                fila(VaadinIcon.FILE_TEXT_O, "Cobrado con cheque", r.getCobrosCheque()));
        Span notaRef = new Span("Estos montos no están en la gaveta.");
        notaRef.addClassName("dc-col-nota");
        referencias.add(notaRef);

        columnas.removeAll();
        columnas.add(entradas, salidas, referencias);
    }

    private void construirConteo(CajaService cajaService, CajaTurno turno, Integer turnoId, String usuario) {
        // ---------- Conteo ----------
        BigDecimalField efectivoRealField = new BigDecimalField("Efectivo contado en la gaveta");
        efectivoRealField.addClassName("dc-campo-grande");
        efectivoRealField.setWidthFull();
        efectivoRealField.setPlaceholder("0.00");
        efectivoRealField.setPrefixComponent(new Span("RD$"));
        efectivoRealField.setValueChangeMode(ValueChangeMode.EAGER);

        Icon icDif = VaadinIcon.SCALE.create();
        Span lblDif = new Span("Diferencia");
        Span valDif = new Span("—");
        Span notaDif = new Span("Escriba lo que contó en la gaveta");
        lblDif.addClassName("dc-dif-etiqueta");
        valDif.addClassName("dc-dif-valor");
        notaDif.addClassName("dc-dif-nota");
        Div panelDif = new Div(icDif, new Div(lblDif, notaDif), valDif);
        panelDif.addClassName("dc-diferencia");

        // Observación: aparece al escribir el conteo; obligatoria (el motivo) si hay
        // sobrante o faltante, opcional si cuadra
        TextField observacionField = new TextField();
        observacionField.addClassName("dc-observacion");
        observacionField.setWidthFull();
        observacionField.setMaxLength(CajaService.MAX_OBSERVACION_CIERRE);
        observacionField.setPrefixComponent(VaadinIcon.COMMENT_ELLIPSIS_O.create());
        observacionField.setPlaceholder("Ej.: se dio cambio de más a un cliente, billete de 100 sin registrar...");
        observacionField.setValueChangeMode(ValueChangeMode.EAGER);
        observacionField.setVisible(false);
        observacionField.addValueChangeListener(e -> observacionField.setInvalid(false));

        // Diferencia contra el esperado en pantalla (también al actualizarse el esperado)
        Runnable actualizarDiferencia = () -> {
            panelDif.removeClassNames("dc-dif-cuadre", "dc-dif-sobrante", "dc-dif-faltante");
            observacionField.removeClassNames("dc-obs-sobrante", "dc-obs-faltante");
            BigDecimal contado = efectivoRealField.getValue();
            if (contado == null) {
                valDif.setText("—");
                notaDif.setText("Escriba lo que contó en la gaveta");
                observacionField.setVisible(false);
                return;
            }
            BigDecimal diferencia = contado.subtract(efectivoEsperado);
            observacionField.setVisible(true);
            observacionField.setRequiredIndicatorVisible(diferencia.signum() != 0);
            if (diferencia.signum() == 0) {
                valDif.setText("RD$ 0.00");
                notaDif.setText("¡Cuadre perfecto!");
                panelDif.addClassName("dc-dif-cuadre");
                observacionField.setLabel("Observación (opcional)");
            } else if (diferencia.signum() > 0) {
                valDif.setText("+RD$ " + MONEDA_FORMAT.format(diferencia));
                notaDif.setText("Sobrante: hay más efectivo del esperado");
                panelDif.addClassName("dc-dif-sobrante");
                observacionField.setLabel("¿Por qué hay sobrante? (obligatorio)");
                observacionField.addClassName("dc-obs-sobrante");
            } else {
                valDif.setText("-RD$ " + MONEDA_FORMAT.format(diferencia.abs()));
                notaDif.setText("Faltante: hay menos efectivo del esperado");
                panelDif.addClassName("dc-dif-faltante");
                observacionField.setLabel("¿Por qué hay faltante? (obligatorio)");
                observacionField.addClassName("dc-obs-faltante");
            }
        };
        efectivoRealField.addValueChangeListener(e -> actualizarDiferencia.run());

        // ---------- Conteo por billetes y monedas (opcional) ----------
        // El total del desglose llena el efectivo contado
        Div desglose = new Div(
                grupoDesglose("Billetes", CajaService.BILLETES, cantidades),
                grupoDesglose("Monedas", CajaService.MONEDAS, cantidades));
        desglose.addClassName("dc-desglose");
        desglose.setVisible(false);

        Runnable sumarDesglose = () -> {
            cantidades.forEach((den, campo) -> {
                Integer c = campo.getValue();
                boolean valida = c != null && c >= 0 && c <= CajaService.MAX_CANTIDAD_DENOMINACION;
                campo.getElement().getParent().getChild(2).setText(c == null ? formatear(BigDecimal.ZERO)
                        : valida ? formatear(BigDecimal.valueOf((long) den * c)) : "—");
                campo.getParent().ifPresent(celda -> ((Div) celda).setClassName("dc-den-cero", c == null || c == 0));
            });
            try {
                efectivoRealField.setValue(CajaService.totalDesglose(conteoDesglose()));
            } catch (IllegalArgumentException ex) {
                efectivoRealField.setValue(null); // una cantidad inválida: sin total hasta corregirla
            }
        };
        java.util.List<com.vaadin.flow.component.textfield.IntegerField> orden = new java.util.ArrayList<>(cantidades.values());
        for (int i = 0; i < orden.size(); i++) {
            com.vaadin.flow.component.textfield.IntegerField campo = orden.get(i);
            campo.addValueChangeListener(e -> sumarDesglose.run());
            // Enter pasa a la siguiente cantidad (la última, a la observación) en vez de cerrar
            com.vaadin.flow.component.Focusable<?> siguiente = i + 1 < orden.size() ? orden.get(i + 1) : observacionField;
            com.vaadin.flow.component.Shortcuts.addShortcutListener(campo, siguiente::focus, Key.ENTER).listenOn(campo);
        }

        porBilletes.addClassName("dc-por-billetes");
        porBilletes.addValueChangeListener(e -> {
            boolean activo = Boolean.TRUE.equals(e.getValue());
            desglose.setVisible(activo);
            efectivoRealField.setReadOnly(activo);
            efectivoRealField.setHelperText(activo ? "Suma del conteo por billetes y monedas" : null);
            if (activo) {
                sumarDesglose.run();
                orden.get(0).focus();
            } else {
                efectivoRealField.focus();
            }
        });

        Div panelConteo = new Div(efectivoRealField, panelDif);
        panelConteo.addClassName("dc-conteo");

        Div cuerpo = new Div(cabecera, columnas, porBilletes, desglose, panelConteo, observacionField);
        cuerpo.addClassName("dc-cuerpo");
        add(cuerpo);

        // ---------- Botones ----------
        Button cancelBtn = new Button("Cancelar", e -> close());
        cancelBtn.addClassName("dc-btn-secundario");

        Button processBtn = new Button("Cerrar Caja [Enter]", VaadinIcon.LOCK.create());
        processBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        processBtn.addClassName("dc-btn-cerrar");
        processBtn.addClickShortcut(Key.ENTER);

        processBtn.addClickListener(e -> {
            if (confirmando) {
                return; // ya hay una confirmación abierta (p. ej. Enter repetido)
            }
            BigDecimal contado;
            java.util.Map<Integer, Integer> conteo = porBilletes.getValue() ? conteoDesglose() : null;
            try {
                contado = conteo != null ? CajaService.totalDesglose(conteo)
                        : CajaService.validarEfectivoContado(efectivoRealField.getValue());
            } catch (IllegalArgumentException ex) {
                error(conteo != null ? "Revise el conteo por billetes" : "Revise el efectivo contado", ex,
                        conteo != null ? orden.get(0)::focus : efectivoRealField::focus);
                return;
            }

            // Mientras contaba pudo entrar o salir efectivo en este turno (p. ej. un
            // abono desde otra pantalla): se compara con el esperado de ahora mismo
            BigDecimal antes = efectivoEsperado;
            ResumenCajaDTO ahora;
            try {
                ahora = cajaService.obtenerResumenCaja(turnoId);
            } catch (RuntimeException ex) {
                error("No se pudo cerrar la caja", ex, null);
                return;
            }
            if (ahora.getEfectivoEsperado().compareTo(antes) != 0) {
                pintarResumen(ahora);
                actualizarDiferencia.run();
                com.maxsoft.application.util.ClaseUtil.mostrarAvisoLineas("El efectivo esperado cambió",
                        "Mientras contaba se registró un movimiento en este turno. La pantalla ya está al día.",
                        java.util.List.of("Antes: " + formatear(antes), "Ahora: " + formatear(efectivoEsperado)),
                        "Revise la diferencia y vuelva a pulsar Cerrar Caja.", false, efectivoRealField::focus);
                return;
            }

            String observacion;
            try {
                observacion = CajaService.validarObservacionCierre(contado.subtract(efectivoEsperado),
                        observacionField.getValue());
            } catch (IllegalArgumentException ex) {
                observacionField.setErrorMessage(ex.getMessage());
                observacionField.setInvalid(true);
                observacionField.focus();
                return;
            }
            BigDecimal contadoFinal = contado;
            confirmarCierre(turno, efectivoEsperado, contadoFinal, observacion, conteo,
                    () -> ejecutarCierre(cajaService, turnoId, usuario, contadoFinal, observacion, conteo));
        });

        getFooter().add(cancelBtn, processBtn);

        // Delivery en la calle: el dinero entra al liquidar, así que no se
        // cierra hasta liquidarlos o anularlos (el servicio también lo exige)
        java.util.List<String> deliveryPendiente = cajaService.pedidosDeliverySinLiquidar();
        if (!deliveryPendiente.isEmpty()) {
            Div aviso = new Div();
            aviso.addClassName("dc-aviso-delivery");
            aviso.getStyle()
                    .set("padding", "0.6rem 0.8rem")
                    .set("border-radius", "10px")
                    .set("background", "var(--lumo-error-color-10pct)")
                    .set("border-left", "4px solid var(--lumo-error-color)")
                    .set("color", "var(--lumo-error-text-color)");
            Span titulo = new Span("No se puede cerrar: " + deliveryPendiente.size()
                    + (deliveryPendiente.size() == 1 ? " pedido de delivery sin liquidar"
                    : " pedidos de delivery sin liquidar"));
            titulo.getStyle().set("font-weight", "700").set("display", "block");
            aviso.add(titulo);
            deliveryPendiente.stream().limit(6).forEach(p -> {
                Span linea = new Span("• " + p);
                linea.getStyle().set("display", "block").set("font-size", "0.85rem");
                aviso.add(linea);
            });
            if (deliveryPendiente.size() > 6) {
                Span mas = new Span("• y " + (deliveryPendiente.size() - 6) + " más");
                mas.getStyle().set("display", "block").set("font-size", "0.85rem");
                aviso.add(mas);
            }
            Span ayuda = new Span("Liquídelos en Delivery › Liquidar factura, o anúlelos, y vuelva a cerrar la caja.");
            ayuda.getStyle().set("display", "block").set("font-size", "0.8rem").set("margin-top", "0.25rem");
            aviso.add(ayuda);
            cuerpo.addComponentAsFirst(aviso);

            processBtn.setEnabled(false);
            processBtn.setTooltipText("Hay delivery sin liquidar");
        }

        addOpenedChangeListener(e -> {
            if (e.isOpened()) {
                efectivoRealField.focus();
            }
        });
    }

    /** true mientras se muestra la pregunta "¿Está seguro?". */
    private boolean confirmando;

    /** Contar el efectivo por billetes y monedas en vez de escribir el total. */
    private final com.vaadin.flow.component.checkbox.Checkbox porBilletes =
            new com.vaadin.flow.component.checkbox.Checkbox("Contar por billetes y monedas");

    /** Cantidad de cada billete y moneda (de mayor a menor, billetes primero). */
    private final java.util.Map<Integer, com.vaadin.flow.component.textfield.IntegerField> cantidades =
            new java.util.LinkedHashMap<>();

    /** El conteo escrito (denominación → cantidad), sin las vacías. */
    private java.util.Map<Integer, Integer> conteoDesglose() {
        java.util.Map<Integer, Integer> conteo = new java.util.LinkedHashMap<>();
        cantidades.forEach((den, campo) -> {
            if (campo.getValue() != null) {
                conteo.put(den, campo.getValue());
            }
        });
        return conteo;
    }

    /** Un grupo (billetes o monedas): por cada valor, su cantidad y su subtotal. */
    private static Div grupoDesglose(String titulo, java.util.List<Integer> valores,
            java.util.Map<Integer, com.vaadin.flow.component.textfield.IntegerField> cantidades) {
        Span t = new Span(titulo);
        t.addClassName("dc-desglose-titulo");
        Div celdas = new Div();
        celdas.addClassName("dc-desglose-celdas");
        celdas.getStyle().set("grid-template-columns", "repeat(" + valores.size() + ", minmax(0, 1fr))");
        for (Integer v : valores) {
            Span den = new Span("RD$ " + String.format("%,d", v));
            den.addClassName("dc-den-valor");
            com.vaadin.flow.component.textfield.IntegerField cant = new com.vaadin.flow.component.textfield.IntegerField();
            cant.setPlaceholder("0");
            cant.setMin(0);
            cant.setMax(CajaService.MAX_CANTIDAD_DENOMINACION);
            cant.setValueChangeMode(ValueChangeMode.EAGER);
            cant.setWidthFull();
            cant.addClassName("dc-den-cantidad");
            cant.setAriaLabel("Cantidad de RD$ " + v);
            Span sub = new Span(formatear(BigDecimal.ZERO));
            sub.addClassName("dc-den-subtotal");
            Div celda = new Div(den, cant, sub);
            celda.addClassNames("dc-den", "dc-den-cero");
            celdas.add(celda);
            cantidades.put(v, cant);
        }
        Div g = new Div(t, celdas);
        g.addClassName("dc-desglose-grupo");
        return g;
    }

    /** "1 × 2,000 · 3 × 500 · 4 × 25" (solo las denominaciones contadas). */
    private static String resumenDesglose(java.util.Map<Integer, Integer> conteo) {
        return conteo.entrySet().stream()
                .filter(e -> e.getValue() != null && e.getValue() > 0)
                .map(e -> e.getValue() + " × " + String.format("%,d", e.getKey()))
                .collect(java.util.stream.Collectors.joining(" · "));
    }

    /** Pregunta antes de cerrar, mostrando esperado, contado y diferencia. */
    private void confirmarCierre(CajaTurno turno, BigDecimal esperado, BigDecimal contado, String observacion,
            java.util.Map<Integer, Integer> conteo, Runnable alConfirmar) {
        confirmando = true;
        BigDecimal dif = contado.subtract(esperado);
        String textoDif = dif.signum() == 0 ? "Cuadre perfecto"
                : (dif.signum() > 0 ? "Sobrante de +RD$ " : "Faltante de -RD$ ") + MONEDA_FORMAT.format(dif.abs());

        Div resumen = new Div(
                lineaConfirmacion("Efectivo esperado", formatear(esperado), null),
                lineaConfirmacion("Efectivo contado", formatear(contado), null),
                lineaConfirmacion("Diferencia", textoDif,
                        dif.signum() < 0 ? "dc-dif-faltante" : dif.signum() > 0 ? "dc-dif-sobrante" : "dc-dif-cuadre"));
        if (conteo != null) {
            String detalle = resumenDesglose(conteo);
            Span desglose = new Span("Conteo: " + (detalle.isEmpty() ? "sin billetes ni monedas" : detalle));
            desglose.addClassName("dc-confirma-desglose");
            resumen.add(desglose);
        }
        if (observacion != null) {
            Span motivo = new Span((dif.signum() == 0 ? "Observación: " : "Motivo: ") + observacion);
            motivo.addClassName("dc-confirma-motivo");
            resumen.add(motivo);
        }
        resumen.addClassName("dc-confirma-resumen");
        Span aviso = new Span("Al cerrar, el turno ya no acepta ventas ni movimientos y se sale del punto de venta.");
        aviso.addClassName("dc-confirma-aviso");
        Div cuerpo = new Div(resumen, aviso);
        cuerpo.addClassName("dc-confirma");

        com.vaadin.flow.component.confirmdialog.ConfirmDialog cd = new com.vaadin.flow.component.confirmdialog.ConfirmDialog();
        cd.addClassNames("dc-dialogo", "dc-cierre", "pos-dialogo");
        String etiquetaCaja = turno.getCaja() != null ? turno.getCaja().getEtiqueta() : "la caja";
        cd.setHeader("¿Está seguro de cerrar " + etiquetaCaja + " (turno #" + turno.getId() + ")?");
        cd.setText(cuerpo);
        cd.setCancelable(true);
        cd.setCancelText("No, volver");
        cd.setConfirmText("Sí, cerrar " + etiquetaCaja);
        cd.setConfirmButtonTheme("error primary");
        cd.addConfirmListener(ev -> {
            confirmando = false;
            alConfirmar.run();
        });
        cd.addCancelListener(ev -> confirmando = false);
        cd.addRejectListener(ev -> confirmando = false);
        cd.open();
    }

    private Div lineaConfirmacion(String etiqueta, String valor, String clase) {
        Span l = new Span(etiqueta);
        Span v = new Span(valor);
        v.addClassName("dc-monto");
        Div d = new Div(l, v);
        d.addClassName("dc-confirma-linea");
        if (clase != null) {
            d.addClassName(clase);
        }
        return d;
    }

    private void ejecutarCierre(CajaService cajaService, Integer turnoId, String usuario, BigDecimal contado,
            String observacion, java.util.Map<Integer, Integer> conteo) {
            // El servicio recalcula el esperado con los movimientos al momento del cierre
            CajaTurno cerrada;
            try {
                cerrada = conteo != null
                        ? cajaService.cerrarCajaConDesglose(turnoId, usuario, conteo, observacion)
                        : cajaService.cerrarCaja(turnoId, usuario, contado, observacion);
            } catch (RuntimeException ex) {
                // Si el servidor recalculó otra diferencia, aquí dice qué falta (p. ej. el motivo)
                error("No se pudo cerrar la caja", ex, null);
                return;
            }

            BigDecimal dif = cerrada.getDiferencia() != null ? cerrada.getDiferencia() : BigDecimal.ZERO;
            String detalleDif = dif.signum() == 0 ? "cuadre perfecto"
                    : (dif.signum() > 0 ? "sobrante RD$ " : "faltante RD$ ") + MONEDA_FORMAT.format(dif.abs());

            Notification.show("Caja cerrada exitosamente (" + detalleDif + ").",
                    3500, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_SUCCESS);

            // Ticket del cierre (si falla la impresión, la caja ya quedó cerrada;
            // se puede reimprimir desde Caja Diaria)
            try {
                com.maxsoft.application.util.ImpresionHtmlUtil.imprimir(UI.getCurrent(),
                        cajaService.generarTicketCierreHtml(cerrada.getId(), false));
            } catch (Exception exImp) {
                Notification.show("La caja se cerró, pero no se pudo imprimir el ticket: " + exImp.getMessage()
                        + ". Puede reimprimirlo desde Caja Diaria.", 5000, Notification.Position.MIDDLE)
                        .addThemeVariants(NotificationVariant.LUMO_WARNING);
            }

            close();
            if (this.onCierreExitoso != null) {
                this.onCierreExitoso.run();
            }
            // Se queda en el POS: muestra "Caja cerrada" y el botón "Abrir caja"
            // (antes iba a la pantalla principal, que salía en blanco)
    }

    /** Error en un diálogo (un aviso de pocos segundos se pierde); al cerrarlo corre {@code alCerrar}. */
    private static void error(String titulo, RuntimeException ex, Runnable alCerrar) {
        com.maxsoft.application.util.ClaseUtil.mostrarAvisoLineas(titulo, "La caja sigue abierta.",
                java.util.List.of(ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName()),
                null, true, alCerrar);
    }

    // ============================================================
    // Componentes
    // ============================================================
    private Div columna(String titulo, String clase, VaadinIcon ic, Component... filas) {
        Div cab = new Div(icono(ic), new Span(titulo));
        cab.addClassName("dc-col-titulo");
        Div col = new Div(cab);
        col.add(filas);
        col.addClassNames("dc-col", clase);
        return col;
    }

    private Div fila(VaadinIcon ic, String etiqueta, BigDecimal valor) {
        Span lbl = new Span(etiqueta);
        lbl.addClassName("dc-fila-etiqueta");
        Div f = new Div(icono(ic), lbl, monto(valor, "dc-monto"));
        f.addClassName("dc-fila");
        if (valor == null || valor.signum() == 0) {
            f.addClassName("dc-fila-cero");
        }
        return f;
    }

    private Span monto(BigDecimal valor, String clases) {
        Span s = new Span(formatear(valor));
        for (String c : clases.split(" ")) {
            s.addClassName(c);
        }
        if (valor != null && valor.signum() < 0) {
            s.addClassName("dc-negativo");
        }
        return s;
    }

    private Icon icono(VaadinIcon ic) {
        Icon i = ic.create();
        i.addClassName("dc-icono");
        return i;
    }

    private static String formatear(BigDecimal monto) {
        BigDecimal m = monto != null ? monto : BigDecimal.ZERO;
        return (m.signum() < 0 ? "-RD$ " : "RD$ ") + MONEDA_FORMAT.format(m.abs());
    }
}
