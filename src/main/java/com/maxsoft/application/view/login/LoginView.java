package com.maxsoft.application.view.login;

import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.login.LoginForm;
import com.vaadin.flow.component.login.LoginI18n;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import com.vaadin.flow.spring.security.AuthenticationContext;

/** Inicio de sesión: la única pantalla que se abre sin haber entrado. */
@Route(value = "login", autoLayout = false)
@PageTitle("Iniciar sesión · COLMADOM")
@AnonymousAllowed
public class LoginView extends VerticalLayout implements BeforeEnterObserver {

    private final LoginForm formulario = new LoginForm();
    private final AuthenticationContext authenticationContext;

    public LoginView(AuthenticationContext authenticationContext,
            com.maxsoft.application.seguridad.IntentosDeEntrada intentos) {
        this.authenticationContext = authenticationContext;

        setSizeFull();
        setAlignItems(Alignment.CENTER);
        setJustifyContentMode(JustifyContentMode.CENTER);
        getStyle().set("background", "var(--lumo-contrast-5pct)");

        H1 titulo = new H1("COLMADOM");
        titulo.getStyle().set("margin", "0").set("color", "var(--lumo-primary-text-color)");
        Span subtitulo = new Span("Punto de venta y gestión del colmado");
        subtitulo.getStyle().set("color", "var(--lumo-secondary-text-color)");

        formulario.setAction("login");
        formulario.setForgotPasswordButtonVisible(false);
        formulario.setI18n(textos(intentos));

        add(titulo, subtitulo, formulario);
    }

    private static LoginI18n textos(com.maxsoft.application.seguridad.IntentosDeEntrada intentos) {
        LoginI18n i18n = LoginI18n.createDefault();
        LoginI18n.Form form = i18n.getForm();
        form.setTitle("Iniciar sesión");
        form.setUsername("Usuario");
        form.setPassword("Clave");
        form.setSubmit("Entrar");
        LoginI18n.ErrorMessage error = i18n.getErrorMessage();
        error.setTitle("No se pudo entrar");
        error.setMessage("Usuario o clave incorrectos, o el usuario está deshabilitado. Después de "
                + intentos.maximoIntentos()
                + " intentos fallidos seguidos el usuario se bloquea "
                + intentos.minutosBloqueo() + " minutos.");
        error.setUsername("Indique el usuario");
        error.setPassword("Indique la clave");
        return i18n;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        // Ya conectado: directo al inicio
        if (authenticationContext.isAuthenticated()) {
            event.forwardTo("");
            return;
        }
        formulario.setError(event.getLocation().getQueryParameters().getParameters().containsKey("error"));
    }
}
