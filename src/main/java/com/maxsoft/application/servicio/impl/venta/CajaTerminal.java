package com.maxsoft.application.servicio.impl.venta;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.server.VaadinRequest;
import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.server.WrappedSession;
import jakarta.servlet.http.Cookie;
import org.springframework.stereotype.Component;

/**
 * La caja de esta computadora. Se recuerda en una cookie del navegador (dura
 * años y sobrevive al cerrar sesión) y se copia a la sesión para leerla rápido.
 * Fuera de una petición del navegador (procesos automáticos) no hay caja.
 */
@Component
public class CajaTerminal {

    /** Nombre de la cookie con el código de la caja. */
    public static final String COOKIE = "colmadom_caja";

    private static final String ATRIBUTO = "colmadom.caja";
    private static final int DIEZ_ANIOS = 10 * 365 * 24 * 60 * 60;

    /** Código de la caja de esta computadora, o null si todavía no se eligió. */
    public Integer codigo() {
        WrappedSession sesion = sesion();
        if (sesion != null && sesion.getAttribute(ATRIBUTO) instanceof Integer guardado) {
            return guardado;
        }
        VaadinRequest peticion = VaadinService.getCurrentRequest();
        if (peticion == null || peticion.getCookies() == null) {
            return null;
        }
        for (Cookie c : peticion.getCookies()) {
            if (COOKIE.equals(c.getName())) {
                try {
                    Integer codigo = Integer.valueOf(c.getValue().trim());
                    if (sesion != null) {
                        sesion.setAttribute(ATRIBUTO, codigo);
                    }
                    return codigo;
                } catch (NumberFormatException ex) {
                    return null;
                }
            }
        }
        return null;
    }

    /** Esta computadora cobra en esa caja desde ahora. */
    public void fijar(Integer codigo) {
        WrappedSession sesion = sesion();
        if (sesion != null) {
            sesion.setAttribute(ATRIBUTO, codigo);
        }
        UI ui = UI.getCurrent();
        if (ui != null) {
            String valor = codigo == null
                    ? COOKIE + "=; path=/; max-age=0; SameSite=Lax"
                    : COOKIE + "=" + codigo + "; path=/; max-age=" + DIEZ_ANIOS + "; SameSite=Lax";
            ui.getPage().executeJs("document.cookie = $0;", valor);
        }
    }

    private static WrappedSession sesion() {
        VaadinSession vs = VaadinSession.getCurrent();
        return vs != null ? vs.getSession() : null;
    }
}
