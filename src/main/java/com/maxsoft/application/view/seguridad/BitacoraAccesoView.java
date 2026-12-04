package com.maxsoft.application.view.seguridad;

import com.maxsoft.application.enums.Permiso;
import com.maxsoft.application.seguridad.RequierePermiso;
import com.maxsoft.application.servicio.interfaces.seguridad.BitacoraAccesoService;
import com.maxsoft.application.view.componente.EstiloConsulta;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;
import org.vaadin.lineawesome.LineAwesomeIconUrl;

/**
 * Bitácora de acceso como pantalla propia, para quien tenga el permiso (por
 * defecto el Administrador y el Auditor). Solo consulta.
 */
@PageTitle("Bitácora de acceso")
@Route("modulo/bitacora")
@Menu(order = 21, title = "Bitácora de acceso", icon = LineAwesomeIconUrl.HISTORY_SOLID)
@RequierePermiso(Permiso.SEGURIDAD_BITACORA)
@PermitAll
public class BitacoraAccesoView extends VerticalLayout {

    public BitacoraAccesoView(BitacoraAccesoService bitacora) {
        setSizeFull();
        EstiloConsulta.aplicarVista(this, null);
        H2 titulo = new H2("Bitácora de acceso");
        titulo.addClassName("fv-titulo");
        BitacoraAccesoPanel panel = new BitacoraAccesoPanel(bitacora);
        add(titulo, panel);
        setFlexGrow(1, panel);
    }
}
