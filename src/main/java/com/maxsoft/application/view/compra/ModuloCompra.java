/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.maxsoft.application.view.compra;

import com.maxsoft.application.view.ModuloPrincipal;
import com.maxsoft.application.view.compra.orden.ConsultaOrdenesDeCompraView;
import com.maxsoft.application.view.compra.orden.OrdenDeCompraView;
import com.maxsoft.application.view.compra.proveedor.ProveedorView;
import com.maxsoft.application.view.compra.recepcion.ConsultaRecepcionMercanciaView;
import com.maxsoft.application.view.compra.recepcion.RecepcionMercanciaView;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Layout;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import org.vaadin.lineawesome.LineAwesomeIconUrl;

/**
 *
 * @author maximilianoalmonte
 */
@PageTitle("Compra")
@com.maxsoft.application.seguridad.RequierePermiso(modulos = com.maxsoft.application.enums.ModuloSistema.COMPRAS)
@jakarta.annotation.security.PermitAll
@Route("mdlOrden")
@Layout(value = "compra")
@Menu(order = 1, icon = LineAwesomeIconUrl.PENCIL_RULER_SOLID)

public class ModuloCompra extends AppLayout {

    public ModuloCompra(com.maxsoft.application.servicio.interfaces.compra.OrdenDeCompraService ordenes) {

        createHeader();
        createDrawer();
        avisarReposicionAutomatica(ordenes);
    }

    /**
     * Una vez por sesión y día: si la reposición nocturna generó órdenes que
     * siguen pendientes, se avisa al entrar a Compras para que las revisen.
     */
    private void avisarReposicionAutomatica(
            com.maxsoft.application.servicio.interfaces.compra.OrdenDeCompraService ordenes) {
        try {
            if (!com.maxsoft.application.seguridad.AccesoVista.tienePermiso(
                    com.maxsoft.application.enums.Permiso.COMPRA_ORDENES)) {
                return;
            }
            java.time.LocalDate hoy = java.time.LocalDate.now();
            com.vaadin.flow.server.VaadinSession sesion = com.vaadin.flow.server.VaadinSession.getCurrent();
            String clave = "aviso-reposicion-automatica-" + hoy;
            if (sesion == null || sesion.getAttribute(clave) != null) {
                return;
            }
            sesion.setAttribute(clave, Boolean.TRUE);
            java.util.List<String> numeros = ordenes.resumenEntre(hoy, hoy).stream()
                    .filter(o -> o.esAutomatica() && o.esPendiente())
                    .map(com.maxsoft.application.dto.OrdenCompraResumenDTO::numeroVisible)
                    .toList();
            if (numeros.isEmpty()) {
                return;
            }
            com.vaadin.flow.component.notification.Notification n = new com.vaadin.flow.component.notification.Notification();
            n.setPosition(com.vaadin.flow.component.notification.Notification.Position.TOP_END);
            n.setDuration(15000);
            n.addThemeVariants(com.vaadin.flow.component.notification.NotificationVariant.LUMO_PRIMARY);
            com.vaadin.flow.component.button.Button ver = new com.vaadin.flow.component.button.Button("Ver órdenes", e -> {
                n.close();
                getUI().ifPresent(ui -> ui.navigate(ConsultaOrdenesDeCompraView.class));
            });
            com.vaadin.flow.component.button.Button cerrar = new com.vaadin.flow.component.button.Button(
                    VaadinIcon.CLOSE_SMALL.create(), e -> n.close());
            ver.addThemeVariants(com.vaadin.flow.component.button.ButtonVariant.LUMO_TERTIARY_INLINE);
            cerrar.addThemeVariants(com.vaadin.flow.component.button.ButtonVariant.LUMO_TERTIARY_INLINE);
            Span texto = new Span((numeros.size() == 1 ? "La reposición automática generó la orden "
                    : "La reposición automática generó " + numeros.size() + " órdenes: ")
                    + String.join(", ", numeros) + ". Revísela" + (numeros.size() == 1 ? "" : "s")
                    + " antes de enviarla" + (numeros.size() == 1 ? "" : "s") + " al suplidor.");
            HorizontalLayout contenido = new HorizontalLayout(texto, ver, cerrar);
            contenido.setAlignItems(Alignment.CENTER);
            n.add(contenido);
            n.open();
        } catch (RuntimeException e) {
            // El aviso nunca debe impedir entrar al módulo
            org.slf4j.LoggerFactory.getLogger(ModuloCompra.class).warn("Aviso de reposición automática", e);
        }
    }

    private void createDrawer() {

//        RouterLink linkOrdenDeCompraView = createLink(VaadinIcon.DASHBOARD, "Orden Compra", OrdenDeCompraView.class);
        RouterLink linkOrdenDeConsultaCompraView = createLink(VaadinIcon.DASHBOARD, "Orden de Compra", ConsultaOrdenesDeCompraView.class);
        RouterLink linkProveedorView = createLink(VaadinIcon.DASHBOARD, "Proveedor", ProveedorView.class);
        RouterLink linkConsultaRecepcionMercanciaView = createLink(VaadinIcon.DASHBOARD, "Recepcion Mercancia", ConsultaRecepcionMercanciaView.class);

        RouterLink linkDevolucion = createLink(VaadinIcon.TRUCK, "Devolución a proveedor",
                com.maxsoft.application.view.compra.devolucion.ConsultaDevolucionProveedorView.class);

        RouterLink linkReposicion = createLink(VaadinIcon.CART, "Reposición",
                com.maxsoft.application.view.compra.orden.ReposicionView.class);

        RouterLink linkModulo = createLink(VaadinIcon.EXIT, "Salir", ModuloPrincipal.class);
        ////
//        // Layout vertical que contiene los enlaces del menú
        VerticalLayout menuLayout = new VerticalLayout(
                linkOrdenDeConsultaCompraView,
                linkReposicion,
                linkConsultaRecepcionMercanciaView,
                linkDevolucion,
                linkProveedorView,
                linkModulo);

        menuLayout.setPadding(false);
        menuLayout.setSpacing(false);
        menuLayout.setSizeFull();
        menuLayout.addClassName("nav-menu");

        addToDrawer(menuLayout);

    }

    // Método auxiliar para crear un RouterLink con icono y texto
    private RouterLink createLink(VaadinIcon icon, String text, Class<? extends Component> navigationTarget) {
        Icon linkIcon = icon.create();
        linkIcon.getStyle().set("marginRight", "10px");
        RouterLink link = new RouterLink();
        link.add(linkIcon, new Span(text));
        link.setRoute(navigationTarget);
        // Solo se ve si el rol del conectado puede abrir la vista
        link.setVisible(com.maxsoft.application.seguridad.AccesoVista.puedeAbrir(navigationTarget));
//        link.setHighlightCondition(HighlightCondition.sameLocation());
        return link;
    }

    private void createHeader() {

        // Botón para mostrar/ocultar el menú lateral
        Icon menuIcon = VaadinIcon.MENU.create();
        menuIcon.getStyle().set("cursor", "pointer");
        menuIcon.addClickListener(e -> toggleDrawer());

        // Título o logo de la aplicación
        H3 logo = new H3("Compra");
        logo.getStyle().set("margin", "1");

        // Espaciador flexible para empujar elementos a los extremos
        Span spacer = new Span();
        spacer.getStyle().set("flex", "1");

        // Icono de usuario (por ejemplo, para perfil o logout)

        // Layout horizontal que agrupa los componentes del header
        HorizontalLayout header = new HorizontalLayout(menuIcon, logo, spacer, new com.maxsoft.application.view.componente.BarraUsuario());
        header.setWidth("100%");
        header.setAlignItems(Alignment.CENTER);
        header.addClassName("header");

        addToNavbar(header);

    }

    private void toggleDrawer() {
        setDrawerOpened(!isDrawerOpened());
    }

}
