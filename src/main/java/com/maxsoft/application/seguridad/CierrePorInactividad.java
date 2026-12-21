package com.maxsoft.application.seguridad;

import com.maxsoft.application.enums.Parametro;
import com.maxsoft.application.servicio.interfaces.configuracion.ConfiguracionService;
import com.maxsoft.application.view.venta.puntoVenta.PuntoDeVentaView17;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import org.springframework.stereotype.Component;

/**
 * Cierra la sesión tras los minutos sin usar la pantalla de Configuración →
 * Seguridad (por defecto 15; 0 = nunca). Se lee al abrir cada página, así que
 * un cambio vale para las páginas que se abran después. En el POS no se
 * cierra: tiene ventas abiertas en memoria que se perderían.
 */
@Component
public class CierrePorInactividad implements VaadinServiceInitListener {

    private final SesionUsuario sesion;
    private final ConfiguracionService parametros;

    public CierrePorInactividad(SesionUsuario sesion, ConfiguracionService parametros) {
        this.sesion = sesion;
        this.parametros = parametros;
    }

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.getSource().addUIInitListener(e -> {
            int minutos = parametros.entero(Parametro.SEGURIDAD_MINUTOS_INACTIVIDAD);
            if (minutos <= 0) {
                return; // 0 = desactivado
            }
            VigilanteInactividad vigilante = new VigilanteInactividad(sesion, minutos);
            e.getUI().add(vigilante);
            e.getUI().addAfterNavigationListener(nav -> {
                boolean enPos = nav.getActiveChain().stream().anyMatch(c -> c instanceof PuntoDeVentaView17);
                vigilante.activar(sesion.login().isPresent() && !enPos);
            });
        });
    }
}
