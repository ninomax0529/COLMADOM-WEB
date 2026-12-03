package com.maxsoft.application.seguridad;

import com.maxsoft.application.servicio.interfaces.seguridad.ClaveService;
import com.maxsoft.application.view.login.CambiarClaveView;
import com.maxsoft.application.view.login.LoginView;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import org.springframework.stereotype.Component;

/**
 * Mientras el usuario conectado tenga que cambiar su clave, cualquier
 * pantalla lo lleva a "Cambiar mi clave".
 */
@Component
public class ForzarCambioDeClave implements VaadinServiceInitListener {

    private final SesionUsuario sesion;
    private final ClaveService claveService;

    public ForzarCambioDeClave(SesionUsuario sesion, ClaveService claveService) {
        this.sesion = sesion;
        this.claveService = claveService;
    }

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.getSource().addUIInitListener(ui -> ui.getUI().addBeforeEnterListener(e -> {
            Class<?> destino = e.getNavigationTarget();
            if (destino == CambiarClaveView.class || destino == LoginView.class) {
                return;
            }
            sesion.login().filter(claveService::debeCambiarClave)
                    .ifPresent(login -> e.rerouteTo(CambiarClaveView.class));
        }));
    }
}
