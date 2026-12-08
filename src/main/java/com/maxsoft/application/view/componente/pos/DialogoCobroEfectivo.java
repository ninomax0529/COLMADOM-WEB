package com.maxsoft.application.view.componente.pos;

import com.maxsoft.application.servicio.interfaces.venta.ClienteService;
import com.maxsoft.application.servicio.interfaces.venta.EstadoFacturaService;
import com.maxsoft.application.servicio.interfaces.venta.TipoVentaService;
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
import com.vaadin.flow.data.value.ValueChangeMode;

import java.math.BigDecimal;
import java.text.DecimalFormat;

/**
 * Cobro de contado en el local. El delivery tiene su propio diálogo
 * ({@link DialogoDelivery}, con "paga con" y cliente opcional): Alt+D aquí
 * cierra este y abre aquel.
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

    /**
     * Ya se mandó a guardar: un segundo Enter o clic (lector de códigos,
     * doble toque, sistema lento) no debe crear otra factura.
     */
    private boolean procesando = false;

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
        setHeaderTitle("Cobrar - " + ticket.getId());
        // Se ajusta a la pantalla (antes 470 px fijos)
        setWidth("min(480px, 95vw)");

        VerticalLayout dialogLayout = new VerticalLayout();
        dialogLayout.setSpacing(true);
        dialogLayout.setPadding(false);

        BigDecimal total = ticket.getTotalAmount().setScale(2, java.math.RoundingMode.HALF_UP);

        // Total grande, para leerlo de lejos
        Span lblTotalTitulo = new Span("Total a pagar");
        lblTotalTitulo.getStyle().set("font-size", "var(--lumo-font-size-s)")
                .set("color", "var(--lumo-secondary-text-color)");
        Span lblTotal = new Span("RD$ " + MONEDA_FORMAT.format(total));
        lblTotal.getStyle().set("font-size", "2.2rem").set("font-weight", "800").set("line-height", "1.1");
        Div cajaTotal = new Div(lblTotalTitulo, lblTotal);
        cajaTotal.setWidthFull();
        cajaTotal.getStyle()
                .set("display", "flex").set("flex-direction", "column").set("align-items", "center")
                .set("padding", "var(--lumo-space-s)")
                .set("border-radius", "var(--lumo-border-radius-l)")
                .set("background", "var(--lumo-contrast-5pct)")
                .set("box-sizing", "border-box");

        // Efectivo en BigDecimal (dinero nunca en double)
        BigDecimalField cashGivenField = new BigDecimalField("Efectivo recibido (RD$)");
        cashGivenField.setPlaceholder("Vacío = pago exacto");
        cashGivenField.setWidthFull();
        cashGivenField.setValueChangeMode(ValueChangeMode.EAGER);
        cashGivenField.getStyle().set("font-size", "1.3rem");

        // Devuelta grande: verde si alcanza, rojo con lo que falta si no
        Span changeDueLabel = new Span();
        changeDueLabel.setWidthFull();
        changeDueLabel.getStyle()
                .set("display", "block").set("text-align", "center")
                .set("font-size", "1.9rem").set("font-weight", "800")
                .set("padding", "var(--lumo-space-xs)")
                .set("border-radius", "var(--lumo-border-radius-l)")
                .set("box-sizing", "border-box");

        Runnable actualizarDevuelta = () -> {
            String texto = textoDevuelta(cashGivenField.getValue(), total);
            boolean falta = texto.startsWith("Faltan");
            changeDueLabel.setText(texto);
            changeDueLabel.getStyle()
                    .set("color", falta ? "var(--lumo-error-text-color)" : "var(--lumo-success-text-color)")
                    .set("background", falta ? "var(--lumo-error-color-10pct)" : "var(--lumo-success-color-10pct)");
        };
        actualizarDevuelta.run();
        cashGivenField.addValueChangeListener(event -> actualizarDevuelta.run());

        // Billetes rápidos: un toque (o su tecla) pone con cuánto paga el cliente
        Div billetesRapidos = new Div();
        billetesRapidos.setWidthFull();
        billetesRapidos.getStyle()
                .set("display", "flex")
                .set("flex-wrap", "wrap")
                .set("gap", "var(--lumo-space-xs)");

        java.util.List<BigDecimal> montos = montosRapidos(ticket.getTotalAmount());
        for (int i = 0; i < montos.size(); i++) {
            BigDecimal monto = montos.get(i);
            // El primero siempre es el total exacto
            boolean exacto = i == 0;
            String texto = exacto ? "Exacto" : MONEDA_ENTERA.format(monto);
            Button b = new Button(i < TECLAS_BILLETES.length ? texto + " [" + NOMBRES_TECLAS[i] + "]" : texto);
            b.addThemeVariants(exacto ? ButtonVariant.LUMO_SUCCESS : ButtonVariant.LUMO_CONTRAST);
            b.getStyle().set("flex", "1 1 0").set("min-width", "5.5em").set("margin", "0").set("font-weight", "600");
            b.setTooltipText("El cliente paga con RD$ " + MONEDA_FORMAT.format(monto));
            b.addClickListener(e -> {
                cashGivenField.setValue(monto);
                // El foco vuelve al campo: Enter completa la venta
                cashGivenField.focus();
            });
            if (i < TECLAS_BILLETES.length) {
                // Solo dentro de este diálogo (F1 ya no abre la ayuda del navegador)
                b.addClickShortcut(TECLAS_BILLETES[i]).listenOn(this);
            }
            billetesRapidos.add(b);
        }

        Span ayuda = new Span("Enter cobra · Esc cancela · Alt+D lo manda por delivery");
        ayuda.getStyle().set("font-size", "var(--lumo-font-size-xs)")
                .set("color", "var(--lumo-secondary-text-color)");

        dialogLayout.add(cajaTotal, cashGivenField, billetesRapidos, changeDueLabel, ayuda);
        add(dialogLayout);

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

            // Si escribió con cuánto paga, no puede ser menos que el total (la
            // caja quedaría descuadrada). Vacío = exacto.
            if (efectivoInsuficiente(cashGivenField.getValue(), ticket.getTotalAmount())) {
                Notification.show("El efectivo recibido es menor que el total (RD$ "
                        + MONEDA_FORMAT.format(ticket.getTotalAmount()) + ")",
                        3000, Notification.Position.MIDDLE)
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
                cashGivenField.focus();
                return;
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

            // Validado: desde aquí solo se factura una vez
            procesando = true;
            confirmButton.setEnabled(false);

            // Para mostrar la devuelta en el POS después de cerrar este diálogo
            ticket.setEfectivoRecibido(cashGivenField.getValue());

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

    public static boolean efectivoInsuficiente(BigDecimal efectivo, BigDecimal total) {
        if (efectivo == null || total == null) {
            return false;
        }
        BigDecimal recibido = efectivo.setScale(2, java.math.RoundingMode.HALF_UP);
        return recibido.compareTo(total.setScale(2, java.math.RoundingMode.HALF_UP)) < 0;
    }

    /**
     * «Devuelta: RD$ 65.00», «Pago exacto» si el campo está vacío, o
     * «Faltan RD$ 35.00» si no alcanza.
     */
    public static String textoDevuelta(BigDecimal recibido, BigDecimal total) {
        if (recibido == null || total == null) {
            return "Pago exacto";
        }
        BigDecimal dif = recibido.setScale(2, java.math.RoundingMode.HALF_UP)
                .subtract(total.setScale(2, java.math.RoundingMode.HALF_UP));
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
    public static java.util.List<BigDecimal> montosRapidos(BigDecimal total) {
        if (total == null || total.signum() <= 0) {
            return java.util.List.of();
        }
        java.util.TreeSet<BigDecimal> montos = new java.util.TreeSet<>();
        BigDecimal exacto = total.setScale(2, java.math.RoundingMode.HALF_UP);
        montos.add(exacto);
        for (int r : REDONDEOS) {
            BigDecimal m = BigDecimal.valueOf(r);
            BigDecimal redondeado = exacto.divide(m, 0, java.math.RoundingMode.CEILING).multiply(m);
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
