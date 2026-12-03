package com.maxsoft.application.view.login;

import com.maxsoft.application.seguridad.ClaveCodificador;
import com.maxsoft.application.seguridad.SesionUsuario;
import com.maxsoft.application.servicio.interfaces.seguridad.ClaveService;
import com.maxsoft.application.util.ClaseUtil;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;

/**
 * El usuario conectado cambia su clave. Si tiene que cambiarla (clave
 * inicial o restablecida) no puede ir a ninguna otra pantalla hasta hacerlo.
 */
@Route(value = "cambiar-clave", autoLayout = false)
@PageTitle("Cambiar mi clave · COLMADOM")
@PermitAll
public class CambiarClaveView extends VerticalLayout implements BeforeEnterObserver {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(CambiarClaveView.class);

    private final ClaveService claveService;
    private final SesionUsuario sesion;

    private final Span aviso = new Span();
    private final Button btnCancelar = new Button("Cancelar", e -> UI.getCurrent().navigate(""));

    public CambiarClaveView(ClaveService claveService, SesionUsuario sesion) {
        this.claveService = claveService;
        this.sesion = sesion;

        setSizeFull();
        setAlignItems(Alignment.CENTER);
        setJustifyContentMode(JustifyContentMode.CENTER);
        getStyle().set("background", "var(--lumo-contrast-5pct)");

        H2 titulo = new H2("Cambiar mi clave");
        titulo.getStyle().set("margin", "0");
        Span quien = new Span("Usuario: " + sesion.login().orElse(""));
        quien.getStyle().set("color", "var(--lumo-secondary-text-color)");

        aviso.getStyle().set("color", "var(--lumo-error-text-color)").set("font-weight", "600")
                .set("text-align", "center");

        PasswordField actual = new PasswordField("Clave actual");
        PasswordField nueva = new PasswordField("Clave nueva");
        nueva.setHelperText("Al menos " + ClaveCodificador.LARGO_MINIMO + " caracteres, distinta de la actual");
        PasswordField confirmacion = new PasswordField("Repita la clave nueva");
        for (PasswordField f : new PasswordField[]{actual, nueva, confirmacion}) {
            f.setWidthFull();
        }

        Button btnGuardar = new Button("Guardar clave", VaadinIcon.KEY.create(), e -> {
            try {
                claveService.cambiarClave(sesion.login().orElse(null), actual.getValue(), nueva.getValue(),
                        confirmacion.getValue());
                ClaseUtil.mostrarNotificacion("Clave cambiada.", NotificationVariant.LUMO_SUCCESS);
                UI.getCurrent().navigate("");
            } catch (IllegalArgumentException | IllegalStateException ex) {
                ClaseUtil.mostrarNotificacion(ex.getMessage(), NotificationVariant.LUMO_WARNING);
            } catch (Exception ex) {
                log.error("Error cambiando la clave", ex);
                ClaseUtil.mostrarNotificacion("No se pudo cambiar la clave.", NotificationVariant.LUMO_ERROR);
            }
        });
        btnGuardar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnGuardar.addClickShortcut(Key.ENTER);

        Button btnSalir = new Button("Cerrar sesión", VaadinIcon.SIGN_OUT.create(), e -> sesion.cerrarSesion());
        btnSalir.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        HorizontalLayout botones = new HorizontalLayout(btnSalir, btnCancelar, btnGuardar);
        botones.setWidthFull();
        botones.setJustifyContentMode(JustifyContentMode.END);

        VerticalLayout tarjeta = new VerticalLayout(titulo, quien, aviso, actual, nueva, confirmacion, botones);
        tarjeta.setWidth("380px");
        tarjeta.setMaxWidth("95vw");
        tarjeta.getStyle().set("background", "var(--lumo-base-color)")
                .set("border-radius", "var(--lumo-border-radius-l)")
                .set("box-shadow", "var(--lumo-box-shadow-m)")
                .set("padding", "var(--lumo-space-l)");
        add(new Div(tarjeta));

        actual.focus();
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        boolean obligado = claveService.debeCambiarClave(sesion.login().orElse(null));
        aviso.setText(obligado ? "Debe poner una clave nueva antes de continuar." : "");
        aviso.setVisible(obligado);
        btnCancelar.setVisible(!obligado);
    }
}
