package com.maxsoft.application.view.componente.pos;

import com.maxsoft.application.enums.Permiso;
import com.maxsoft.application.modelo.Cliente;
import com.maxsoft.application.seguridad.AccesoVista;
import com.maxsoft.application.servicio.interfaces.venta.ClienteService;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import java.util.function.Consumer;

/**
 * Alta rápida de un cliente desde el fiado del POS: nombre, apodo, celular y
 * dirección. El límite de crédito solo aparece si el conectado puede editar
 * clientes; si no, el cliente nace con el límite inicial de Configuración.
 */
public class DialogoClienteRapido extends Dialog {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(DialogoClienteRapido.class);

    private boolean guardando = false;

    public DialogoClienteRapido(ClienteService clienteService, String usuario, Consumer<Cliente> alCrear) {
        addClassName("pos-dialogo");
        setHeaderTitle("Nuevo cliente");
        setWidth("min(540px, 95vw)");
        setCloseOnEsc(true);
        setCloseOnOutsideClick(false);

        TextField nombre = new TextField("Nombre y apellido");
        nombre.setRequiredIndicatorVisible(true);
        nombre.setMaxLength(150);
        TextField apodo = new TextField("Apodo");
        apodo.setMaxLength(45);
        TextField celular = new TextField("Celular");
        celular.setMaxLength(15);
        celular.setPlaceholder("809-000-0000");
        TextField direccion = new TextField("Dirección");
        direccion.setMaxLength(200);
        BigDecimalField limite = new BigDecimalField("Límite de crédito (RD$)");
        java.math.BigDecimal inicial = clienteService.limiteInicial();
        limite.setValue(inicial);
        limite.setPlaceholder("RD$ " + String.format("%,.2f", inicial));
        limite.setHelperText("Vacío: el inicial (RD$ " + String.format("%,.2f", inicial) + "). 0: no se le fía.");

        boolean puedePonerLimite = AccesoVista.tienePermiso(Permiso.CLIENTE_EDITAR);
        limite.setVisible(puedePonerLimite);

        // El valor llega al servidor mientras se escribe (Enter llegaba antes que el texto)
        for (TextField t : new TextField[]{nombre, apodo, celular, direccion}) {
            t.setValueChangeMode(ValueChangeMode.EAGER);
        }
        limite.setValueChangeMode(ValueChangeMode.EAGER);

        FormLayout form = new FormLayout(nombre, apodo, celular, direccion, limite);
        form.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1), new FormLayout.ResponsiveStep("340px", 2));
        form.setColspan(nombre, 2);
        form.setColspan(direccion, 2);
        add(form);

        if (!puedePonerLimite) {
            com.vaadin.flow.component.html.Span nota = new com.vaadin.flow.component.html.Span(
                    "Queda con el límite inicial de RD$ " + String.format("%,.2f", inicial)
                    + ": un supervisor lo puede cambiar en Clientes.");
            nota.getStyle().set("font-size", "0.85rem").set("color", "var(--lumo-secondary-text-color)");
            add(nota);
        }

        Button cancelar = new Button("Cancelar [Esc]", e -> close());
        Button guardar = new Button("Crear [Enter]", VaadinIcon.USER_CHECK.create());
        guardar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        guardar.addClickShortcut(Key.ENTER).listenOn(this);
        guardar.addClickListener(e -> {
            if (guardando) {
                return;
            }
            if (nombre.getValue() == null || nombre.getValue().isBlank()) {
                nombre.setInvalid(true);
                nombre.setErrorMessage("Escriba el nombre");
                nombre.focus();
                return;
            }
            guardando = true;
            try {
                Cliente nuevo = clienteService.crearRapido(nombre.getValue(), apodo.getValue(),
                        celular.getValue(), direccion.getValue(),
                        puedePonerLimite ? limite.getValue() : null, usuario);
                Notification.show("Cliente " + nuevo.getNombre() + " creado.", 2500, Notification.Position.MIDDLE)
                        .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                close();
                alCrear.accept(nuevo);
            } catch (IllegalArgumentException | IllegalStateException
                    | org.springframework.security.access.AccessDeniedException ex) {
                guardando = false;
                Notification.show(ex.getMessage(), 4000, Notification.Position.MIDDLE)
                        .addThemeVariants(NotificationVariant.LUMO_WARNING);
                nombre.focus();
            } catch (RuntimeException ex) {
                guardando = false;
                log.error("No se pudo crear el cliente", ex);
                Notification.show("No se pudo crear el cliente.", 4000, Notification.Position.MIDDLE)
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });
        getFooter().add(cancelar, guardar);

        addOpenedChangeListener(e -> {
            if (e.isOpened()) {
                nombre.focus();
            }
        });
    }
}
