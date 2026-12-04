/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.maxsoft.application.view.venta.cliente;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;
import org.springframework.beans.factory.annotation.Autowired;

import com.maxsoft.application.modelo.Cliente;
import com.maxsoft.application.servicio.interfaces.venta.ClienteService;
import com.maxsoft.application.util.NavigationContext;
import com.maxsoft.application.view.componente.FiltroAvanzado;
import com.maxsoft.application.view.componente.ToolBarBotonera;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.grid.dataview.GridListDataView;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.router.PageTitle;
//import org.vaadin.lineawesome.LineAwesomeIconUrl;

//@PermitAll
@PageTitle("Clientes")
@com.maxsoft.application.seguridad.RequierePermiso(com.maxsoft.application.enums.Permiso.CLIENTE_VER)
@jakarta.annotation.security.PermitAll
@Route(value = "venta/cliente")

public class ClienteView extends VerticalLayout {

    private final ClienteService clienteService;
    private final Grid<Cliente> grid = new Grid<>(Cliente.class, false);

    ToolBarBotonera botonera = new ToolBarBotonera(true, false, false);

    @Autowired
    public ClienteView(ClienteService clienteService) {
        this.clienteService = clienteService;
        setSizeFull();
        setSpacing(false);

        GridListDataView<Cliente> dataView = grid.setItems(clienteService.getLista());

// Crear el filtro avanzado
        FiltroAvanzado<Cliente> filtro = new FiltroAvanzado<>(dataView);

// Agregar filtros por nombre y cédula
        filtro.addFiltro("Nombre", Cliente::getNombre);
        filtro.addFiltro("Cédula", Cliente::getCedula);

//        add(new H3("Gestión de Clientes"));
        botonera.getNuevo().addClickListener(e -> {
            // lógica de nuevo

            String key = NavigationContext.store(new Cliente());
            UI.getCurrent().navigate(RegistroClienteView.class, key);

        });

        botonera.getNuevo().setVisible(com.maxsoft.application.seguridad.AccesoVista.tienePermiso(com.maxsoft.application.enums.Permiso.CLIENTE_EDITAR));
        configurarGrid();

        actualizarLista();

        add(botonera,
                new H2("Clientes"),
                filtro, grid);
    }

    private void configurarGrid() {

        grid.addColumn(Cliente::getCodigo).setHeader("Código").setAutoWidth(true);
        grid.addColumn(Cliente::getNombre).setHeader("Nombre").setAutoWidth(true);
        grid.addColumn(Cliente::getCedula).setHeader("Cédula").setAutoWidth(true);
        grid.addColumn(Cliente::getCelular).setHeader("Celular").setAutoWidth(true);
        grid.addColumn(Cliente::getDireccion).setHeader("Dirección").setAutoWidth(true);
        grid.addColumn(Cliente::getLugarDeTrabajo).setHeader("Lugar de Trabajo").setAutoWidth(true);
        grid.addColumn(c -> c.getLimiteCredito() != null ? String.format("%,.2f", c.getLimiteCredito()) : "Sin límite")
                .setHeader("Límite crédito").setAutoWidth(true);
        grid.addColumn(c -> String.format("%,.2f", c.getBalance() != null ? c.getBalance() : java.math.BigDecimal.ZERO))
                .setHeader("Balance").setAutoWidth(true);

        grid.addColumn(cliente -> cliente.getHabilitado() ? "Sí" : "No").setHeader("Habilitado").setAutoWidth(true);

        grid.addComponentColumn(cliente -> {

            Button editar = new Button("Editar ", event -> {

                String key = NavigationContext.store(cliente);

                UI.getCurrent().navigate(RegistroClienteView.class, key);

            });

            // Crear/editar clientes (y su límite de crédito) es de supervisor
            editar.setVisible(com.maxsoft.application.seguridad.AccesoVista.tienePermiso(com.maxsoft.application.enums.Permiso.CLIENTE_EDITAR));
            return new HorizontalLayout(editar);
        }).setHeader("Acciones");

    }

    private void actualizarLista() {
        grid.setItems(clienteService.getLista());
    }

}
