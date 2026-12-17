package com.maxsoft.application.view.venta.cajaChica;

import com.maxsoft.application.modelo.Caja;
import com.maxsoft.application.modelo.CajaTurno;
import com.maxsoft.application.servicio.interfaces.venta.CajaService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Elige en qué caja cobra esta computadora. La elección la recuerda el
 * navegador: se pregunta una sola vez (o al cambiarla desde el POS).
 */
public class DialogoElegirCaja extends Dialog {

    private static final DateTimeFormatter F_HORA = DateTimeFormatter.ofPattern("h:mm a", Locale.of("es", "DO"));

    /**
     * @param obligatorio sin caja elegida no se puede vender: no se cierra con
     *                    Esc ni clic afuera, y "Salir" vuelve al inicio
     */
    public DialogoElegirCaja(CajaService cajaService, boolean obligatorio, Consumer<Caja> onElegida) {
        addClassName("dc-dialogo");
        setHeaderTitle("¿En qué caja cobra esta computadora?");
        setWidth("520px");
        setMaxWidth("96vw");
        setCloseOnEsc(!obligatorio);
        setCloseOnOutsideClick(!obligatorio);

        Div banda = DialogoCajaEstilo.banda(VaadinIcon.DESKTOP, "Caja de esta computadora",
                "Se recuerda en este navegador: no se vuelve a preguntar.");

        Integer actual = cajaService.cajaDeEstaTerminal().map(Caja::getCodigo).orElse(null);
        Map<Integer, CajaTurno> abiertos = cajaService.turnosAbiertos().stream()
                .filter(t -> t.getCaja() != null)
                .collect(Collectors.toMap(t -> t.getCaja().getCodigo(), t -> t, (a, b) -> a));

        Div lista = new Div();
        lista.getStyle().set("display", "flex").set("flex-direction", "column").set("gap", "var(--lumo-space-s)");
        List<Caja> cajas = cajaService.cajasActivas();
        for (Caja caja : cajas) {
            CajaTurno turno = abiertos.get(caja.getCodigo());
            Icon icono = (turno != null ? VaadinIcon.UNLOCK : VaadinIcon.LOCK).create();
            icono.getStyle().set("color", turno != null ? "var(--lumo-success-color)" : "var(--lumo-secondary-text-color)");

            Span nombre = new Span(caja.getNombre());
            nombre.getStyle().set("font-weight", "700").set("font-size", "var(--lumo-font-size-l)");
            Span estado = new Span(turno != null
                    ? "Abierta" + (turno.getCajeroApertura() != null ? " · " + turno.getCajeroApertura() : "")
                    + (turno.getFechaApertura() != null ? " · desde " + turno.getFechaApertura().format(F_HORA) : "")
                    : "Cerrada");
            estado.getStyle().set("font-size", "var(--lumo-font-size-s)").set("color", "var(--lumo-secondary-text-color)");
            Div textos = new Div(nombre, estado);
            textos.getStyle().set("display", "flex").set("flex-direction", "column").set("align-items", "flex-start")
                    .set("flex", "1");

            Button b = new Button();
            b.setIcon(icono);
            b.getElement().appendChild(textos.getElement());
            b.setWidthFull();
            b.getStyle().set("height", "auto").set("padding", "var(--lumo-space-s) var(--lumo-space-m)")
                    .set("justify-content", "flex-start");
            if (caja.getCodigo().equals(actual)) {
                b.addThemeVariants(com.vaadin.flow.component.button.ButtonVariant.LUMO_PRIMARY);
            }
            b.addClickListener(e -> {
                try {
                    cajaService.elegirCajaDeEstaTerminal(caja.getCodigo());
                } catch (IllegalArgumentException ex) {
                    Notification.show(ex.getMessage(), 4000, Notification.Position.MIDDLE)
                            .addThemeVariants(NotificationVariant.LUMO_ERROR);
                    return;
                }
                close();
                if (onElegida != null) {
                    onElegida.accept(caja);
                }
            });
            lista.add(b);
        }

        Div cuerpo = new Div(banda, lista);
        cuerpo.addClassName("dc-cuerpo");
        add(cuerpo);

        Button salir = new Button(obligatorio ? "Salir" : "Cancelar", e -> {
            com.vaadin.flow.component.UI ui = com.vaadin.flow.component.UI.getCurrent();
            close();
            if (obligatorio && ui != null) {
                ui.navigate("modulo/moduloPrincipal");
            }
        });
        salir.addClassName("dc-btn-secundario");
        getFooter().add(salir);
    }
}
