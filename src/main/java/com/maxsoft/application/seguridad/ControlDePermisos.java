package com.maxsoft.application.seguridad;

import com.maxsoft.application.view.ModuloPrincipal;
import com.maxsoft.application.view.login.CambiarClaveView;
import com.maxsoft.application.view.login.LoginView;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import org.springframework.stereotype.Component;

/**
 * Al navegar, revisa {@code @RequierePermiso} de la pantalla y de sus
 * layouts. Sin permiso, lleva a la pantalla principal y avisa. Así un cambio
 * del administrador aplica en el siguiente clic, sin volver a entrar.
 */
@Component
public class ControlDePermisos implements VaadinServiceInitListener {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(ControlDePermisos.class);

    private final UsuarioActual usuarioActual;

    public ControlDePermisos(UsuarioActual usuarioActual) {
        this.usuarioActual = usuarioActual;
    }

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.getSource().addUIInitListener(ui -> ui.getUI().addBeforeEnterListener(this::revisar));
    }

    private void revisar(BeforeEnterEvent e) {
        Class<?> destino = e.getNavigationTarget();
        if (destino == LoginView.class || destino == CambiarClaveView.class || destino == ModuloPrincipal.class
                || usuarioActual.login().isEmpty()) {
            return; // sin sesión: lo maneja Spring Security
        }
        boolean puede = AccesoVista.puedeAbrir(destino, usuarioActual)
                && e.getLayouts().stream().allMatch(l -> AccesoVista.puedeAbrir(l, usuarioActual));
        if (!puede) {
            log.warn("{} sin permiso para abrir {}.", usuarioActual.login().orElse("?"), destino.getSimpleName());
            e.forwardTo(ModuloPrincipal.class);
            Notification.show("No tiene permiso para abrir esa pantalla.", 4000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.LUMO_WARNING);
        }
    }
}
