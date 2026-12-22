
package com.maxsoft.application.view;

import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.html.Footer;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Header;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.SvgIcon;
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.Layout;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.menu.MenuConfiguration;
import com.vaadin.flow.server.menu.MenuEntry;
import com.vaadin.flow.theme.lumo.LumoUtility;
import java.util.List;

/**
 * The main view is a top-level placeholder for other views.
 */
@Route("/")
@Layout(value = "modulo")
@jakarta.annotation.security.PermitAll
public class MainLayout extends AppLayout {

    private H3 viewTitle;

    public MainLayout(com.maxsoft.application.servicio.interfaces.venta.CajaService cajaService) {

        setPrimarySection(Section.DRAWER);
        addDrawerContent();
        addHeaderContent();
        // Al entrar: ¿quedó alguna caja abierta de otro día?
        com.maxsoft.application.view.venta.cajaChica.AvisoCajasVencidas.mostrarSiHay(cajaService);
      
      
        
    }

    private void addHeaderContent() {
        DrawerToggle toggle = new DrawerToggle();
        toggle.setAriaLabel("Menu toggle");
        
                

        viewTitle = new H3();
        viewTitle.addClassNames(LumoUtility.FontSize.LARGE, LumoUtility.Margin.NONE);

        Span espacio = new Span();
        espacio.getStyle().set("flex", "1");
        addToNavbar(true, toggle, viewTitle, espacio, new com.maxsoft.application.view.componente.BarraUsuario());
    }

    private void addDrawerContent() {
        Span appName = new Span("Modulos");
        appName.addClassNames(LumoUtility.FontWeight.SEMIBOLD, LumoUtility.FontSize.LARGE);
        Header header = new Header(appName);
        header.setClassName("custom-footer");
        
//        header.addClassName("procesada");

        Scroller scroller = new Scroller(createNavigation());

        addToDrawer(header, scroller, createFooter());
    }

    private SideNav createNavigation() {
        SideNav nav = new SideNav();

        // Solo los módulos que el conectado puede abrir según sus permisos
        List<MenuEntry> menuEntries = MenuConfiguration.getMenuEntries().stream()
                .filter(entry -> com.maxsoft.application.seguridad.AccesoVista.puedeAbrir(entry.menuClass()))
                .toList();
        menuEntries.forEach(entry -> {
            if (entry.icon() != null) {
                nav.addItem(new SideNavItem(entry.title(), entry.path(), new SvgIcon(entry.icon())));
            } else {
                nav.addItem(new SideNavItem(entry.title(), entry.path()));
            }
        });
        
//        nav.getStyle().set("background-color", "#000000"); // Tonos suaves de azul

        return nav;
    }

    private Footer createFooter() {
        Footer layout = new Footer();

        return layout;
    }

    @Override
    protected void afterNavigation() {
        super.afterNavigation();
        viewTitle.setText(getCurrentPageTitle());
    }

    private String getCurrentPageTitle() {
        return MenuConfiguration.getPageHeader(getContent()).orElse("");
    }
}
