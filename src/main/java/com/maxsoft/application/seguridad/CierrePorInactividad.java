package com.maxsoft.application.seguridad;

import com.maxsoft.application.view.venta.puntoVenta.PuntoDeVentaView17;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Cierra la sesión tras {@code colmadom.seguridad.inactividad-minutos} sin
 * usar la pantalla (por defecto 15). En el POS no: tiene ventas abiertas en
 * memoria que se perderían.
 */
@Component
public class CierrePorInactividad implements VaadinServiceInitListener {

    private final SesionUsuario sesion;
    private final int minutos;

    public CierrePorInactividad(SesionUsuario sesion,
            @Value("${colmadom.seguridad.inactividad-minutos:15}") int minutos) {
        this.sesion = sesion;
        this.minutos = minutos;
    }

    @Override
    public void serviceInit(ServiceInitEvent event) {
        if (minutos <= 0) {
            return; // 0 = desactivado
        }
        event.getSource().addUIInitListener(e -> {
            VigilanteInactividad vigilante = new VigilanteInactividad(sesion, minutos);
            e.getUI().add(vigilante);
            e.getUI().addAfterNavigationListener(nav -> {
                boolean enPos = nav.getActiveChain().stream().anyMatch(c -> c instanceof PuntoDeVentaView17);
                vigilante.activar(sesion.login().isPresent() && !enPos);
            });
        });
    }
}
