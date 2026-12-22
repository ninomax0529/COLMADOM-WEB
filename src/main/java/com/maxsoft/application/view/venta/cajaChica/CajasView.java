package com.maxsoft.application.view.venta.cajaChica;

import com.maxsoft.application.modelo.Caja;
import com.maxsoft.application.modelo.CajaTurno;
import com.maxsoft.application.servicio.interfaces.venta.CajaService;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Cajas (puntos de cobro): crear, renombrar, activar o desactivar, y elegir
 * la de esta computadora. Cada caja abre y cierra su propio turno.
 */
@PageTitle("Cajas")
@com.maxsoft.application.seguridad.RequierePermiso(com.maxsoft.application.enums.Permiso.VENTA_CAJAS)
@jakarta.annotation.security.PermitAll
@Route(value = "venta/cajas")
public class CajasView extends VerticalLayout {

    private static final DateTimeFormatter F_FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM h:mm a", Locale.of("es", "DO"));

    private final CajaService cajaService;
    private final Grid<Caja> grid = new Grid<>(Caja.class, false);
    private final Button btnRenombrar = new Button("Renombrar", VaadinIcon.EDIT.create());
    private final Button btnActivar = new Button("Desactivar", VaadinIcon.BAN.create());
    private final Button btnUsar = new Button("Usar en esta computadora", VaadinIcon.DESKTOP.create());

    private Map<Integer, CajaTurno> abiertos = Map.of();
    private Integer cajaTerminal;

    public CajasView(CajaService cajaService) {
        this.cajaService = cajaService;
        setSizeFull();

        H3 titulo = new H3("Cajas");
        titulo.getStyle().set("margin", "0");
        Paragraph ayuda = new Paragraph("Cada caja abre y cierra su propio turno, y el ticket dice de qué caja salió."
                + " Cada computadora elige su caja una vez (en el POS, tocando el estado de la caja).");
        ayuda.getStyle().set("color", "var(--lumo-secondary-text-color)").set("margin", "0");

        Button btnNueva = new Button("Nueva caja", VaadinIcon.PLUS.create(), e -> editar(new Caja()));
        btnNueva.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnRenombrar.addClickListener(e -> grid.asSingleSelect().getOptionalValue().ifPresent(this::editar));
        btnActivar.addClickListener(e -> grid.asSingleSelect().getOptionalValue().ifPresent(this::cambiarActiva));
        btnUsar.addClickListener(e -> grid.asSingleSelect().getOptionalValue().ifPresent(this::usarAqui));
        HorizontalLayout acciones = new HorizontalLayout(btnNueva, btnRenombrar, btnActivar, btnUsar);
        acciones.getStyle().set("flex-wrap", "wrap");

        grid.addColumn(Caja::getNombre).setHeader("Caja").setAutoWidth(true).setFlexGrow(1);
        grid.addComponentColumn(c -> etiqueta(Boolean.TRUE.equals(c.getActiva()) ? "Activa" : "Inactiva",
                Boolean.TRUE.equals(c.getActiva()) ? "success" : "contrast")).setHeader("Estado").setAutoWidth(true);
        grid.addColumn(c -> {
            CajaTurno t = abiertos.get(c.getCodigo());
            if (t == null) {
                return "Cerrada";
            }
            return "Abierta" + (t.getCajeroApertura() != null ? " · " + t.getCajeroApertura() : "")
                    + (t.getFechaApertura() != null ? " · desde " + t.getFechaApertura().format(F_FECHA_HORA)
                    + " (hace " + CajaService.tiempoAbierta(t.getFechaApertura(), java.time.LocalDateTime.now())
                    + ")" : "");
        }).setHeader("Turno").setAutoWidth(true).setFlexGrow(1);
        // La caja diaria que quedó abierta de otro día
        grid.addComponentColumn(c -> {
            CajaTurno t = abiertos.get(c.getCodigo());
            if (t == null) {
                return new Span();
            }
            if (!cajaService.estaVencido(t)) {
                return new Span("hasta " + cajaService.vencimiento(t).format(F_FECHA_HORA));
            }
            Span s = etiqueta("VENCIDA", "error primary");
            s.getElement().setAttribute("title", "Debió cerrarse antes del "
                    + cajaService.vencimiento(t).format(F_FECHA_HORA) + ". Solo se puede cerrar.");
            return s;
        }).setHeader("Vence").setAutoWidth(true);
        grid.addComponentColumn(c -> c.getCodigo().equals(cajaTerminal)
                ? etiqueta("Esta computadora", "primary") : new Span()).setHeader("").setAutoWidth(true);
        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES);
        grid.setSizeFull();
        grid.asSingleSelect().addValueChangeListener(e -> actualizarBotones());

        add(titulo, ayuda, acciones, grid);
        refrescar();
    }

    private static Span etiqueta(String texto, String tema) {
        Span s = new Span(texto);
        s.getElement().getThemeList().add("badge " + tema);
        return s;
    }

    private void refrescar() {
        Caja seleccionada = grid.asSingleSelect().getValue();
        abiertos = cajaService.turnosAbiertos().stream()
                .filter(t -> t.getCaja() != null)
                .collect(Collectors.toMap(t -> t.getCaja().getCodigo(), t -> t, (a, b) -> a));
        cajaTerminal = cajaService.cajaDeEstaTerminal().map(Caja::getCodigo).orElse(null);
        var cajas = cajaService.todasLasCajas();
        grid.setItems(cajas);
        if (seleccionada != null) {
            cajas.stream().filter(seleccionada::equals).findFirst().ifPresent(grid::select);
        }
        actualizarBotones();
    }

    private void actualizarBotones() {
        Caja c = grid.asSingleSelect().getValue();
        btnRenombrar.setEnabled(c != null);
        btnActivar.setEnabled(c != null);
        btnUsar.setEnabled(c != null && Boolean.TRUE.equals(c.getActiva()) && !c.getCodigo().equals(cajaTerminal));
        boolean activa = c == null || Boolean.TRUE.equals(c.getActiva());
        btnActivar.setText(activa ? "Desactivar" : "Activar");
        btnActivar.setIcon(activa ? VaadinIcon.BAN.create() : VaadinIcon.CHECK.create());
    }

    private void editar(Caja caja) {
        boolean nueva = caja.getCodigo() == null;
        Dialog d = new Dialog();
        d.setHeaderTitle(nueva ? "Nueva caja" : "Renombrar " + caja.getNombre());
        TextField nombre = new TextField("Nombre");
        nombre.setMaxLength(CajaService.MAX_NOMBRE_CAJA);
        nombre.setPlaceholder("CAJA 02");
        nombre.setWidthFull();
        nombre.setValue(caja.getNombre() != null ? caja.getNombre() : "");
        d.add(nombre);
        d.setWidth("380px");
        d.setMaxWidth("96vw");

        Button guardar = new Button("Guardar", VaadinIcon.CHECK.create(), e -> {
            caja.setNombre(nombre.getValue());
            if (guardar(caja)) {
                d.close();
            }
        });
        guardar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        guardar.addClickShortcut(Key.ENTER);
        d.getFooter().add(new Button("Cancelar", e -> {
            d.close();
            refrescar(); // descarta el nombre a medio cambiar
        }), guardar);
        d.open();
        nombre.focus();
    }

    private void cambiarActiva(Caja caja) {
        caja.setActiva(!Boolean.TRUE.equals(caja.getActiva()));
        if (!guardar(caja)) {
            caja.setActiva(!caja.getActiva());
        }
    }

    private boolean guardar(Caja caja) {
        try {
            Caja guardada = cajaService.guardarCaja(caja);
            Notification.show(guardada.getNombre() + " guardada", 2500, Notification.Position.BOTTOM_END)
                    .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            refrescar();
            return true;
        } catch (IllegalArgumentException | IllegalStateException ex) {
            Notification.show(ex.getMessage(), 4000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
            return false;
        }
    }

    private void usarAqui(Caja caja) {
        try {
            cajaService.elegirCajaDeEstaTerminal(caja.getCodigo());
            Notification.show("Esta computadora ahora cobra en " + caja.getNombre(), 3000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            refrescar();
        } catch (IllegalArgumentException ex) {
            Notification.show(ex.getMessage(), 4000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
        }
    }
}
