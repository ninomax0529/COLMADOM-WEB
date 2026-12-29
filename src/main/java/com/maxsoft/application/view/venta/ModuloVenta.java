/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.maxsoft.application.view.venta;

import com.maxsoft.application.view.ModuloPrincipal;
import com.maxsoft.application.view.venta.cliente.ClienteView;
import com.maxsoft.application.view.cxc.factura.FacturaDeVentaView;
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

@PageTitle("Venta")
@com.maxsoft.application.seguridad.RequierePermiso(modulos = {com.maxsoft.application.enums.ModuloSistema.VENTA, com.maxsoft.application.enums.ModuloSistema.CLIENTES})
@jakarta.annotation.security.PermitAll
@Route("mdlVenta")
@Layout(value = "venta")
@Menu(order = 2, icon = LineAwesomeIconUrl.PENCIL_RULER_SOLID)
public class ModuloVenta extends AppLayout {

    public ModuloVenta(com.maxsoft.application.servicio.interfaces.venta.CajaService cajaService) {
        createHeader();
        createDrawer();
        // Al entrar a Ventas: ¿quedó alguna caja abierta de otro día?
        com.maxsoft.application.view.venta.cajaChica.AvisoCajasVencidas.mostrarSiHay(cajaService);
    }

    private void createDrawer() {

        RouterLink linkCliente = createLink(VaadinIcon.DASHBOARD, "Cliente", ClienteView.class);
        RouterLink linkFacturaVenta = createLink(VaadinIcon.FILE_TABLE, "Factura Venta", FacturaDeVentaView.class);
        RouterLink linkCajaDiaria = createLink(VaadinIcon.MONEY, "Caja Diaria",
                com.maxsoft.application.view.venta.cajaChica.CajaDiariaView.class);
        RouterLink linkDevoluciones = createLink(VaadinIcon.ARROW_BACKWARD, "Devoluciones",
                com.maxsoft.application.view.venta.devolucion.ConsultaDevolucionVentaView.class);
        RouterLink linkCajas = createLink(VaadinIcon.DESKTOP, "Cajas",
                com.maxsoft.application.view.venta.cajaChica.CajasView.class);

        RouterLink linkModulo = createLink(VaadinIcon.EXIT, "Salir", ModuloPrincipal.class);
////
//        // Layout vertical que contiene los enlaces del menú
        VerticalLayout menuLayout = new VerticalLayout(
                linkCliente,
                linkFacturaVenta,
                linkDevoluciones,
                linkCajaDiaria,
                linkCajas,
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
        H3 logo = new H3("Venta");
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
