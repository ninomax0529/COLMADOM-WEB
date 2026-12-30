package com.maxsoft.application.view.venta.cajaChica;

import com.maxsoft.application.modelo.CajaTurno;
import com.maxsoft.application.servicio.interfaces.venta.CajaService;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.BigDecimalField;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.function.Consumer;

public class DialogoAperturaCaja extends Dialog {

    private final CajaService cajaService;
    private final Consumer<BigDecimal> onAperturaExitosa;

    /** Quien abre la caja (el usuario conectado). */
    private final String usuario;

    public DialogoAperturaCaja(CajaService cajaService, String usuario, Consumer<BigDecimal> onAperturaExitosa) {
        this.cajaService = cajaService;
        this.usuario = java.util.Objects.requireNonNull(usuario, "usuario");
        this.onAperturaExitosa = onAperturaExitosa;

        addClassName("dc-dialogo");
        com.maxsoft.application.modelo.Caja cajaTerminal = cajaService.cajaDeEstaTerminal().orElse(null);
        setHeaderTitle("Apertura de Caja" + (cajaTerminal != null ? " · " + cajaTerminal.getNombre() : ""));
        setWidth("480px");
        setMaxWidth("96vw");
        setCloseOnEsc(false);
        setCloseOnOutsideClick(false);

        com.vaadin.flow.component.html.Div banda = DialogoCajaEstilo.banda(VaadinIcon.KEY, "Fondo inicial",
                "Efectivo con el que arranca la gaveta hoy, "
                + java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")));

        montoInicialField.addClassName("dc-campo-grande");
        montoInicialField.setWidthFull();
        montoInicialField.setPlaceholder("0.00");

        // Con varias cajas se elige cuál abrir (solo las cerradas); con una sola, no se pregunta
        java.util.List<com.maxsoft.application.modelo.Caja> activas = cajaService.cajasActivas();
        if (activas.size() > 1) {
            java.util.Map<Integer, CajaTurno> abiertas = cajaService.turnosAbiertos().stream()
                    .filter(t -> t.getCaja() != null)
                    .collect(java.util.stream.Collectors.toMap(t -> t.getCaja().getCodigo(), t -> t, (a, b) -> a));
            java.util.List<com.maxsoft.application.modelo.Caja> cerradas = activas.stream()
                    .filter(c -> !abiertas.containsKey(c.getCodigo())).toList();

            cajaCombo = new com.vaadin.flow.component.combobox.ComboBox<>("Caja que va a abrir");
            cajaCombo.addClassName("dc-combo");
            cajaCombo.setWidthFull();
            cajaCombo.setItems(cerradas);
            cajaCombo.setItemLabelGenerator(com.maxsoft.application.modelo.Caja::getNombre);
            cajaCombo.setAllowCustomValue(false);
            cajaCombo.setRequiredIndicatorVisible(true);
            if (!abiertas.isEmpty()) {
                // Por qué no salen: ya están abiertas (para usarlas, "Cambiar caja")
                cajaCombo.setHelperText("Ya abiertas: " + abiertas.values().stream()
                        .map(t -> t.getCaja().getNombre()
                                + (t.getCajeroApertura() != null ? " (" + t.getCajeroApertura() + ")" : ""))
                        .collect(java.util.stream.Collectors.joining(", ")));
            }
            cerradas.stream()
                    .filter(c -> cajaTerminal != null && c.getCodigo().equals(cajaTerminal.getCodigo()))
                    .findFirst()
                    .or(() -> cerradas.stream().findFirst())
                    .ifPresent(cajaCombo::setValue);
            cajaCombo.addValueChangeListener(e -> {
                setHeaderTitle("Apertura de Caja" + (e.getValue() != null ? " · " + e.getValue().getNombre() : ""));
                sugerirFondo(cajaService, e.getValue() != null ? e.getValue().getCodigo() : null);
            });
            setHeaderTitle("Apertura de Caja" + (cajaCombo.getValue() != null ? " · " + cajaCombo.getValue().getNombre() : ""));
        }
        sugerirFondo(cajaService, cajaCombo != null
                ? (cajaCombo.getValue() != null ? cajaCombo.getValue().getCodigo() : null)
                : (cajaTerminal != null ? cajaTerminal.getCodigo() : null));
        montoInicialField.setPrefixComponent(new com.vaadin.flow.component.html.Span("RD$"));

        // Montos rápidos: un clic pone el fondo más usado
        com.vaadin.flow.component.html.Div rapidos = new com.vaadin.flow.component.html.Div();
        rapidos.addClassName("dc-rapidos");
        for (int valor : new int[]{500, 1000, 1500, 2000, 3000, 5000}) {
            Button b = new Button("RD$ " + String.format("%,d", valor), e -> {
                montoInicialField.setValue(new BigDecimal(valor + ".00"));
                montoInicialField.focus();
            });
            b.addClassName("dc-rapido");
            rapidos.add(b);
        }

        observacionField.setWidthFull();
        observacionField.setMaxLength(MAX_OBSERVACION);
        observacionField.setPlaceholder("Opcional, p. ej. fondo con monedas de más");
        observacionField.setClearButtonVisible(true);

        com.vaadin.flow.component.html.Div cuerpo = new com.vaadin.flow.component.html.Div(banda);
        if (cajaCombo != null) {
            cuerpo.add(cajaCombo);
        }
        cuerpo.add(montoInicialField, rapidos, observacionField);
        cuerpo.addClassName("dc-cuerpo");
        add(cuerpo);

        Button cancelBtn = new Button("Cancelar", e -> {
            getUI().ifPresent(ui -> ui.navigate("modulo/moduloPrincipal"));
            close();
        });
        cancelBtn.addClassName("dc-btn-secundario");

        Button processBtn = new Button("Abrir Caja [Enter]", VaadinIcon.KEY.create());
        processBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        processBtn.addClassName("dc-btn-abrir");
        processBtn.addClickShortcut(Key.ENTER);

        processBtn.addClickListener(e -> {
            // Verificar si ya existe una caja abierta antes de intentar procesar una nueva
            Optional<CajaTurno> cajaActiva = this.cajaService.obtenerCajaAbierta();
            if (cajaActiva.isPresent()) {
                Notification.show("Ya existe un turno de caja abierto", 3000, Notification.Position.MIDDLE)
                        .addThemeVariants(NotificationVariant.LUMO_WARNING);
                close();
                ejecutarTransicionYCallback(cajaActiva.get().getMontoApertura());
                return;
            }

            if (confirmando) {
                return; // ya hay una confirmación abierta (p. ej. Enter repetido)
            }
            if (cajaCombo != null && cajaCombo.getValue() == null) {
                error("Elija la caja", new IllegalArgumentException(cajaCombo.getListDataView().getItemCount() == 0
                        ? "Todas las cajas ya están abiertas: use «Cambiar caja» para cobrar en una de ellas."
                        : "Elija qué caja va a abrir."), cajaCombo::focus);
                return;
            }
            BigDecimal fondo;
            try {
                fondo = CajaService.validarFondoApertura(montoInicialField.getValue());
            } catch (IllegalArgumentException ex) {
                error("Revise el fondo inicial", ex, montoInicialField::focus);
                return;
            }
            confirmarApertura(fondo);
        });

        getFooter().add(cancelBtn, processBtn);

        addOpenedChangeListener(e -> {
            if (e.isOpened()) {
                // Validación al abrir el diálogo: si la caja ya está abierta, omite la apertura
                Optional<CajaTurno> cajaActiva = this.cajaService.obtenerCajaAbierta();
                if (cajaActiva.isPresent()) {
                    Notification.show("Caja detectada previamente abierta", 2500, Notification.Position.TOP_CENTER)
                            .addThemeVariants(NotificationVariant.LUMO_CONTRAST);
                    close();
                    ejecutarTransicionYCallback(cajaActiva.get().getMontoApertura());
                } else {
                    montoInicialField.focus();
                }
            }
        });
    }

    /** true mientras se muestra la pregunta "¿Está seguro?". */
    private boolean confirmando;

    private static final int MAX_OBSERVACION = 200;

    private final BigDecimalField montoInicialField = new BigDecimalField("Monto base / fondo de caja");

    /** Qué caja abrir (solo con varias cajas activas; si no, null). */
    private com.vaadin.flow.component.combobox.ComboBox<com.maxsoft.application.modelo.Caja> cajaCombo;

    /** Sugiere el último fondo de esa caja (sin historia, RD$ 1,500) y toma su fondo habitual. */
    private void sugerirFondo(CajaService cajaService, Integer codigoCaja) {
        java.util.List<BigDecimal> recientes = codigoCaja != null ? cajaService.fondosRecientes(codigoCaja)
                : java.util.List.of();
        this.fondoHabitual = CajaService.fondoHabitual(recientes);
        if (recientes.isEmpty()) {
            montoInicialField.setValue(new BigDecimal("1500.00"));
            montoInicialField.setHelperText(null);
        } else {
            montoInicialField.setValue(recientes.get(0).setScale(2, java.math.RoundingMode.HALF_UP));
            montoInicialField.setHelperText("Último fondo de esta caja: RD$ " + String.format("%,.2f", recientes.get(0)));
        }
    }

    /** Nota opcional del cajero sobre la apertura. */
    private final com.vaadin.flow.component.textfield.TextField observacionField =
            new com.vaadin.flow.component.textfield.TextField("Observación");

    /** El fondo de siempre en esta caja (mediana de los últimos turnos); null sin historia. */
    private BigDecimal fondoHabitual;

    /** Pregunta antes de abrir, mostrando el fondo con que arranca la gaveta. */
    private void confirmarApertura(BigDecimal fondo) {
        confirmando = true;

        com.vaadin.flow.component.html.Span lbl = new com.vaadin.flow.component.html.Span("Fondo inicial");
        com.vaadin.flow.component.html.Span val = new com.vaadin.flow.component.html.Span(
                "RD$ " + String.format("%,.2f", fondo));
        val.addClassName("dc-monto");
        com.vaadin.flow.component.html.Div linea = new com.vaadin.flow.component.html.Div(lbl, val);
        linea.addClassNames("dc-confirma-linea", "dc-dif-cuadre");
        com.vaadin.flow.component.html.Div resumen = new com.vaadin.flow.component.html.Div(linea);
        resumen.addClassName("dc-confirma-resumen");
        String observacion = observacionField.getValue() != null && !observacionField.getValue().isBlank()
                ? observacionField.getValue().trim() : null;
        if (observacion != null) {
            com.vaadin.flow.component.html.Div lineaObs = new com.vaadin.flow.component.html.Div(
                    new com.vaadin.flow.component.html.Span("Observación"),
                    new com.vaadin.flow.component.html.Span(observacion));
            lineaObs.addClassName("dc-confirma-linea");
            resumen.add(lineaObs);
        }
        com.vaadin.flow.component.html.Div cuerpo = new com.vaadin.flow.component.html.Div(resumen);
        cuerpo.addClassName("dc-confirma");

        // Un fondo muy por encima del de siempre suele ser un cero de más
        boolean inusual = CajaService.fondoInusual(fondo, fondoHabitual);
        if (inusual) {
            com.vaadin.flow.component.html.Span alerta = new com.vaadin.flow.component.html.Span(
                    "⚠ Este fondo es más de " + CajaService.VECES_FONDO_INUSUAL + " veces el de siempre en esta caja (RD$ "
                    + String.format("%,.2f", fondoHabitual) + "). Revise que no tenga un cero de más.");
            alerta.addClassName("dc-confirma-aviso");
            alerta.getStyle().set("color", "var(--lumo-error-text-color)").set("font-weight", "600");
            cuerpo.add(alerta);
        }
        com.vaadin.flow.component.html.Span aviso = new com.vaadin.flow.component.html.Span(
                "Cuente el efectivo de la gaveta: este monto será la base para el cuadre al cerrar.");
        aviso.addClassName("dc-confirma-aviso");
        cuerpo.add(aviso);

        com.vaadin.flow.component.confirmdialog.ConfirmDialog cd = new com.vaadin.flow.component.confirmdialog.ConfirmDialog();
        cd.addClassName("dc-dialogo");
        cd.setHeader("¿Está seguro de abrir la caja?");
        cd.setText(cuerpo);
        cd.setCancelable(true);
        cd.setCancelText("No, volver");
        cd.setConfirmText(inusual ? "Sí, el monto está bien" : "Sí, abrir la caja");
        cd.setConfirmButtonTheme(inusual ? "error primary" : "success primary");
        cd.addConfirmListener(ev -> {
            confirmando = false;
            abrir(fondo, observacion);
        });
        cd.addCancelListener(ev -> confirmando = false);
        cd.addRejectListener(ev -> confirmando = false);
        cd.open();
    }

    private void abrir(BigDecimal fondo, String observacion) {
        // Mientras se confirmaba, otra pantalla pudo abrir la caja (con caja elegida
        // en el selector lo revisa el servidor: "ya tiene un turno abierto")
        Optional<CajaTurno> cajaActiva = cajaCombo == null ? this.cajaService.obtenerCajaAbierta() : Optional.empty();
        if (cajaActiva.isPresent()) {
            Notification.show("Ya existe un turno de caja abierto", 3000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_WARNING);
            close();
            ejecutarTransicionYCallback(cajaActiva.get().getMontoApertura());
            return;
        }

        // El servicio abre el turno en la caja de esta computadora
        // Solo la observación que escribió el cajero (antes se guardaba siempre "Apertura con monto mayor")
        CajaTurno cajaTurno;
        try {
            cajaTurno = cajaCombo != null
                    ? this.cajaService.abrirCaja(cajaCombo.getValue().getCodigo(), fondo, usuario, observacion)
                    : this.cajaService.abrirCaja(fondo, usuario, observacion);
        } catch (RuntimeException ex) {
            error("No se pudo abrir la caja", ex, null);
            return;
        }

        Notification.show((cajaTurno.getCaja() != null ? cajaTurno.getCaja().getNombre() : "Caja")
                + " abierta correctamente con RD$ " + String.format("%,.2f", fondo),
                3000, Notification.Position.MIDDLE)
                .addThemeVariants(NotificationVariant.LUMO_SUCCESS);

        close();
        ejecutarTransicionYCallback(fondo);
    }

    /** Error en un diálogo (un aviso de pocos segundos se pierde); al cerrarlo corre {@code alCerrar}. */
    private static void error(String titulo, RuntimeException ex, Runnable alCerrar) {
        com.maxsoft.application.util.ClaseUtil.mostrarAvisoLineas(titulo, "La caja no se abrió.",
                java.util.List.of(ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName()),
                null, true, alCerrar);
    }

    /**
     * Aplica la animación CSS sobre la pantalla del POS (Vista Padred)
     * y luego dispara la devolución de llamada principal.
     */
    private void ejecutarTransicionYCallback(BigDecimal fondo) {
        // Se llama justo después de close(): el diálogo ya se separó de la UI y
        // getUI() viene vacío, por lo que el POS nunca se enteraba de la apertura
        // (había que refrescar). Se usa la UI de la petición actual.
        UI ui = getUI().orElse(UI.getCurrent());

        // 1. Avisar al POS primero (muestra la pantalla de venta): nada de lo
        //    visual de abajo debe poder impedirlo.
        if (this.onAperturaExitosa != null) {
            this.onAperturaExitosa.accept(fondo);
        }
        if (ui == null) {
            return;
        }

        // 2. Animación de entrada (opcional)
        try {
            ui.getChildren().findFirst().ifPresent(componenteRaiz -> {
                if (componenteRaiz instanceof com.vaadin.flow.component.HasStyle target) {
                    target.getStyle().set("opacity", "0");
                    target.getStyle().set("transform", "scale(0.96)");
                    target.getStyle().set("transition", "opacity 0.8s cubic-bezier(0.25, 1, 0.5, 1), transform 0.8s cubic-bezier(0.25, 1, 0.5, 1)");
                    ui.getPage().executeJs("setTimeout(() => { $0.style.opacity = '1'; $0.style.transform = 'scale(1)'; }, 80);",
                            componenteRaiz.getElement());
                }
            });
        } catch (Exception ex) {
            // La animación es solo estética
        }
    }
}