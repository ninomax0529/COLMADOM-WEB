package com.maxsoft.application.view.venta.cliente;

import com.maxsoft.application.modelo.Cliente;
import com.maxsoft.application.modelo.HistorialLimiteCredito;
import com.maxsoft.application.servicio.impl.venta.ClienteServiceImpl;
import com.maxsoft.application.servicio.interfaces.cxc.CuentaPorCobrarService;
import com.maxsoft.application.servicio.interfaces.venta.ClienteService;
import com.maxsoft.application.util.ClaseUtil;
import com.maxsoft.application.util.NavigationContext;
import com.maxsoft.application.view.componente.EstiloConsulta;
import com.maxsoft.application.view.componente.ToolBarBotonera;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.ColumnTextAlign;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.List;

/**
 * Alta y edición de un cliente. Las reglas (nombre obligatorio y sin repetir,
 * cédula válida y sin repetir, PUBLICO GENERAL protegido, fecha de creación
 * solo la primera vez) las aplica el servicio al guardar.
 */
@PageTitle("Registro de Clientes")
@com.maxsoft.application.seguridad.RequierePermiso(com.maxsoft.application.enums.Permiso.CLIENTE_EDITAR)
@jakarta.annotation.security.PermitAll
@Route(value = "venta/RegistroCliente")
public class RegistroClienteView extends VerticalLayout implements HasUrlParameter<String> {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(RegistroClienteView.class);
    private static final String AYUDA_NOMBRE = "Se guarda en mayúsculas. No puede haber dos clientes con el mismo nombre";

    private final ClienteService clienteService;
    private final CuentaPorCobrarService cuentaPorCobrarService;

    private final Binder<Cliente> binder = new Binder<>(Cliente.class);
    private final H2 titulo = new H2("Nuevo cliente");
    private final Span datosRegistro = new Span();

    private final TextField txtCodigo = new TextField("Código");
    private final Checkbox chkHabilitado = new Checkbox("Habilitado", true);
    private final TextField txtNombre = new TextField("Nombre y apellidos");
    private final TextField txtApodo = new TextField("Apodo");
    private final TextField txtCedula = new TextField("Cédula");
    private final TextField txtCelular = new TextField("Celular");
    private final TextField txtDireccion = new TextField("Dirección");
    private final TextField txtLugarDeTrabajo = new TextField("Lugar de trabajo");
    private final TextField txtReferencia = new TextField("Referencia");

    // Crédito (libreta)
    private final BigDecimalField txtLimiteCredito = new BigDecimalField("Límite de crédito (RD$)");
    private final TextField txtMotivoCambioLimite = new TextField("Motivo del cambio de límite");
    private final TextField txtBalance = new TextField("Balance actual (debe)");
    private final TextField txtDisponible = new TextField("Disponible para fiar");

    private final H4 tituloHistorial = new H4("Historial del límite de crédito");
    private final Grid<HistorialLimiteCredito> gridHistorial = new Grid<>(HistorialLimiteCredito.class, false);

    private final ToolBarBotonera botonera = new ToolBarBotonera(false, true, true);
    private Cliente clienteActual = new Cliente();
    /** Límite con el que se abrió el cliente: si cambia se pide el motivo. */
    private BigDecimal limiteOriginal;

    public RegistroClienteView(ClienteService clienteService, CuentaPorCobrarService cuentaPorCobrarService) {
        this.clienteService = clienteService;
        this.cuentaPorCobrarService = cuentaPorCobrarService;

        titulo.getStyle().set("margin", "0");
        datosRegistro.getStyle().set("color", "var(--lumo-secondary-text-color)")
                .set("font-size", "var(--lumo-font-size-s)");
        tituloHistorial.getStyle().set("margin", "var(--lumo-space-m) 0 0 0");

        // Botones anclados arriba: solo el contenido hace scroll
        VerticalLayout contenido = new VerticalLayout(titulo, datosRegistro, crearFormulario(),
                tituloHistorial, crearHistorial());
        contenido.setPadding(false);
        com.vaadin.flow.component.orderedlayout.Scroller scroller
                = new com.vaadin.flow.component.orderedlayout.Scroller(contenido);
        scroller.setScrollDirection(com.vaadin.flow.component.orderedlayout.Scroller.ScrollDirection.VERTICAL);
        scroller.setWidthFull();
        setSizeFull();
        add(botonera, scroller);
        setFlexGrow(1, scroller);

        botonera.getGuardar().addClickListener(e -> guardar());
        botonera.getCancelar().addClickListener(e -> UI.getCurrent().navigate(ClienteView.class));

        editar(new Cliente());
    }

    private FormLayout crearFormulario() {
        txtCodigo.setReadOnly(true);
        txtCodigo.setPlaceholder("Nuevo");

        txtNombre.setRequiredIndicatorVisible(true);
        txtNombre.setMaxLength(150);
        txtNombre.setHelperText(AYUDA_NOMBRE);
        txtApodo.setMaxLength(45);
        txtApodo.setHelperText("Como lo conocen en el colmado; también sirve para buscarlo en el POS");
        txtCedula.setMaxLength(13);
        txtCedula.setClearButtonVisible(true);
        txtCedula.setHelperText("11 dígitos, con o sin guiones. Vacía si no la tiene");
        txtCelular.setMaxLength(45);
        txtReferencia.setHelperText("Quién lo recomienda o responde por él");

        txtLimiteCredito.setPlaceholder("Sin límite");
        txtLimiteCredito.setHelperText("0: no se le fía. Vacío: cada fiado necesita la clave de un supervisor.");
        txtLimiteCredito.setClearButtonVisible(true);
        txtLimiteCredito.addValueChangeListener(e -> {
            txtMotivoCambioLimite.setVisible(cambioElLimite());
            actualizarDisponible();
        });
        txtMotivoCambioLimite.setPlaceholder("Ej.: buen pagador, atraso en pagos...");
        txtMotivoCambioLimite.setMaxLength(255);
        txtMotivoCambioLimite.setVisible(false);
        txtBalance.setReadOnly(true);
        txtDisponible.setReadOnly(true);

        binder.forField(chkHabilitado).bind(c -> !Boolean.FALSE.equals(c.getHabilitado()), Cliente::setHabilitado);
        binder.forField(txtNombre).asRequired("Escriba el nombre del cliente")
                .bind(c -> nvl(c.getNombre()), Cliente::setNombre);
        binder.forField(txtApodo).bind(c -> nvl(c.getApodo()), Cliente::setApodo);
        binder.forField(txtCedula).bind(c -> nvl(c.getCedula()), Cliente::setCedula);
        binder.forField(txtCelular).bind(c -> nvl(c.getCelular()), Cliente::setCelular);
        binder.forField(txtDireccion).bind(c -> nvl(c.getDireccion()), Cliente::setDireccion);
        binder.forField(txtLugarDeTrabajo).bind(c -> nvl(c.getLugarDeTrabajo()), Cliente::setLugarDeTrabajo);
        binder.forField(txtReferencia).bind(c -> nvl(c.getReferencia()), Cliente::setReferencia);
        binder.forField(txtLimiteCredito)
                .withValidator(v -> v == null || v.signum() >= 0, "El límite no puede ser negativo")
                .bind(Cliente::getLimiteCredito, Cliente::setLimiteCredito);

        FormLayout form = new FormLayout(txtCodigo, chkHabilitado, txtNombre, txtApodo, txtCedula, txtCelular,
                txtDireccion, txtLugarDeTrabajo, txtReferencia, txtLimiteCredito, txtMotivoCambioLimite,
                txtBalance, txtDisponible);
        form.setColspan(txtNombre, 2);
        form.setColspan(txtDireccion, 2);
        form.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1), new FormLayout.ResponsiveStep("600px", 2));
        form.setMaxWidth("900px");
        return form;
    }

    private Grid<HistorialLimiteCredito> crearHistorial() {
        EstiloConsulta.aplicarGrid(gridHistorial);
        SimpleDateFormat f = new SimpleDateFormat("dd/MM/yyyy hh:mm a");
        gridHistorial.addColumn(h -> h.getFecha() != null ? f.format(h.getFecha()) : "")
                .setHeader("Fecha").setAutoWidth(true);
        gridHistorial.addColumn(h -> limite(h.getLimiteAnterior())).setHeader("Antes").setAutoWidth(true)
                .setTextAlign(ColumnTextAlign.END);
        gridHistorial.addColumn(h -> limite(h.getLimiteNuevo())).setHeader("Después").setAutoWidth(true)
                .setTextAlign(ColumnTextAlign.END);
        gridHistorial.addColumn(HistorialLimiteCredito::getMotivo).setHeader("Motivo").setFlexGrow(1);
        gridHistorial.addColumn(HistorialLimiteCredito::getUsuario).setHeader("Usuario").setAutoWidth(true);
        gridHistorial.setAllRowsVisible(true);
        gridHistorial.setMaxWidth("900px");
        return gridHistorial;
    }

    private static String limite(BigDecimal v) {
        return v == null ? "Sin límite" : EstiloConsulta.moneda(v);
    }

    private static String nvl(String s) {
        return s != null ? s : "";
    }

    private boolean cambioElLimite() {
        if (clienteActual.getCodigo() == null) {
            return false; // el primero queda como "Límite inicial"
        }
        BigDecimal nuevo = txtLimiteCredito.getValue();
        return limiteOriginal == null ? nuevo != null : nuevo == null || limiteOriginal.compareTo(nuevo) != 0;
    }

    private void actualizarDisponible() {
        BigDecimal balance = clienteActual.getBalance() != null ? clienteActual.getBalance() : BigDecimal.ZERO;
        BigDecimal limite = txtLimiteCredito.getValue();
        txtDisponible.setValue(limite == null ? "Solo con clave de supervisor"
                : EstiloConsulta.moneda(limite.subtract(balance).max(BigDecimal.ZERO)));
    }

    private void guardar() {
        if (!binder.writeBeanIfValid(clienteActual)) {
            ClaseUtil.mostrarNotificacion("Revise los campos marcados.", NotificationVariant.LUMO_WARNING);
            return;
        }
        boolean eraNuevo = clienteActual.getCodigo() == null;
        try {
            Cliente guardado = clienteService.guardar(clienteActual, null, txtMotivoCambioLimite.getValue());
            ClaseUtil.mostrarNotificacion("Cliente «" + guardado.getNombre() + "» guardado.",
                    NotificationVariant.LUMO_SUCCESS);
            // Al editar se queda en el cliente (como quedó en la BD); uno nuevo deja el formulario limpio
            editar(eraNuevo ? new Cliente() : clienteService.buscarPorCodigo(guardado.getCodigo()).orElse(guardado));
        } catch (IllegalArgumentException | IllegalStateException
                | org.springframework.security.access.AccessDeniedException ex) {
            ClaseUtil.mostrarNotificacion(ex.getMessage(), NotificationVariant.LUMO_ERROR);
        } catch (RuntimeException ex) {
            log.error("Error guardando el cliente", ex);
            ClaseUtil.mostrarNotificacion("No se pudo guardar el cliente: " + ex.getMessage(),
                    NotificationVariant.LUMO_ERROR);
        }
    }

    private void editar(Cliente cliente) {
        clienteActual = cliente;
        limiteOriginal = cliente.getLimiteCredito();
        boolean nuevo = cliente.getCodigo() == null;
        if (nuevo && cliente.getHabilitado() == null) {
            cliente.setHabilitado(Boolean.TRUE);
        }
        if (nuevo && cliente.getLimiteCredito() == null) {
            cliente.setLimiteCredito(clienteService.limiteInicial()); // el de Configuración
        }
        binder.readBean(cliente);
        txtMotivoCambioLimite.clear();
        txtMotivoCambioLimite.setVisible(false);
        txtCodigo.setValue(nuevo ? "" : String.valueOf(cliente.getCodigo()));
        titulo.setText(nuevo ? "Nuevo cliente" : "Editar cliente: " + cliente.getNombre());

        BigDecimal balance = cliente.getBalance() != null ? cliente.getBalance() : BigDecimal.ZERO;
        txtBalance.setValue(EstiloConsulta.moneda(balance));
        actualizarDisponible();

        // El cliente de contado: no se renombra ni se deshabilita (el POS lo busca por nombre)
        boolean generico = !nuevo && cliente.getNombre() != null
                && ClienteServiceImpl.NOMBRE_CLIENTE_GENERICO.equalsIgnoreCase(cliente.getNombre().trim());
        txtNombre.setReadOnly(generico);
        chkHabilitado.setEnabled(!generico);
        txtNombre.setHelperText(generico
                ? "Cliente de las ventas de contado: no se le cambia el nombre ni se deshabilita"
                : AYUDA_NOMBRE);

        SimpleDateFormat f = new SimpleDateFormat("dd/MM/yyyy hh:mm a");
        StringBuilder sb = new StringBuilder();
        if (!nuevo && cliente.getFechaCreacion() != null) {
            sb.append("Creado el ").append(f.format(cliente.getFechaCreacion()));
            if (cliente.getCreadoPor() != null) {
                sb.append(" por ").append(cliente.getCreadoPor());
            }
        }
        if (!nuevo && cliente.getFechaActualizacion() != null) {
            sb.append(sb.length() > 0 ? " · " : "").append("Modificado el ")
                    .append(f.format(cliente.getFechaActualizacion()));
            if (cliente.getActualizadoPor() != null) {
                sb.append(" por ").append(cliente.getActualizadoPor());
            }
        }
        datosRegistro.setText(sb.toString());
        datosRegistro.setVisible(sb.length() > 0);

        List<HistorialLimiteCredito> historial = nuevo ? List.of()
                : cuentaPorCobrarService.getHistorialLimite(cliente.getCodigo());
        gridHistorial.setItems(historial);
        gridHistorial.setVisible(!historial.isEmpty());
        tituloHistorial.setVisible(!historial.isEmpty());
        if (!generico) {
            txtNombre.focus();
        }
    }

    @Override
    public void setParameter(BeforeEvent be, String parameter) {
        Cliente entidad = NavigationContext.retrieve(parameter, Cliente.class);
        if (entidad != null && entidad.getCodigo() != null) {
            // Se relee de la BD: el balance de la lista pudo quedar viejo
            editar(clienteService.buscarPorCodigo(entidad.getCodigo()).orElse(entidad));
        } else {
            editar(new Cliente());
        }
    }
}
