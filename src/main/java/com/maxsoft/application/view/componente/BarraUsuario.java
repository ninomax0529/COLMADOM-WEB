package com.maxsoft.application.view.componente;

import com.maxsoft.application.seguridad.SesionUsuario;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.server.VaadinService;

/** Usuario conectado y botón para cerrar sesión, en la barra superior de cada módulo. */
public class BarraUsuario extends HorizontalLayout {

    public BarraUsuario() {
        // Los layouts se crean sin Spring en el constructor: se busca el bean aquí
        SesionUsuario sesion = VaadinService.getCurrent().getInstantiator().getOrCreate(SesionUsuario.class);

        setAlignItems(Alignment.CENTER);
        setSpacing(false);
        getStyle().set("gap", "var(--lumo-space-s)").set("padding-right", "var(--lumo-space-s)");

        Icon icono = VaadinIcon.USER.create();
        icono.setSize("var(--lumo-icon-size-s)");
        String nombre;
        try {
            nombre = sesion.nombre();
        } catch (IllegalStateException ex) {
            nombre = "";
        }
        Span lblNombre = new Span(nombre);
        lblNombre.getStyle().set("font-weight", "600");

        Button salir = new Button("Cerrar sesión", VaadinIcon.SIGN_OUT.create(), e -> sesion.cerrarSesion());
        salir.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
        salir.setTooltipText("Salir del sistema y volver a la pantalla de inicio de sesión");

        Button clave = new Button(VaadinIcon.KEY.create(), e -> getUI().ifPresent(ui -> ui.navigate(
                com.maxsoft.application.view.login.CambiarClaveView.class)));
        clave.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ICON);
        clave.setTooltipText("Cambiar mi clave");
        clave.setAriaLabel("Cambiar mi clave");

        add(icono, lblNombre, clave, salir);
    }
}
