package com.maxsoft.application.view.componente.pos;

import com.maxsoft.application.modelo.Cliente;
import com.maxsoft.application.modelo.Delivery;
import com.maxsoft.application.view.venta.puntoVenta.TicketVenta;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.KeyModifier;
import com.vaadin.flow.component.Shortcuts;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.util.List;

public class DialogoSeleccionCliente extends Dialog {

    private static final DecimalFormat MONEDA_FORMAT = new DecimalFormat("#,##0.00");

    /** Ya se confirmó: un segundo Enter o clic no debe crear otra factura. */
    private boolean procesando = false;
    private Button processBtn;
    private ComboBox<Cliente> clientCombo;
    private Runnable actualizarFichaCredito = () -> { };

    /** El cliente elegido se pasa del límite y un supervisor lo puede autorizar. */
    private boolean sobreLimite = false;

    /** Cómo quedó la ficha del cliente elegido. */
    private enum EstadoCredito { ALCANZA, SOBRE_LIMITE, NO_SE_LE_FIA }

    /** Datos y acciones del POS que el diálogo necesita (servicios y la clave de supervisor). */
    public interface Apoyo {

        /** Fecha de la deuda más vieja sin saldar del cliente (null si no debe). */
        java.util.Date deudaDesde(Cliente cliente);

        /** Más de estos días debiendo se marca en rojo (Configuración, Ventas / POS). */
        int diasDeudaVieja();

        /**
         * Pide permiso para fiar por encima del límite (la clave de un
         * supervisor si el conectado no lo tiene) y, si se da, ejecuta
         * {@code continuar}. Si se cancela no hace nada.
         */
        void autorizarSobreLimite(Cliente cliente, BigDecimal exceso, Runnable continuar);

        /** true si el conectado puede crear clientes desde aquí. */
        boolean puedeCrearCliente();

        /** Abre el alta rápida y entrega el cliente creado. */
        void crearCliente(java.util.function.Consumer<Cliente> alCrear);
    }

    @FunctionalInterface
    public interface AccionConfirmarFiado {
        /**
         * El diálogo queda abierto mientras se guarda: la vista lo cierra si la
         * factura se guardó, o llama a {@link #reintentar()} si no.
         */
        void ejecutar(Cliente clienteSeleccionado, boolean esDelivery, Delivery motorista, String direccion);
    }

    /**
     * La venta no se guardó (sin existencia, otra caja ya usó el crédito, se
     * canceló lo de los vacíos…): se puede corregir y confirmar otra vez sin
     * volver a buscar el cliente.
     */
    public void reintentar() {
        procesando = false;
        actualizarFichaCredito.run(); // rehabilita el botón si el crédito alcanza
        if (processBtn.isEnabled()) {
            processBtn.focus();
        } else {
            clientCombo.focus();
        }
    }

    public DialogoSeleccionCliente(
            TicketVenta ticket,
            List<Cliente> listaClientes,
            List<Delivery> listaDeliveries,
            Apoyo apoyo,
            AccionConfirmarFiado onConfirmar
    ) {
        addClassName("pos-dialogo");
        setHeaderTitle("Registrar Venta Fiada - " + ticket.getId());
        setWidth("min(600px, 95vw)");
        setCloseOnEsc(true);
        setCloseOnOutsideClick(false);

        VerticalLayout layout = new VerticalLayout();
        layout.setSpacing(true);
        layout.setPadding(false);
        layout.setWidthFull();

        BigDecimal subtotalProductos = ticket.getTotalAmount() != null ? ticket.getTotalAmount() : BigDecimal.ZERO;

        clientCombo = new ComboBox<>("Seleccionar Cliente (Fiado)");
        // Se busca por nombre, apodo, cédula o celular; la lista muestra lo que debe
        clientCombo.setItems(this::coincideCliente, listaClientes);
        clientCombo.setItemLabelGenerator(DialogoSeleccionCliente::etiquetaCliente);
        clientCombo.setWidthFull();

        // Cliente que no está en la libreta: se crea aquí mismo y queda elegido
        Button btnNuevo = new Button("+ Nuevo [Alt+N]", e -> apoyo.crearCliente(nuevo -> {
            listaClientes.add(nuevo);
            clientCombo.setItems(this::coincideCliente, listaClientes);
            clientCombo.setValue(nuevo);
            processBtn.focus();
        }));
        btnNuevo.setTooltipText("Crear un cliente que no está en la lista");
        btnNuevo.setVisible(apoyo.puedeCrearCliente());
        // Solo si el botón está visible (quien no puede crear clientes no lo ve)
        if (apoyo.puedeCrearCliente()) {
            btnNuevo.addClickShortcut(Key.KEY_N, KeyModifier.ALT).listenOn(this);
        }
        HorizontalLayout filaCliente = new HorizontalLayout(clientCombo, btnNuevo);
        filaCliente.setWidthFull();
        filaCliente.setPadding(false);
        filaCliente.setAlignItems(FlexComponent.Alignment.BASELINE);
        filaCliente.setFlexGrow(1, clientCombo);

        HorizontalLayout tipoEntregaLayout = new HorizontalLayout();
        tipoEntregaLayout.setWidthFull();
        tipoEntregaLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);

        Button btnLocal = new Button("1. Local [Alt+L]", VaadinIcon.SHOP.create());
        Button btnDelivery = new Button("2. Delivery [Alt+D]", VaadinIcon.TRUCK.create());

        btnLocal.setWidth("48%");
        btnDelivery.setWidth("48%");

        VerticalLayout deliveryLayout = new VerticalLayout();
        deliveryLayout.setPadding(false);
        deliveryLayout.setSpacing(true);
        deliveryLayout.setVisible(false);

        TextField direccionField = new TextField("Dirección de entrega");
        direccionField.setPlaceholder("Vacía: la dirección del cliente");
        direccionField.setWidthFull();
        direccionField.setMaxLength(150);
        // Valor al servidor mientras se escribe (Enter llegaba antes que el texto)
        direccionField.setValueChangeMode(ValueChangeMode.EAGER);
        // Ticket renombrado (ej. "29-5"): ese nombre es la dirección
        if (ticket.getNombrePersonalizado() != null) {
            direccionField.setValue(ticket.getNombrePersonalizado());
        }

        ComboBox<Delivery> cbDelivery = new ComboBox<>("Asignar Motorista (Delivery)");
        cbDelivery.setItems(listaDeliveries);
        cbDelivery.setItemLabelGenerator(d -> d.getNombre() != null ? d.getNombre() : "");
        cbDelivery.setWidthFull();

        // Sin costo de envío (el colmado no cobra el delivery) ni teléfono (no se guardaba)
        deliveryLayout.add(direccionField, cbDelivery);

        final boolean[] esDeliveryState = {false};

        btnLocal.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnDelivery.addThemeVariants(ButtonVariant.LUMO_CONTRAST);

        Runnable seleccionarLocal = () -> {
            esDeliveryState[0] = false;
            deliveryLayout.setVisible(false);
            btnLocal.removeThemeVariants(ButtonVariant.LUMO_CONTRAST);
            btnLocal.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            btnDelivery.removeThemeVariants(ButtonVariant.LUMO_PRIMARY);
            btnDelivery.addThemeVariants(ButtonVariant.LUMO_CONTRAST);
           
        };

        Runnable seleccionarDelivery = () -> {
            esDeliveryState[0] = true;
            deliveryLayout.setVisible(true);
            btnDelivery.removeThemeVariants(ButtonVariant.LUMO_CONTRAST);
            btnDelivery.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            btnLocal.removeThemeVariants(ButtonVariant.LUMO_PRIMARY);
            btnLocal.addThemeVariants(ButtonVariant.LUMO_CONTRAST);
           
        };

        btnLocal.addClickListener(e -> seleccionarLocal.run());
        btnDelivery.addClickListener(e -> seleccionarDelivery.run());

        // Atajos Alt+L y Alt+D
        Shortcuts.addShortcutListener(this, seleccionarLocal::run, Key.KEY_L, KeyModifier.ALT);
        Shortcuts.addShortcutListener(this, seleccionarDelivery::run, Key.KEY_D, KeyModifier.ALT);

        tipoEntregaLayout.add(btnLocal, btnDelivery);

        Span totalFiadoLabel = new Span("Total a Fiar: RD$ " + MONEDA_FORMAT.format(subtotalProductos));
        totalFiadoLabel.getStyle()
                .set("font-size", "1.2rem")
                .set("font-weight", "bold")
                .set("color", "var(--lumo-error-text-color)");

        Button cancelBtn = new Button("Cancelar [Esc]", e -> close());
        processBtn = new Button("Confirmar Fiado [Enter]", VaadinIcon.CHECK.create());
        processBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);

        // Ficha de crédito del cliente elegido: debe, límite y cómo queda
        Div fichaCredito = new Div();
        fichaCredito.setWidthFull();
        fichaCredito.setVisible(false);
        fichaCredito.getStyle()
                .set("border", "1px solid var(--lumo-contrast-20pct)")
                .set("border-radius", "8px")
                .set("padding", "0.5rem 0.75rem")
                .set("box-sizing", "border-box")
                .set("font-size", "0.9rem");

        Runnable actualizarFicha = () -> {
            EstadoCredito estado = mostrarFichaCredito(fichaCredito, clientCombo.getValue(), subtotalProductos,
                    apoyo);
            sobreLimite = estado == EstadoCredito.SOBRE_LIMITE;
            processBtn.setText(sobreLimite ? "Autorizar y fiar [Enter]" : "Confirmar Fiado [Enter]");
            processBtn.setIcon(sobreLimite ? VaadinIcon.KEY.create() : VaadinIcon.CHECK.create());
            processBtn.setEnabled(estado != EstadoCredito.NO_SE_LE_FIA && !procesando);
        };
        actualizarFichaCredito = actualizarFicha;

        clientCombo.addValueChangeListener(e -> actualizarFicha.run());

        layout.add(filaCliente, fichaCredito, tipoEntregaLayout, deliveryLayout, totalFiadoLabel);
        add(layout);

        // Se usa addClickShortcut en lugar de listener manual de Enter para evitar capturar el Enter dentro de los ComboBoxes
        // Solo dentro de este diálogo: el Enter del diálogo de vacíos (que se abre encima) no debe confirmar aquí
        processBtn.addClickShortcut(Key.ENTER).listenOn(this);

        processBtn.addClickListener(e -> {
            if (procesando) {
                return;
            }
            Cliente clienteSeleccionado = clientCombo.getValue();
            boolean esDelivery = esDeliveryState[0];

            if (clienteSeleccionado == null) {
                Notification.show("Debe seleccionar un cliente de la libreta", 2500, Notification.Position.MIDDLE)
                        .addThemeVariants(NotificationVariant.LUMO_WARNING);
                clientCombo.focus();
                return;
            }

            if (esDelivery) {
                // Dirección: la escrita, el nombre del ticket o la del cliente.
                // Si no hay ninguna, se pide.
                boolean clienteSinDireccion = clienteSeleccionado.getDireccion() == null
                        || clienteSeleccionado.getDireccion().isBlank();
                if (ticket.direccionEntrega(direccionField.getValue()) == null && clienteSinDireccion) {
                    Notification.show("Escriba la dirección de entrega (o póngale nombre al ticket)",
                            2500, Notification.Position.MIDDLE)
                            .addThemeVariants(NotificationVariant.LUMO_WARNING);
                    direccionField.focus();
                    return;
                }
                if (cbDelivery.getValue() == null) {
                    Notification.show("Debe asignar un motorista para el pedido", 2500, Notification.Position.MIDDLE)
                            .addThemeVariants(NotificationVariant.LUMO_WARNING);
                    cbDelivery.focus();
                    return;
                }
            }

            Runnable confirmar = () -> {
                if (procesando || !isOpened()) {
                    return;
                }
                // Validado: desde aquí solo se factura una vez
                procesando = true;
                processBtn.setEnabled(false);

                // El diálogo sigue abierto: la vista lo cierra si la factura se guarda,
                // o llama a reintentar() si no (así no hay que buscar el cliente otra vez)
                if (onConfirmar != null) {
                    onConfirmar.ejecutar(
                            clienteSeleccionado,
                            esDelivery,
                            cbDelivery.getValue(),
                            // La escrita o el nombre del ticket; null → la del cliente
                            ticket.direccionEntrega(direccionField.getValue())
                    );
                } else {
                    close();
                }
            };

            if (sobreLimite) {
                // Se pasa del límite: primero el permiso o la clave de un supervisor
                BigDecimal debe = clienteSeleccionado.getBalance() != null
                        ? clienteSeleccionado.getBalance() : BigDecimal.ZERO;
                // Sin límite: todo lo que quedará debiendo necesita la autorización
                BigDecimal limiteCliente = clienteSeleccionado.getLimiteCredito();
                BigDecimal exceso = debe.add(subtotalProductos)
                        .subtract(limiteCliente != null ? limiteCliente : BigDecimal.ZERO);
                apoyo.autorizarSobreLimite(clienteSeleccionado, exceso, confirmar);
            } else {
                confirmar.run();
            }
        });

        getFooter().add(cancelBtn, processBtn);
      

        addOpenedChangeListener(e -> {
            if (e.isOpened()) {

                clientCombo.focus();
            }
        });
    }

    /**
     * Llena la ficha con lo que debe el cliente, su límite, lo disponible y
     * cómo queda con esta venta, y desde cuándo debe. La misma regla que
     * valida el servicio al guardar, pero visible antes de confirmar: si se
     * pasa del límite se puede fiar con autorización; deshabilitado o con
     * límite 0 no se le fía.
     */
    private EstadoCredito mostrarFichaCredito(Div ficha, Cliente cliente, BigDecimal totalVenta, Apoyo apoyo) {

        ficha.removeAll();
        if (cliente == null) {
            ficha.setVisible(false);
            return EstadoCredito.ALCANZA;
        }
        ficha.setVisible(true);

        BigDecimal debe = cliente.getBalance() != null ? cliente.getBalance() : BigDecimal.ZERO;
        BigDecimal limite = cliente.getLimiteCredito();
        BigDecimal quedara = debe.add(totalVenta);

        ficha.add(filaFicha("Debe ahora", "RD$ " + MONEDA_FORMAT.format(debe),
                debe.signum() > 0 ? "var(--lumo-error-text-color)" : null));
        if (debe.signum() > 0) {
            java.util.Date desde = apoyo.deudaDesde(cliente);
            if (desde != null) {
                java.time.LocalDate dia = desde.toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDate();
                long dias = java.time.temporal.ChronoUnit.DAYS.between(dia, java.time.LocalDate.now());
                ficha.add(filaFicha("Debe desde", textoAntiguedad(dia, java.time.LocalDate.now()),
                        dias > apoyo.diasDeudaVieja() ? "var(--lumo-error-text-color)" : null));
            }
        }
        ficha.add(filaFicha("Límite de crédito",
                limite != null ? "RD$ " + MONEDA_FORMAT.format(limite) : "Sin límite", null));
        if (limite != null) {
            BigDecimal disponible = limite.subtract(debe).max(BigDecimal.ZERO);
            ficha.add(filaFicha("Disponible", "RD$ " + MONEDA_FORMAT.format(disponible), null));
        }
        ficha.add(filaFicha("Quedará debiendo", "RD$ " + MONEDA_FORMAT.format(quedara), null));

        String problema = null;
        EstadoCredito estado = EstadoCredito.ALCANZA;
        if (Boolean.FALSE.equals(cliente.getHabilitado())) {
            problema = "⛔ Cliente deshabilitado: no se le puede fiar.";
            estado = EstadoCredito.NO_SE_LE_FIA;
        } else if (limite == null) {
            problema = "⚠ No tiene límite de crédito: para fiarle hace falta autorización de un supervisor.";
            estado = EstadoCredito.SOBRE_LIMITE;
        } else if (quedara.compareTo(limite) > 0) {
            if (limite.signum() == 0) {
                problema = "⛔ Este cliente no tiene crédito (límite RD$ 0.00).";
                estado = EstadoCredito.NO_SE_LE_FIA;
            } else {
                problema = "⚠ Se pasa del límite por RD$ " + MONEDA_FORMAT.format(quedara.subtract(limite))
                        + ". Para fiarle hace falta autorización de un supervisor.";
                estado = EstadoCredito.SOBRE_LIMITE;
            }
        }

        if (problema != null) {
            boolean bloqueado = estado == EstadoCredito.NO_SE_LE_FIA;
            Span aviso = new Span(problema);
            aviso.getStyle()
                    .set("display", "block")
                    .set("margin-top", "0.35rem")
                    .set("font-weight", "700")
                    .set("color", bloqueado ? "var(--lumo-error-text-color)" : "#9a6700");
            ficha.add(aviso);
            ficha.getStyle().set("background", bloqueado
                    ? "var(--lumo-error-color-10pct)" : "rgba(255, 193, 7, 0.15)");
            return estado;
        }

        ficha.getStyle().set("background", "var(--lumo-contrast-5pct)");
        return estado;
    }

    /** "08/12/2026 (hoy)", "07/12/2026 (ayer)", "23/10/2026 (hace 46 días)". */
    public static String textoAntiguedad(java.time.LocalDate desde, java.time.LocalDate hoy) {
        long dias = java.time.temporal.ChronoUnit.DAYS.between(desde, hoy);
        String fecha = desde.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        String cuanto = dias <= 0 ? "hoy" : dias == 1 ? "ayer" : "hace " + dias + " días";
        return fecha + " (" + cuanto + ")";
    }

    private static HorizontalLayout filaFicha(String etiqueta, String valor, String color) {
        Span lbl = new Span(etiqueta);
        lbl.getStyle().set("color", "var(--lumo-secondary-text-color)");
        Span val = new Span(valor);
        val.getStyle().set("font-weight", "600");
        if (color != null) {
            val.getStyle().set("color", color);
        }
        HorizontalLayout fila = new HorizontalLayout(lbl, val);
        fila.setWidthFull();
        fila.setPadding(false);
        fila.setSpacing(false);
        fila.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        return fila;
    }

    /** "JUAN PÉREZ (Juancito) — debe RD$ 1,250.00" */
    private static String etiquetaCliente(Cliente c) {
        StringBuilder sb = new StringBuilder(c.getNombre() != null ? c.getNombre() : "");
        if (c.getApodo() != null && !c.getApodo().isBlank()) {
            sb.append(" (").append(c.getApodo().trim()).append(")");
        }
        if (c.getBalance() != null && c.getBalance().signum() > 0) {
            sb.append(" — debe RD$ ").append(MONEDA_FORMAT.format(c.getBalance()));
        }
        return sb.toString();
    }

    /** Todas las palabras escritas deben aparecer en nombre, apodo, cédula o celular. */
    private boolean coincideCliente(Cliente c, String texto) {
        if (texto == null || texto.isBlank()) {
            return true;
        }
        String pajar = String.join(" ",
                c.getNombre() != null ? c.getNombre() : "",
                c.getApodo() != null ? c.getApodo() : "",
                c.getCedula() != null ? c.getCedula() : "",
                c.getCelular() != null ? c.getCelular() : "").toLowerCase();
        for (String palabra : texto.toLowerCase().trim().split("\\s+")) {
            if (!pajar.contains(palabra)) {
                return false;
            }
        }
        return true;
    }
}

