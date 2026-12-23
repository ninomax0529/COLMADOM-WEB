package com.maxsoft.application.view.compra.proveedor;

import com.maxsoft.application.enums.Parametro;
import com.maxsoft.application.modelo.Plazo;
import com.maxsoft.application.modelo.Proveedor;
import com.maxsoft.application.modelo.TipoSuplidor;
import com.maxsoft.application.servicio.interfaces.compra.ProveedorService;
import com.maxsoft.application.servicio.interfaces.configuracion.ConfiguracionService;
import com.maxsoft.application.util.ClaseUtil;
import com.maxsoft.application.util.NavigationContext;
import com.maxsoft.application.view.componente.ToolBarBotonera;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import java.text.SimpleDateFormat;

/**
 * Alta y edición de un suplidor. Las reglas (nombre obligatorio, RNC/cédula
 * válido y sin repetir, fecha de creación solo la primera vez) las aplica el
 * servicio al guardar.
 */
@PageTitle("Registro de Proveedor")
@com.maxsoft.application.seguridad.RequierePermiso(com.maxsoft.application.enums.Permiso.COMPRA_PROVEEDORES)
@jakarta.annotation.security.PermitAll
@Route(value = "compra/registroProveedor")
public class RegistroProveedorView extends VerticalLayout implements HasUrlParameter<String> {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(RegistroProveedorView.class);

    private final ProveedorService proveedorService;
    private final ConfiguracionService configuracion;

    private final Binder<Proveedor> binder = new Binder<>(Proveedor.class);
    private final H2 titulo = new H2("Nuevo proveedor");
    private final Span datosRegistro = new Span();

    private final TextField txtCodigo = new TextField("Código");
    private final Checkbox chkHabilitado = new Checkbox("Habilitado", true);
    private final TextField txtNombre = new TextField("Nombre o razón social");
    private final TextField txtRnc = new TextField("RNC / Cédula");
    private final ComboBox<TipoSuplidor> cbTipo = new ComboBox<>("Tipo de suplidor");
    private final TextField txtTelefono = new TextField("Teléfono");
    private final TextField txtCelular = new TextField("Celular");
    private final EmailField txtEmail = new EmailField("Email");
    private final TextField txtContacto = new TextField("Persona de contacto");
    private final TextField txtDireccion = new TextField("Dirección");
    private final ComboBox<Plazo> cbPlazo = new ComboBox<>("Plazo de pago");
    private final IntegerField txtDiasEntrega = new IntegerField("Días de entrega");
    private final BigDecimalField txtLimiteCredito = new BigDecimalField("Límite de crédito (RD$)");

    private final ToolBarBotonera botonera = new ToolBarBotonera(false, true, true);
    private Proveedor proveedorActual = new Proveedor();

    public RegistroProveedorView(ProveedorService proveedorService, ConfiguracionService configuracion) {
        this.proveedorService = proveedorService;
        this.configuracion = configuracion;

        titulo.getStyle().set("margin", "0");
        datosRegistro.getStyle().set("color", "var(--lumo-secondary-text-color)")
                .set("font-size", "var(--lumo-font-size-s)");

        // Botones anclados arriba: solo el contenido hace scroll
        VerticalLayout contenido = new VerticalLayout(titulo, datosRegistro, crearFormulario());
        contenido.setPadding(false);
        com.vaadin.flow.component.orderedlayout.Scroller scroller
                = new com.vaadin.flow.component.orderedlayout.Scroller(contenido);
        scroller.setScrollDirection(com.vaadin.flow.component.orderedlayout.Scroller.ScrollDirection.VERTICAL);
        scroller.setWidthFull();
        setSizeFull();
        add(botonera, scroller);
        setFlexGrow(1, scroller);

        botonera.getGuardar().addClickListener(e -> guardar());
        botonera.getCancelar().addClickListener(e -> UI.getCurrent().navigate(ProveedorView.class));

        editar(new Proveedor());
    }

    private FormLayout crearFormulario() {
        txtCodigo.setReadOnly(true);
        txtCodigo.setPlaceholder("Nuevo");

        txtNombre.setRequiredIndicatorVisible(true);
        txtNombre.setMaxLength(150);
        txtRnc.setMaxLength(13);
        txtRnc.setHelperText("RNC de 9 dígitos o cédula de 11. Vacío si no tiene (informal)");
        txtRnc.setClearButtonVisible(true);

        cbTipo.setItems(proveedorService.tiposSuplidor());
        cbTipo.setItemLabelGenerator(TipoSuplidor::getNombre);
        cbTipo.setClearButtonVisible(true);

        txtTelefono.setMaxLength(45);
        txtCelular.setMaxLength(45);
        txtEmail.setMaxLength(45);
        txtEmail.setErrorMessage("Email no válido");
        txtEmail.setClearButtonVisible(true);
        txtContacto.setMaxLength(100);
        txtContacto.setHelperText("Vendedor o encargado con quien se hacen los pedidos");

        cbPlazo.setItems(proveedorService.plazos());
        cbPlazo.setItemLabelGenerator(Plazo::getDescripcion);
        cbPlazo.setClearButtonVisible(true);
        cbPlazo.setPlaceholder("Contado");
        cbPlazo.setHelperText("Crédito que da el suplidor para pagar");

        txtDiasEntrega.setMin(0);
        txtDiasEntrega.setMax(180);
        txtDiasEntrega.setStepButtonsVisible(true);
        txtDiasEntrega.setClearButtonVisible(true);
        txtDiasEntrega.setHelperText("Desde la orden hasta que llega. Vacío = el general ("
                + configuracion.entero(Parametro.COMPRA_DIAS_ENTREGA) + " días)");

        txtLimiteCredito.setHelperText("Cuánto le puede deber como máximo. Vacío = sin límite");

        binder.forField(chkHabilitado).bind(p -> !Boolean.FALSE.equals(p.getHabilitado()), Proveedor::setHabilitado);
        binder.forField(txtNombre).asRequired("Escriba el nombre del suplidor")
                .bind(Proveedor::getNombre, Proveedor::setNombre);
        binder.forField(txtRnc).bind(p -> p.getRnc() != null ? p.getRnc() : "", (p, v) -> p.setRnc(v));
        binder.forField(cbTipo).bind(Proveedor::getTipoSuplidor, Proveedor::setTipoSuplidor);
        binder.forField(txtTelefono).bind(p -> nvl(p.getTelefono()), (p, v) -> p.setTelefono(vacioANull(v)));
        binder.forField(txtCelular).bind(p -> nvl(p.getCelular()), (p, v) -> p.setCelular(vacioANull(v)));
        binder.forField(txtEmail).bind(p -> nvl(p.getEmail()), (p, v) -> p.setEmail(vacioANull(v)));
        binder.forField(txtContacto).bind(p -> nvl(p.getContacto()), (p, v) -> p.setContacto(vacioANull(v)));
        binder.forField(txtDireccion).bind(p -> nvl(p.getDireccion()), (p, v) -> p.setDireccion(vacioANull(v)));
        binder.forField(cbPlazo).bind(Proveedor::getPlazo, Proveedor::setPlazo);
        binder.forField(txtDiasEntrega).bind(Proveedor::getDiasEntrega, Proveedor::setDiasEntrega);
        binder.forField(txtLimiteCredito).bind(Proveedor::getLimiteCredito, Proveedor::setLimiteCredito);

        FormLayout form = new FormLayout(txtCodigo, chkHabilitado, txtNombre, txtRnc, cbTipo, cbPlazo,
                txtTelefono, txtCelular, txtEmail, txtContacto, txtDireccion, txtDiasEntrega, txtLimiteCredito);
        form.setColspan(txtNombre, 2);
        form.setColspan(txtDireccion, 2);
        form.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1), new FormLayout.ResponsiveStep("600px", 2));
        form.setMaxWidth("900px");
        return form;
    }

    private static String nvl(String s) {
        return s != null ? s : "";
    }

    private static String vacioANull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private void guardar() {
        if (!binder.writeBeanIfValid(proveedorActual)) {
            ClaseUtil.mostrarNotificacion("Revise los campos marcados.", NotificationVariant.LUMO_WARNING);
            return;
        }
        boolean eraNuevo = proveedorActual.getCodigo() == null;
        try {
            Proveedor guardado = proveedorService.guardar(proveedorActual);
            ClaseUtil.mostrarNotificacion("Proveedor «" + guardado.getNombre() + "» guardado.",
                    NotificationVariant.LUMO_SUCCESS);
            // Al editar se queda en el suplidor (como quedó en la BD); uno nuevo deja el formulario limpio
            editar(eraNuevo ? new Proveedor()
                    : proveedorService.buscarPorCodigo(guardado.getCodigo()).orElse(guardado));
        } catch (IllegalArgumentException | org.springframework.security.access.AccessDeniedException ex) {
            ClaseUtil.mostrarNotificacion(ex.getMessage(), NotificationVariant.LUMO_ERROR);
        } catch (RuntimeException ex) {
            log.error("Error guardando el proveedor", ex);
            ClaseUtil.mostrarNotificacion("No se pudo guardar el proveedor: " + ex.getMessage(),
                    NotificationVariant.LUMO_ERROR);
        }
    }

    private void editar(Proveedor proveedor) {
        proveedorActual = proveedor;
        boolean nuevo = proveedor.getCodigo() == null;
        if (nuevo && proveedor.getHabilitado() == null) {
            proveedor.setHabilitado(Boolean.TRUE);
        }
        binder.readBean(proveedor);
        txtCodigo.setValue(nuevo ? "" : String.valueOf(proveedor.getCodigo()));
        titulo.setText(nuevo ? "Nuevo proveedor" : "Editar proveedor: " + proveedor.getNombre());

        SimpleDateFormat f = new SimpleDateFormat("dd/MM/yyyy hh:mm a");
        StringBuilder sb = new StringBuilder();
        if (!nuevo && proveedor.getFechaCracion() != null) {
            sb.append("Creado el ").append(f.format(proveedor.getFechaCracion()));
            if (proveedor.getCreadoPor() != null) {
                sb.append(" por ").append(proveedor.getCreadoPor());
            }
        }
        if (!nuevo && proveedor.getFechaActualizacion() != null) {
            sb.append(sb.length() > 0 ? " · " : "").append("Modificado el ")
                    .append(f.format(proveedor.getFechaActualizacion()));
        }
        datosRegistro.setText(sb.toString());
        datosRegistro.setVisible(sb.length() > 0);
        txtNombre.focus();
    }

    @Override
    public void setParameter(BeforeEvent be, String parameter) {
        Proveedor entidad = NavigationContext.retrieve(parameter, Proveedor.class);
        if (entidad != null && entidad.getCodigo() != null) {
            // Se relee de la BD: la lista pudo quedar vieja
            editar(proveedorService.buscarPorCodigo(entidad.getCodigo()).orElse(entidad));
        } else {
            editar(new Proveedor());
        }
    }
}
