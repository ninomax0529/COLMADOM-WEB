package com.maxsoft.application.view.componente.pos;

import com.maxsoft.application.enums.FormaPago;
import com.maxsoft.application.servicio.interfaces.venta.ClienteService;
import com.maxsoft.application.servicio.interfaces.venta.EstadoFacturaService;
import com.maxsoft.application.servicio.interfaces.venta.TipoVentaService;
import com.maxsoft.application.util.PagoVentaUtil;
import com.maxsoft.application.view.venta.puntoVenta.TicketVenta;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.KeyModifier;
import com.vaadin.flow.component.Shortcuts;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;

/**
 * Cobro de contado en el local: efectivo, tarjeta, transferencia o mixto
 * (una parte con tarjeta o transferencia y el resto en efectivo). El delivery
 * tiene su propio diálogo ({@link DialogoDelivery}, con "paga con" y cliente
 * opcional): Alt+D aquí cierra este y abre aquel.
 */
public class DialogoCobroEfectivo extends Dialog {

    private static final DecimalFormat MONEDA_FORMAT = new DecimalFormat("#,##0.00");
    // Para los botones de billetes: "1,000" en vez de "1,000.00"
    private static final DecimalFormat MONEDA_ENTERA = new DecimalFormat("#,##0");

    /** tipo_venta 1 = CONTADO; estado_factura 2 = PAGADA. */
    private static final int TIPO_VENTA_CONTADO = 1;
    private static final int ESTADO_FACTURA_PAGADA = 2;

    /**
     * Teclas de los billetes rápidos, en orden: Exacto y los siguientes.
     * No se usan F2, F3, F4 ni F6 (son del POS) ni F5 (bloqueo de recarga).
     */
    private static final Key[] TECLAS_BILLETES = {Key.F1, Key.F7, Key.F8, Key.F9, Key.F10};
    private static final String[] NOMBRES_TECLAS = {"F1", "F7", "F8", "F9", "F10"};

    /** Una pastilla de atajo: teclas dibujadas (Alt + T) y lo que hace. Estilo en dialogo-caja.css. */
    private static Div atajo(String clase, VaadinIcon icono, String accion, String... teclas) {
        Div combinacion = new Div();
        combinacion.addClassName("pos-atajo-teclas");
        for (int i = 0; i < teclas.length; i++) {
            if (i > 0) {
                Span mas = new Span("+");
                mas.addClassName("pos-atajo-mas");
                combinacion.add(mas);
            }
            Span tecla = new Span(teclas[i]);
            tecla.addClassName("pos-tecla");
            combinacion.add(tecla);
        }
        com.vaadin.flow.component.icon.Icon ic = icono.create();
        ic.addClassName("pos-atajo-icono");
        Span texto = new Span(accion);
        texto.addClassName("pos-atajo-accion");
        Div pastilla = new Div(combinacion, ic, texto);
        pastilla.addClassNames("pos-atajo", clase);
        return pastilla;
    }

    /**
     * Ya se mandó a guardar: un segundo Enter o clic (lector de códigos,
     * doble toque, sistema lento) no debe crear otra factura.
     */
    private boolean procesando = false;

    private final BigDecimal total;

    /** TARJETA o TRANSFERENCIA mientras se cobra con ese medio; null = solo efectivo. */
    private FormaPago otroMedio;

    private final BigDecimalField cashGivenField = new BigDecimalField("Efectivo recibido (RD$)");
    private final BigDecimalField montoOtroField = new BigDecimalField();
    private final TextField referenciaField = new TextField();
    private final Div panelOtro = new Div();
    private final Div billetesRapidos = new Div();
    private final Span changeDueLabel = new Span();
    private final Button btnTarjeta = new Button("Tarjeta [Alt+T]", VaadinIcon.CREDIT_CARD.create());
    private final Button btnTransferencia = new Button("Transferencia [Alt+B]", VaadinIcon.EXCHANGE.create());

    @FunctionalInterface
    public interface AccionGuardarVenta {
        /** true si la factura se guardó; false deja el diálogo abierto para corregir y reintentar. */
        boolean ejecutar(TicketVenta ticket);
    }

    /**
     * @param onCambiarADelivery Alt+D: cierra este diálogo y abre el de delivery
     */
    public DialogoCobroEfectivo(
            TicketVenta ticket,
            EstadoFacturaService estadoFacturaService,
            ClienteService clienteService,
            TipoVentaService tipoVentaService,
            AccionGuardarVenta onGuardar,
            Runnable onCerrarTicketActual,
            Runnable onEnfocarBuscador,
            Runnable onCambiarADelivery
    ) {
        addClassName("pos-dialogo");
        setHeaderTitle("Cobrar - " + ticket.getId());
        // Se ajusta a la pantalla (antes 470 px fijos)
        setWidth("min(1100px, 95vw)");

        VerticalLayout dialogLayout = new VerticalLayout();
        dialogLayout.setSpacing(true);
        dialogLayout.setPadding(false);

        total = PagoVentaUtil.totalCobrable(ticket.getTotalAmount());

        // Total grande, para leerlo de lejos
        Span lblTotalTitulo = new Span("Total a pagar");
        lblTotalTitulo.getStyle().set("font-size", "var(--lumo-font-size-m)")
                .set("font-weight", "600").set("letter-spacing", "0.5px")
                .set("color", "#d1fae5");
        Span lblTotal = new Span("RD$ " + MONEDA_FORMAT.format(total));
        lblTotal.getStyle().set("font-size", "2.6rem").set("font-weight", "800").set("line-height", "1.1")
                .set("color", "#ffffff");
        Div cajaTotal = new Div(lblTotalTitulo, lblTotal);
        cajaTotal.setWidthFull();
        // Total en verde: se distingue de un vistazo
        cajaTotal.getStyle()
                .set("display", "flex").set("flex-direction", "column").set("align-items", "center")
                .set("padding", "var(--lumo-space-m)")
                .set("border-radius", "var(--lumo-border-radius-l)")
                .set("background", "linear-gradient(120deg, #0b4d2c, #13804a 70%, #1f9d5c)")
                .set("box-shadow", "0 4px 12px rgba(11, 77, 44, 0.25)")
                .set("box-sizing", "border-box");

        // Tarjeta / transferencia: un toque (o su tecla) lo activa; otro toque vuelve a solo efectivo
        btnTarjeta.setTooltipText("Cobrar con tarjeta (datáfono). Si el cliente ya dio efectivo, la tarjeta cubre el resto.");
        btnTransferencia.setTooltipText("Cobrar por transferencia (B de banco). Pide el número de referencia.");
        for (Button b : List.of(btnTarjeta, btnTransferencia)) {
            b.getStyle().set("flex", "1 1 0").set("margin", "0").set("font-weight", "600");
        }
        btnTarjeta.addClickListener(e -> alternarMedio(FormaPago.TARJETA));
        btnTransferencia.addClickListener(e -> alternarMedio(FormaPago.TRANSFERENCIA));
        btnTarjeta.addClickShortcut(Key.KEY_T, KeyModifier.ALT).listenOn(this);
        btnTransferencia.addClickShortcut(Key.KEY_B, KeyModifier.ALT).listenOn(this);
        Div medios = new Div(btnTarjeta, btnTransferencia);
        medios.setWidthFull();
        medios.getStyle().set("display", "flex").set("gap", "var(--lumo-space-xs)");

        // Monto y referencia del otro medio (solo visible cuando se usa)
        montoOtroField.setWidth("40%");
        montoOtroField.setValueChangeMode(ValueChangeMode.EAGER);
        montoOtroField.addValueChangeListener(e -> actualizar());
        referenciaField.setMaxLength(60);
        referenciaField.getStyle().set("flex", "1");
        panelOtro.add(montoOtroField, referenciaField);
        panelOtro.setWidthFull();
        panelOtro.getStyle()
                .set("display", "flex").set("gap", "var(--lumo-space-s)").set("flex-wrap", "wrap")
                .set("padding", "0 var(--lumo-space-s)")
                .set("border-radius", "var(--lumo-border-radius-l)")
                .set("background", "var(--lumo-primary-color-10pct)")
                .set("box-sizing", "border-box");
        panelOtro.setVisible(false);

        // Efectivo en BigDecimal (dinero nunca en double)
        cashGivenField.setPlaceholder("Vacío = pago exacto");
        cashGivenField.setWidthFull();
        cashGivenField.setValueChangeMode(ValueChangeMode.EAGER);
        cashGivenField.getStyle().set("font-size", "1.3rem");
        cashGivenField.addValueChangeListener(event -> actualizarDevuelta());

        // Devuelta grande: verde si alcanza, rojo con lo que falta si no
        changeDueLabel.setWidthFull();
        changeDueLabel.getStyle()
                .set("display", "block").set("text-align", "center")
                .set("font-size", "1.9rem").set("font-weight", "800")
                .set("padding", "var(--lumo-space-xs)")
                .set("border-radius", "var(--lumo-border-radius-l)")
                .set("box-sizing", "border-box");

        // Billetes rápidos: un toque (o su tecla) pone con cuánto paga el cliente
        billetesRapidos.setWidthFull();
        billetesRapidos.getStyle()
                .set("display", "flex")
                .set("flex-wrap", "wrap")
                .set("gap", "var(--lumo-space-xs)");

        // Atajos de teclado: cada tecla dibujada como tecla, con lo que hace
        Div ayuda = new Div();
        ayuda.addClassName("pos-atajos");
        ayuda.add(atajo("pos-atajo-cobrar", VaadinIcon.CHECK, "Cobrar", "Enter"),
                atajo("pos-atajo-cancelar", VaadinIcon.CLOSE, "Cancelar", "Esc"),
                atajo("pos-atajo-tarjeta", VaadinIcon.CREDIT_CARD, "Tarjeta", "Alt", "T"),
                atajo("pos-atajo-transferencia", VaadinIcon.EXCHANGE, "Transferencia", "Alt", "B"));
        if (onCambiarADelivery != null) {
            ayuda.add(atajo("pos-atajo-delivery", VaadinIcon.TRUCK, "Delivery", "Alt", "D"));
        }

        dialogLayout.add(cajaTotal, medios, panelOtro, cashGivenField, billetesRapidos, changeDueLabel, ayuda);
        add(dialogLayout);
        actualizar();

        // Delivery: su propio diálogo (con "paga con" para llevar la devuelta)
        if (onCambiarADelivery != null) {
            Shortcuts.addShortcutListener(this, () -> {
                if (procesando) {
                    return;
                }
                close();
                onCambiarADelivery.run();
            }, Key.KEY_D, KeyModifier.ALT);
        }

        Button cancelButton = new Button("Cancelar [Esc]", e -> close());
        Button confirmButton = new Button("Completar venta [Enter]", VaadinIcon.CHECK.create());
        confirmButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);

        // Atajo global para procesar venta con Enter
        Shortcuts.addShortcutListener(this, () -> confirmButton.click(), Key.ENTER);

        confirmButton.addClickListener(e -> {

            if (procesando) {
                return;
            }

            // Cómo paga: vacío = todo en efectivo (como antes)
            final List<PagoVentaUtil.Pago> pagos;
            BigDecimal efectivoRecibido = cashGivenField.getValue();
            if (otroMedio == null) {
                // Si escribió con cuánto paga, no puede ser menos que el total (la
                // caja quedaría descuadrada). Vacío = exacto.
                if (efectivoInsuficiente(efectivoRecibido, total)) {
                    error("El efectivo recibido es menor que el total (RD$ " + MONEDA_FORMAT.format(total) + ")");
                    cashGivenField.focus();
                    return;
                }
                pagos = List.of();
            } else {
                String medio = otroMedio.getDescripcion().toLowerCase();
                BigDecimal otro = montoOtroField.getValue();
                if (otro == null || otro.signum() <= 0) {
                    error("Escribe el monto cobrado con " + medio + ".");
                    montoOtroField.focus();
                    return;
                }
                otro = otro.setScale(2, RoundingMode.HALF_UP);
                BigDecimal resto = total.subtract(otro);
                if (resto.signum() < 0) {
                    error("El monto con " + medio + " (RD$ " + MONEDA_FORMAT.format(otro)
                            + ") pasa del total (RD$ " + MONEDA_FORMAT.format(total) + ").");
                    montoOtroField.focus();
                    return;
                }
                if (resto.signum() == 0) {
                    efectivoRecibido = null;
                } else if (efectivoInsuficiente(efectivoRecibido, resto)) {
                    error("El efectivo recibido es menor que lo que falta (RD$ " + MONEDA_FORMAT.format(resto) + ")");
                    cashGivenField.focus();
                    return;
                }
                List<PagoVentaUtil.Pago> lista = new ArrayList<>();
                lista.add(new PagoVentaUtil.Pago(otroMedio, otro, referenciaField.getValue()));
                if (resto.signum() > 0) {
                    lista.add(PagoVentaUtil.Pago.efectivo(resto));
                }
                try {
                    pagos = PagoVentaUtil.validar(lista, total);
                } catch (IllegalArgumentException ex) {
                    error(ex.getMessage());
                    referenciaField.focus();
                    return;
                }
            }

            // Cliente de contado: PUBLICO GENERAL (por nombre, no por posición)
            final com.maxsoft.application.modelo.Cliente clienteGenerico;
            try {
                clienteGenerico = clienteService.getClienteGenerico();
            } catch (IllegalStateException ex) {
                Notification.show(ex.getMessage(), 4000, Notification.Position.MIDDLE)
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
                return;
            }

            ticket.setDelivery(null);
            ticket.setEstadoFactura(estadoFacturaService.getEstadoFactura(ESTADO_FACTURA_PAGADA));
            ticket.setCliente(clienteGenerico);
            ticket.setNombreCliente(clienteGenerico.getNombre());
            ticket.setDireccion(clienteGenerico.getDireccion());
            ticket.setTipoVenta(tipoVentaService.getTipoVenta(TIPO_VENTA_CONTADO));
            ticket.setPagos(pagos);

            // Validado: desde aquí solo se factura una vez
            procesando = true;
            confirmButton.setEnabled(false);

            // Para mostrar la devuelta en el POS después de cerrar este diálogo
            ticket.setEfectivoRecibido(efectivoRecibido);

            boolean guardada = onGuardar == null || onGuardar.ejecutar(ticket);
            if (!guardada) {
                // No se guardó (sin existencia, lote vencido…): el aviso ya salió.
                // El diálogo queda abierto para corregir y volver a cobrar.
                procesando = false;
                confirmButton.setEnabled(true);
                cashGivenField.focus();
                return;
            }
            if (onCerrarTicketActual != null) {
                onCerrarTicketActual.run();
            }
            close();

            if (onEnfocarBuscador != null) {
                onEnfocarBuscador.run();
            }
        });

        getFooter().add(cancelButton, confirmButton);

        addOpenedChangeListener(e -> {
            if (e.isOpened()) {
                cashGivenField.focus();
            }
        });
    }

    /**
     * Activa la tarjeta o la transferencia; si ya estaba activa, vuelve a
     * solo efectivo. Si el cliente ya dio parte en efectivo, el otro medio
     * cubre el resto (pago mixto); si no, cubre todo el total.
     */
    private void alternarMedio(FormaPago medio) {
        if (procesando) {
            return;
        }
        if (otroMedio == medio) {
            otroMedio = null;
            montoOtroField.clear();
            referenciaField.clear();
            actualizar();
            cashGivenField.focus();
            return;
        }
        otroMedio = medio;

        BigDecimal efectivo = cashGivenField.getValue();
        BigDecimal monto = total;
        if (efectivo != null && efectivo.signum() > 0 && efectivo.compareTo(total) < 0) {
            monto = total.subtract(efectivo.setScale(2, RoundingMode.HALF_UP));
        } else {
            cashGivenField.clear();
        }

        boolean tarjeta = medio == FormaPago.TARJETA;
        montoOtroField.setLabel(tarjeta ? "Con tarjeta (RD$)" : "Por transferencia (RD$)");
        referenciaField.setLabel(tarjeta ? "Aprobación (opcional)" : "Referencia (obligatoria)");
        referenciaField.setPlaceholder(tarjeta ? "Núm. de aprobación del voucher" : "Núm. de referencia");
        referenciaField.setRequiredIndicatorVisible(!tarjeta);
        referenciaField.clear();
        montoOtroField.setValue(monto);
        actualizar();
        referenciaField.focus();
    }

    /** Lo que falta por cobrar en efectivo después de la tarjeta o transferencia. */
    private BigDecimal restoEfectivo() {
        if (otroMedio == null) {
            return total;
        }
        BigDecimal otro = montoOtroField.getValue();
        return otro == null ? total : total.subtract(otro.setScale(2, RoundingMode.HALF_UP));
    }

    /** Refresca botones, panel, billetes y devuelta según el medio y los montos. */
    private void actualizar() {
        btnTarjeta.removeThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnTransferencia.removeThemeVariants(ButtonVariant.LUMO_PRIMARY);
        if (otroMedio == FormaPago.TARJETA) {
            btnTarjeta.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        } else if (otroMedio == FormaPago.TRANSFERENCIA) {
            btnTransferencia.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        }
        panelOtro.setVisible(otroMedio != null);

        BigDecimal resto = restoEfectivo();
        boolean conEfectivo = resto.signum() > 0;
        cashGivenField.setVisible(conEfectivo);
        cashGivenField.setLabel(otroMedio == null ? "Efectivo recibido (RD$)"
                : "Efectivo por el resto: RD$ " + MONEDA_FORMAT.format(resto.max(BigDecimal.ZERO)));
        armarBilletes(conEfectivo ? resto : BigDecimal.ZERO);
        actualizarDevuelta();
    }

    private void armarBilletes(BigDecimal monto) {
        billetesRapidos.removeAll();
        List<BigDecimal> montos = montosRapidos(monto);
        billetesRapidos.setVisible(!montos.isEmpty());
        for (int i = 0; i < montos.size(); i++) {
            BigDecimal m = montos.get(i);
            // El primero siempre es el monto exacto
            boolean exacto = i == 0;
            String texto = exacto ? "Exacto" : MONEDA_ENTERA.format(m);
            Button b = new Button(i < TECLAS_BILLETES.length ? texto + " [" + NOMBRES_TECLAS[i] + "]" : texto);
            b.addThemeVariants(exacto ? ButtonVariant.LUMO_SUCCESS : ButtonVariant.LUMO_CONTRAST);
            b.getStyle().set("flex", "1 1 0").set("min-width", "5.5em").set("margin", "0").set("font-weight", "600");
            b.setTooltipText("El cliente paga con RD$ " + MONEDA_FORMAT.format(m));
            b.addClickListener(e -> {
                cashGivenField.setValue(m);
                // El foco vuelve al campo: Enter completa la venta
                cashGivenField.focus();
            });
            if (i < TECLAS_BILLETES.length) {
                // Solo dentro de este diálogo (F1 ya no abre la ayuda del navegador)
                b.addClickShortcut(TECLAS_BILLETES[i]).listenOn(this);
            }
            billetesRapidos.add(b);
        }
    }

    private void actualizarDevuelta() {
        BigDecimal resto = restoEfectivo();
        String texto;
        boolean falta;
        if (resto.signum() < 0) {
            texto = "Pasa del total por RD$ " + MONEDA_FORMAT.format(resto.negate());
            falta = true;
        } else if (resto.signum() == 0) {
            texto = "Todo con " + otroMedio.getDescripcion().toLowerCase();
            falta = false;
        } else {
            texto = textoDevuelta(cashGivenField.getValue(), resto);
            falta = texto.startsWith("Faltan");
        }
        changeDueLabel.setText(texto);
        changeDueLabel.getStyle()
                .set("color", falta ? "var(--lumo-error-text-color)" : "var(--lumo-success-text-color)")
                .set("background", falta ? "var(--lumo-error-color-10pct)" : "var(--lumo-success-color-10pct)");
    }

    private static void error(String mensaje) {
        Notification.show(mensaje, 3500, Notification.Position.MIDDLE)
                .addThemeVariants(NotificationVariant.LUMO_ERROR);
    }

    public static boolean efectivoInsuficiente(BigDecimal efectivo, BigDecimal total) {
        if (efectivo == null || total == null) {
            return false;
        }
        BigDecimal recibido = efectivo.setScale(2, RoundingMode.HALF_UP);
        return recibido.compareTo(total.setScale(2, RoundingMode.HALF_UP)) < 0;
    }

    /**
     * «Devuelta: RD$ 65.00», «Pago exacto» si el campo está vacío, o
     * «Faltan RD$ 35.00» si no alcanza.
     */
    public static String textoDevuelta(BigDecimal recibido, BigDecimal total) {
        if (recibido == null || total == null) {
            return "Pago exacto";
        }
        BigDecimal dif = recibido.setScale(2, RoundingMode.HALF_UP)
                .subtract(total.setScale(2, RoundingMode.HALF_UP));
        if (dif.signum() < 0) {
            return "Faltan RD$ " + MONEDA_FORMAT.format(dif.negate());
        }
        return "Devuelta: RD$ " + MONEDA_FORMAT.format(dif);
    }

    /** Múltiplos a los que se redondea el total (ej. 435 → 450, 500, 1000). */
    private static final int[] REDONDEOS = {50, 100, 500, 1000};
    /** Billetes dominicanos sueltos con que se suele pagar. */
    private static final int[] BILLETES = {200, 500, 1000, 2000};

    /**
     * "Exacto" + los montos con que el cliente probablemente pague: el total
     * redondeado hacia arriba (a 50, 100, 500 y 1000) y cada billete que
     * alcance. Ej.: total 435 → 435, 450, 500, 1000, 2000. Máximo 6 botones.
     */
    public static List<BigDecimal> montosRapidos(BigDecimal total) {
        if (total == null || total.signum() <= 0) {
            return List.of();
        }
        java.util.TreeSet<BigDecimal> montos = new java.util.TreeSet<>();
        BigDecimal exacto = total.setScale(2, RoundingMode.HALF_UP);
        montos.add(exacto);
        for (int r : REDONDEOS) {
            BigDecimal m = BigDecimal.valueOf(r);
            BigDecimal redondeado = exacto.divide(m, 0, RoundingMode.CEILING).multiply(m);
            if (redondeado.compareTo(exacto) > 0) {
                montos.add(redondeado.setScale(2));
            }
        }
        for (int billete : BILLETES) {
            BigDecimal b = BigDecimal.valueOf(billete).setScale(2);
            if (b.compareTo(exacto) > 0) {
                montos.add(b);
            }
        }
        return montos.stream().limit(6).toList();
    }
}
