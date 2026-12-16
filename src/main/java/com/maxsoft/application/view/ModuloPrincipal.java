package com.maxsoft.application.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * Pantalla de inicio dentro del menú de módulos. Aquí llegan quien no tiene
 * permiso para una pantalla y quien sale del POS sin abrir caja. Antes era
 * un layout vacío y se veía la página en blanco.
 */
@PageTitle("Inicio")
@jakarta.annotation.security.PermitAll
@Route(value = "modulo/moduloPrincipal", layout = MainLayout.class)
public class ModuloPrincipal extends VerticalLayout {

    public ModuloPrincipal() {
        setSizeFull();
        setAlignItems(Alignment.CENTER);
        setJustifyContentMode(JustifyContentMode.CENTER);

        var icono = VaadinIcon.SHOP.create();
        icono.setSize("3.5rem");
        icono.getStyle().set("color", "var(--lumo-primary-color)");

        H2 titulo = new H2("Colmado");
        titulo.getStyle().set("margin", "0.5rem 0 0");

        Paragraph texto = new Paragraph("Elija un módulo en el menú de la izquierda, o vuelva al punto de venta.");
        texto.getStyle().set("color", "var(--lumo-secondary-text-color)").set("text-align", "center");

        Button pos = new Button("Ir al Punto de Venta", VaadinIcon.CART.create(),
                e -> getUI().ifPresent(ui -> ui.navigate("puntoDeVentav17")));
        pos.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_LARGE);

        add(icono, titulo, texto, pos);
    }
}
