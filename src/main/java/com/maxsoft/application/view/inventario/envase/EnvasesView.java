package com.maxsoft.application.view.inventario.envase;

import com.maxsoft.application.enums.TipoMovimientoEnvase;
import com.maxsoft.application.modelo.Envase;
import com.maxsoft.application.modelo.MovimientoEnvase;
import com.maxsoft.application.servicio.interfaces.inventario.EnvaseService;
import com.maxsoft.application.util.ClaseUtil;
import com.maxsoft.application.util.EnvaseUtil;
import com.maxsoft.application.view.componente.EstiloConsulta;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Envases retornables (casco de cerveza, garrafón de agua): su depósito,
 * los vacíos que hay en el colmado y el kardex de esos vacíos. Aquí se
 * cuentan los vacíos y se dan de baja los rotos; las ventas y la recepción
 * de mercancía los moverán en las fases siguientes.
 */
@com.maxsoft.application.seguridad.RequierePermiso({com.maxsoft.application.enums.Permiso.INV_ENVASES, com.maxsoft.application.enums.Permiso.INV_CONSULTAR_MOVIMIENTOS})
@jakarta.annotation.security.PermitAll
@PageTitle("Envases Retornables | MaxSoft ERP")
@Route(value = "inventario/envases")
public class EnvasesView extends VerticalLayout {

    /** Quien está conectado: queda en lo que se registra. */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.seguridad.SesionUsuario sesion;

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(EnvasesView.class);

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mm a");


    private final EnvaseService envaseService;

    private final Div resumen = new Div();
    private final Grid<Envase> grid = new Grid<>(Envase.class, false);
    private final Grid<MovimientoEnvase> gridMovimientos = new Grid<>(MovimientoEnvase.class, false);
    private final Span tituloMovimientos = EstiloConsulta.titulo("Movimientos");
    private final Button btnEditar = new Button("Editar", VaadinIcon.EDIT.create());
    private final Button btnContar = new Button("Contar vacíos", VaadinIcon.CLIPBOARD_CHECK.create());
    private final Button btnRotos = new Button("Rotos / perdidos", VaadinIcon.TRASH.create());

    private Map<Integer, Long> articulosPorEnvase = Map.of();

    public EnvasesView(EnvaseService envaseService) {

        this.envaseService = envaseService;

        setSizeFull();
        setSpacing(false);
        EstiloConsulta.aplicarVista(this, null);

        H2 titulo = new H2("Envases Retornables");
        titulo.addClassName("fv-titulo");

        resumen.addClassNames("fv-tarjetas", "fv-tarjetas-fila");
        configurarGrid();
        configurarGridMovimientos();

        VerticalLayout panelMovimientos = new VerticalLayout(tituloMovimientos, gridMovimientos);
        panelMovimientos.setPadding(false);
        panelMovimientos.setSizeFull();
        panelMovimientos.setFlexGrow(1, gridMovimientos);

        add(titulo, crearBarra(), resumen, grid, panelMovimientos);
        setFlexGrow(1, panelMovimientos);

        cargar(null);
    }

    // ============================================================
    // BARRA
    // ============================================================
    private HorizontalLayout crearBarra() {

        Button btnNuevo = new Button("Nuevo envase", VaadinIcon.PLUS.create(), e -> abrirEditar(new Envase()));
        btnNuevo.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        btnEditar.addClickListener(e -> seleccionado(this::abrirEditar));
        btnContar.addClickListener(e -> seleccionado(this::abrirContar));
        btnRotos.addClickListener(e -> seleccionado(this::abrirRotos));
        btnRotos.addThemeVariants(ButtonVariant.LUMO_ERROR);
        btnEditar.setVisible(com.maxsoft.application.seguridad.AccesoVista.tienePermiso(com.maxsoft.application.enums.Permiso.INV_ENVASES));
        btnContar.setVisible(com.maxsoft.application.seguridad.AccesoVista.tienePermiso(com.maxsoft.application.enums.Permiso.INV_ENVASES));
        btnRotos.setVisible(com.maxsoft.application.seguridad.AccesoVista.tienePermiso(com.maxsoft.application.enums.Permiso.INV_ENVASES));
        btnNuevo.setVisible(com.maxsoft.application.seguridad.AccesoVista.tienePermiso(com.maxsoft.application.enums.Permiso.INV_ENVASES));

        Button btnFiados = new Button("Envases fiados", VaadinIcon.USERS.create(), e -> abrirFiados());
        btnFiados.setTooltipText("Clientes que deben cascos o garrafones");

        HorizontalLayout barra = new HorizontalLayout(btnNuevo, btnEditar, btnContar, btnRotos, btnFiados,
                EstiloConsulta.ayuda("Elija un envase para ver sus movimientos"));
        barra.setAlignItems(Alignment.BASELINE);
        barra.getStyle().set("flex-wrap", "wrap");
        actualizarBotones();
        return barra;
    }

    /** Clientes que deben envases fiados (ventas a crédito sin traer el vacío). */
    private void abrirFiados() {

        List<com.maxsoft.application.servicio.interfaces.inventario.EnvaseService.DeudaEnvase> deudas;
        Map<Integer, BigDecimal> depositos = new java.util.HashMap<>();
        try {
            deudas = envaseService.deudas();
            envaseService.listar().forEach(e -> depositos.put(e.getCodigo(), e.getDeposito()));
        } catch (Exception ex) {
            log.error("Error cargando envases fiados", ex);
            ClaseUtil.mostrarNotificacion("No se pudieron cargar los envases fiados.", NotificationVariant.LUMO_ERROR);
            return;
        }

        Dialog d = new Dialog();
        d.setHeaderTitle("Envases fiados a clientes");
        d.setWidth("640px");
        d.setMaxWidth("95vw");

        Grid<com.maxsoft.application.servicio.interfaces.inventario.EnvaseService.DeudaEnvase> g = new Grid<>();
        g.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_COMPACT);
        g.addColumn(x -> x.nombreCliente()).setHeader("Cliente").setFlexGrow(1).setSortable(true);
        g.addColumn(x -> x.nombreEnvase()).setHeader("Envase").setAutoWidth(true).setSortable(true);
        EstiloConsulta.monto(g.addColumn(x -> x.cantidad()).setHeader("Debe").setAutoWidth(true));
        EstiloConsulta.monto(g.addColumn(x -> EstiloConsulta.moneda(EnvaseUtil.valor(x.cantidad(),
                depositos.get(x.envase())))).setHeader("Valor").setAutoWidth(true));
        g.setItems(deudas);
        g.setHeight("360px");

        BigDecimal total = BigDecimal.ZERO;
        int envases = 0;
        for (var x : deudas) {
            total = total.add(EnvaseUtil.valor(x.cantidad(), depositos.get(x.envase())));
            envases += x.cantidad();
        }
        Span resumenFiados = EstiloConsulta.ayuda(deudas.isEmpty()
                ? "Nadie debe envases."
                : envases + " envase(s) fiados, valor " + EstiloConsulta.moneda(total)
                + ". Cuando los traigan, regístrelo en el POS con \"Recibir vacíos\" eligiendo el cliente.");

        d.add(g, resumenFiados);
        d.getFooter().add(new Button("Cerrar", e -> d.close()));
        d.open();
    }

    private void seleccionado(java.util.function.Consumer<Envase> accion) {
        Envase e = grid.asSingleSelect().getValue();
        if (e == null) {
            ClaseUtil.mostrarNotificacion("Elija un envase.", NotificationVariant.LUMO_WARNING);
            return;
        }
        accion.accept(e);
    }

    private void actualizarBotones() {
        boolean hay = grid.asSingleSelect().getValue() != null;
        btnEditar.setEnabled(hay);
        btnContar.setEnabled(hay);
        btnRotos.setEnabled(hay);
    }

    // ============================================================
    // DATOS
    // ============================================================
    /** Recarga los envases y vuelve a seleccionar {@code codigo} (si no es null). */
    private void cargar(Integer codigo) {

        List<Envase> envases;
        try {
            envases = envaseService.listar();
            articulosPorEnvase = envaseService.articulosPorEnvase();
        } catch (Exception ex) {
            log.error("Error cargando envases", ex);
            ClaseUtil.mostrarNotificacion("No se pudieron cargar los envases.", NotificationVariant.LUMO_ERROR);
            return;
        }
        grid.setItems(envases);
        actualizarResumen(envases);
        envases.stream().filter(e -> e.getCodigo().equals(codigo)).findFirst()
                .ifPresentOrElse(grid::select, () -> grid.asSingleSelect().clear());
        cargarMovimientos();
    }

    private void cargarMovimientos() {
        Envase e = grid.asSingleSelect().getValue();
        if (e == null) {
            tituloMovimientos.setText("Movimientos");
            gridMovimientos.setItems(List.of());
            return;
        }
        tituloMovimientos.setText("Movimientos de " + e.getNombre());
        gridMovimientos.setItems(envaseService.movimientos(e.getCodigo()));
    }

    private void actualizarResumen(List<Envase> envases) {

        resumen.removeAll();
        BigDecimal valorTotal = BigDecimal.ZERO;
        for (Envase e : envases) {
            if (!e.isEstado()) {
                continue;
            }
            BigDecimal valor = EnvaseUtil.valor(e.getExistenciaVacios(), e.getDeposito());
            valorTotal = valorTotal.add(valor);
            resumen.add(EstiloConsulta.tarjeta(e.getNombre() + " (" + e.getExistenciaVacios() + " vacíos)",
                    valor, "fv-tarjeta-total", VaadinIcon.CUBE));
        }
        resumen.add(EstiloConsulta.tarjeta("Valor guardado en vacíos", valorTotal, "fv-tarjeta-pagado",
                VaadinIcon.MONEY));
    }

    // ============================================================
    // GRIDS
    // ============================================================
    private void configurarGrid() {

        grid.setWidthFull();
        grid.setAllRowsVisible(true);
        EstiloConsulta.aplicarGrid(grid);

        grid.addColumn(Envase::getNombre).setHeader("Envase").setFlexGrow(1);
        EstiloConsulta.monto(grid.addColumn(e -> EstiloConsulta.moneda(e.getDeposito()))
                .setHeader("Depósito").setAutoWidth(true));
        EstiloConsulta.monto(grid.addColumn(Envase::getUnidadesPorCaja)
                .setHeader("Unidades que lleva").setAutoWidth(true));
        EstiloConsulta.monto(grid.addColumn(Envase::getExistenciaVacios)
                .setHeader("Vacíos en el colmado").setAutoWidth(true));
        EstiloConsulta.monto(grid.addColumn(e -> EstiloConsulta.moneda(EnvaseUtil.valor(e.getExistenciaVacios(),
                e.getDeposito()))).setHeader("Valor").setAutoWidth(true));
        EstiloConsulta.monto(grid.addColumn(e -> articulosPorEnvase.getOrDefault(e.getCodigo(), 0L))
                .setHeader("Artículos que lo llevan").setAutoWidth(true));
        grid.addComponentColumn(e -> e.isEstado() ? EstiloConsulta.chip("ACTIVO", "fv-chip-pagada")
                : EstiloConsulta.chip("INACTIVO", "fv-chip-anulada")).setHeader("Estado").setAutoWidth(true);

        grid.asSingleSelect().addValueChangeListener(e -> {
            actualizarBotones();
            cargarMovimientos();
        });
        grid.addItemDoubleClickListener(e -> abrirEditar(e.getItem()));
    }

    private void configurarGridMovimientos() {

        gridMovimientos.setSizeFull();
        EstiloConsulta.aplicarGrid(gridMovimientos);

        gridMovimientos.addColumn(m -> m.getFecha().format(FORMATO_FECHA)).setHeader("Fecha").setAutoWidth(true);
        gridMovimientos.addColumn(m -> m.getTipo().getDescripcion()).setHeader("Movimiento").setAutoWidth(true);
        EstiloConsulta.monto(gridMovimientos.addColumn(m -> (m.getCantidad() > 0 ? "+" : "") + m.getCantidad())
                .setHeader("Cantidad").setAutoWidth(true));
        EstiloConsulta.monto(gridMovimientos.addColumn(MovimientoEnvase::getSaldo)
                .setHeader("Vacíos después").setAutoWidth(true));
        gridMovimientos.addColumn(MovimientoEnvase::getComentario).setHeader("Comentario").setFlexGrow(1);
        gridMovimientos.addColumn(MovimientoEnvase::getUsuario).setHeader("Usuario").setAutoWidth(true);
    }

    // ============================================================
    // DIÁLOGOS
    // ============================================================
    private void abrirEditar(Envase envase) {

        Dialog d = new Dialog();
        d.setHeaderTitle(envase.getCodigo() == null ? "Nuevo envase" : "Editar envase");

        TextField txtNombre = new TextField("Nombre");
        txtNombre.setValue(envase.getNombre() != null ? envase.getNombre() : "");
        txtNombre.setMaxLength(60);
        txtNombre.setWidthFull();

        BigDecimalField txtDeposito = new BigDecimalField("Depósito (RD$)");
        txtDeposito.setValue(envase.getDeposito() != null ? envase.getDeposito() : BigDecimal.ZERO);
        txtDeposito.setHelperText("Lo que se cobra por cada envase que el cliente no traiga");

        IntegerField txtUnidades = new IntegerField("Unidades que lleva el envase");
        txtUnidades.setMin(1);
        txtUnidades.setStepButtonsVisible(true);
        txtUnidades.setValue(Math.max(1, envase.getUnidadesPorCaja()));
        txtUnidades.setHelperText("El casco lleva 12 cervezas y es un envase; el garrafón, 1");

        Checkbox chkActivo = new Checkbox("Activo", envase.getCodigo() == null || envase.isEstado());

        FormLayout form = new FormLayout(txtNombre, txtDeposito, txtUnidades, chkActivo);
        form.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1));
        d.add(form);

        Button btnGuardar = new Button("Guardar", VaadinIcon.CHECK.create(), e -> {
            Envase datos = new Envase();
            datos.setCodigo(envase.getCodigo());
            datos.setNombre(txtNombre.getValue());
            datos.setDeposito(txtDeposito.getValue());
            datos.setUnidadesPorCaja(txtUnidades.getValue() != null ? txtUnidades.getValue() : 0);
            datos.setEstado(chkActivo.getValue());
            try {
                Envase guardado = envaseService.guardar(datos);
                d.close();
                ClaseUtil.mostrarNotificacion("Envase guardado.", NotificationVariant.LUMO_SUCCESS);
                cargar(guardado.getCodigo());
            } catch (IllegalArgumentException ex) {
                ClaseUtil.mostrarNotificacion(ex.getMessage(), NotificationVariant.LUMO_WARNING);
            } catch (Exception ex) {
                log.error("Error guardando el envase", ex);
                ClaseUtil.mostrarNotificacion("No se pudo guardar el envase.", NotificationVariant.LUMO_ERROR);
            }
        });
        btnGuardar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        d.getFooter().add(new Button("Cancelar", e -> d.close()), btnGuardar);
        d.open();
        txtNombre.focus();
    }

    private void abrirContar(Envase envase) {

        Dialog d = new Dialog();
        d.setHeaderTitle("Contar vacíos: " + envase.getNombre());

        IntegerField txtContado = new IntegerField("Vacíos contados");
        txtContado.setMin(0);
        txtContado.setStepButtonsVisible(true);
        txtContado.setValue(envase.getExistenciaVacios());
        txtContado.setHelperText("En el sistema hay " + envase.getExistenciaVacios());
        TextField txtComentario = new TextField("Comentario");
        txtComentario.setMaxLength(200);
        txtComentario.setWidthFull();
        txtComentario.setValue("Conteo físico");

        FormLayout form = new FormLayout(txtContado, txtComentario);
        form.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1));
        d.add(form);

        Button btnGuardar = new Button("Guardar conteo", VaadinIcon.CHECK.create(), e -> {
            Integer contado = txtContado.getValue();
            if (contado == null || contado < 0) {
                ClaseUtil.mostrarNotificacion("Escriba cuántos vacíos contó.", NotificationVariant.LUMO_WARNING);
                return;
            }
            try {
                MovimientoEnvase m = envaseService.contar(envase.getCodigo(), contado, txtComentario.getValue(), sesion.nombre());
                d.close();
                ClaseUtil.mostrarNotificacion(m == null ? "El conteo coincide; no hubo cambios."
                        : "Conteo guardado (" + (m.getCantidad() > 0 ? "+" : "") + m.getCantidad() + ").",
                        NotificationVariant.LUMO_SUCCESS);
                cargar(envase.getCodigo());
            } catch (IllegalArgumentException ex) {
                ClaseUtil.mostrarNotificacion(ex.getMessage(), NotificationVariant.LUMO_WARNING);
            } catch (Exception ex) {
                log.error("Error guardando el conteo de envases", ex);
                ClaseUtil.mostrarNotificacion("No se pudo guardar el conteo.", NotificationVariant.LUMO_ERROR);
            }
        });
        btnGuardar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        d.getFooter().add(new Button("Cancelar", e -> d.close()), btnGuardar);
        d.open();
        txtContado.focus();
    }

    private void abrirRotos(Envase envase) {

        Dialog d = new Dialog();
        d.setHeaderTitle("Rotos / perdidos: " + envase.getNombre());

        IntegerField txtCantidad = new IntegerField("Cantidad");
        txtCantidad.setMin(1);
        txtCantidad.setMax(Math.max(1, envase.getExistenciaVacios()));
        txtCantidad.setStepButtonsVisible(true);
        txtCantidad.setValue(1);
        txtCantidad.setHelperText("Hay " + envase.getExistenciaVacios() + " vacíos");
        TextField txtComentario = new TextField("Motivo");
        txtComentario.setMaxLength(200);
        txtComentario.setWidthFull();
        txtComentario.setPlaceholder("Ej.: se rompieron al bajar la caja");

        FormLayout form = new FormLayout(txtCantidad, txtComentario);
        form.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1));
        d.add(form);

        Button btnGuardar = new Button("Dar de baja", VaadinIcon.TRASH.create(), e -> {
            Integer cantidad = txtCantidad.getValue();
            if (cantidad == null || cantidad < 1) {
                ClaseUtil.mostrarNotificacion("Escriba cuántos se rompieron o perdieron.", NotificationVariant.LUMO_WARNING);
                return;
            }
            if (txtComentario.getValue() == null || txtComentario.getValue().isBlank()) {
                ClaseUtil.mostrarNotificacion("Escriba el motivo.", NotificationVariant.LUMO_WARNING);
                return;
            }
            try {
                envaseService.mover(envase.getCodigo(), TipoMovimientoEnvase.ROTO, -cantidad,
                        txtComentario.getValue().trim(), sesion.nombre());
                d.close();
                ClaseUtil.mostrarNotificacion(cantidad + " vacío(s) dados de baja.", NotificationVariant.LUMO_SUCCESS);
                cargar(envase.getCodigo());
            } catch (IllegalArgumentException ex) {
                ClaseUtil.mostrarNotificacion(ex.getMessage(), NotificationVariant.LUMO_WARNING);
            } catch (Exception ex) {
                log.error("Error dando de baja envases", ex);
                ClaseUtil.mostrarNotificacion("No se pudieron dar de baja.", NotificationVariant.LUMO_ERROR);
            }
        });
        btnGuardar.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        d.getFooter().add(new Button("Cancelar", e -> d.close()), btnGuardar);
        d.open();
        txtCantidad.focus();
    }
}
