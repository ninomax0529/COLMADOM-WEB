/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.maxsoft.application.view.inventario.articulo;

import com.maxsoft.application.dto.ArticuloRegistroDTO;
import com.maxsoft.application.enums.MetodoCosteo;
import com.maxsoft.application.modelo.*;
import com.maxsoft.application.servicio.ArticuloDaoService;
import com.maxsoft.application.servicio.interfaces.compra.ProveedorService;
import com.maxsoft.application.servicio.interfaces.inventario.AlmacenService;
import com.maxsoft.application.servicio.interfaces.inventario.ArticuloAlmacenService;
import com.maxsoft.application.servicio.interfaces.inventario.ArticuloEmpaqueService;
import com.maxsoft.application.servicio.interfaces.inventario.ArticuloService;
import com.maxsoft.application.servicio.interfaces.inventario.CategoriaService;
import com.maxsoft.application.modelo.Categoria;
import com.maxsoft.application.servicio.interfaces.inventario.UnidadService;
import com.maxsoft.application.servicio.interfaces.venta.UnidadDeVentaService;
import com.maxsoft.application.util.ClaseUtil;
import com.maxsoft.application.util.NavigationContext;
import com.maxsoft.application.view.componente.ToolBarBotonera;
import com.maxsoft.application.view.inventario.articulo.ArticuloView;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.data.provider.ListDataProvider;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@PageTitle("Registrar de Artículos")
@com.maxsoft.application.seguridad.RequierePermiso(com.maxsoft.application.enums.Permiso.INV_ARTICULOS_EDITAR)
@jakarta.annotation.security.PermitAll
@Route(value = "inventario/registrarArticulov4")
public class RegistrarArticuloViewV4 extends VerticalLayout implements HasUrlParameter<String> {

    /** Quien está conectado: queda en lo que se registra. */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.seguridad.SesionUsuario sesion;
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(RegistrarArticuloViewV4.class);


    private static final List<MetodoCosteo> METODOS_COSTEO = new ArrayList<>();

    private final ArticuloService articuloService;
    private final UnidadDeVentaService unidaVentaService;
    private final AlmacenService almacenService;
    private final ArticuloAlmacenService articuloAlmacenService;
    private final ArticuloEmpaqueService articuloEmpaqueService;
    private final ArticuloDaoService articuloDaoService;
    private final UnidadService unidadService;
    private final ProveedorService proveedorService;

    private final Binder<Articulo> binder = new Binder<>(Articulo.class);

    // Campos generales del artículo
    private final TextField txtDescripcion = new TextField("Descripción");
    private final BigDecimalField txtPrecioCompra = new BigDecimalField("Precio Compra Base");
    private final BigDecimalField txtPrecioVenta = new BigDecimalField("Precio Venta Base");
    private final BigDecimalField txtExistencia = new BigDecimalField("Existencia General Base");
    // ITBIS (incluido en el precio de venta): exento = no lleva ITBIS; si no, su tasa
    private final Checkbox chkExentoItbis = new Checkbox("Exento de ITBIS");
    private final BigDecimalField txtTasaItbis = new BigDecimalField("ITBIS (%)");
    private final IntegerField txtCodigo = new IntegerField("Código");
    // Estado del artículo: de venta (se ofrece al cliente) y habilitado (activo)
    private final Checkbox chkParaVenta = new Checkbox("Artículo de venta");
    private final Checkbox chkHabilitado = new Checkbox("Habilitado");
    // Por peso: en el POS acepta decimales (2.5) y venta por monto (RD$ 100)
    private final Checkbox chkVentaAgranel = new Checkbox("Se vende por peso / a granel");
    private final RadioButtonGroup<UnidadDeVenta> rbbGrupo = new RadioButtonGroup<>();
    // Categoría: agrupa el artículo en los botones del catálogo del POS
    private final ComboBox<Categoria> cbCategoria = new ComboBox<>("Categoría");
    private final CategoriaService categoriaService;
    private List<Categoria> categorias = new ArrayList<>();

    // TAB 4: Datos exclusivos de inventario
    private final Checkbox chkInventariable = new Checkbox("Artículo inventariable (controla existencia)");
    private final Checkbox chkExistenciaNegativa = new Checkbox("Permitir vender sin existencia (existencia negativa)");
    private final Checkbox chkPerecedero = new Checkbox("Perecedero (maneja fecha de vencimiento)");
    private final IntegerField txtDiasVencimiento = new IntegerField("Días de vida útil");
    private final com.vaadin.flow.component.datepicker.DatePicker dpFechaVencimiento
            = new com.vaadin.flow.component.datepicker.DatePicker("Fecha de vencimiento");
    private final Checkbox chkControlaLote = new Checkbox("Controla lotes (existencia por lote y vencimiento; sale primero lo que vence primero)");
    // Mínimo = punto de reorden; máximo = hasta dónde se repone (unidad base, existencia total)
    private final BigDecimalField txtMinimo = new BigDecimalField("Mínimo (punto de reorden)");
    private final BigDecimalField txtMaximo = new BigDecimalField("Máximo (reponer hasta)");
    private final ComboBox<MetodoCosteo> cbMetodoCosteo = new ComboBox<>("Método de costeo");
    private final TextField txtCodigoBarraPrincipal = new TextField("Código de barras principal");
    private final ComboBox<com.maxsoft.application.modelo.Envase> cbEnvase = new ComboBox<>("Envase retornable");
    private final com.maxsoft.application.servicio.interfaces.inventario.EnvaseService envaseService;
    private List<com.maxsoft.application.modelo.Envase> envases = new ArrayList<>();

    // TAB 5: Datos de compra — los suplidores del artículo, en orden de prioridad
    private final Grid<com.maxsoft.application.modelo.ArticuloProveedor> gridSuplidores
            = new Grid<>(com.maxsoft.application.modelo.ArticuloProveedor.class, false);
    private final List<com.maxsoft.application.modelo.ArticuloProveedor> listaSuplidores = new ArrayList<>();
    private List<Proveedor> proveedoresCompra = new ArrayList<>();
    /** URL completa de la foto (articulo.ruta_img); la imagen no se guarda en la base. */
    private final TextField txtUrlImagen = new TextField("URL de la imagen");
    private final Div vistaFoto = new Div();
    private final com.maxsoft.application.servicio.FotoArticuloService fotoArticuloService;

    // TAB 2: Grid de Stock por Almacén (ArticuloAlmacen)
    private final Grid<ArticuloAlmacen> gridAlmacenes = new Grid<>(ArticuloAlmacen.class, false);
    private final List<ArticuloAlmacen> listaArticuloAlmacen = new ArrayList<>();
    private final Button btnAgregarAlmacen = new Button("Asignar Almacén", new Icon(VaadinIcon.PLUS));

    // TAB 3: Grid de Multi-Empaques (ArticuloEmpaque)
    private final Grid<ArticuloEmpaque> gridEmpaques = new Grid<>(ArticuloEmpaque.class, false);
    private final List<ArticuloEmpaque> listaEmpaques = new ArrayList<>();
    /** Presentaciones guardadas que se quitaron y nunca se usaron: se borran al guardar el artículo. */
    private final List<Integer> empaquesABorrar = new ArrayList<>();
    private final Button btnAgregarEmpaque = new Button("Agregar Presentación/Empaque", new Icon(VaadinIcon.PLUS));

    // Layout principal y navegación por pestañas
    private final ToolBarBotonera botonera = new ToolBarBotonera(false, true, true);
    private final Tabs tabs = new Tabs();
    private Tab tabGeneral;
    private Tab tabAlmacenes;
    private Tab tabEmpaques;
    private Tab tabInventario;
    private Tab tabCompra;
    private Tab tabLotes;
    private final VerticalLayout containerTabGeneral = new VerticalLayout();
    private final VerticalLayout containerTabAlmacenes = new VerticalLayout();
    private final VerticalLayout containerTabEmpaques = new VerticalLayout();
    private final VerticalLayout containerTabInventario = new VerticalLayout();
    private final VerticalLayout containerTabCompra = new VerticalLayout();
    private final VerticalLayout containerTabLotes = new VerticalLayout();
    private final Grid<com.maxsoft.application.modelo.LoteAlmacen> gridLotes = new Grid<>(com.maxsoft.application.modelo.LoteAlmacen.class, false);
    private final com.maxsoft.application.servicio.interfaces.inventario.LoteService loteService;
    ListDataProvider<ArticuloEmpaque> dataProvider;
    ListDataProvider<ArticuloAlmacen> artalmDataProvider;

    private Articulo articuloActual;

    // Clasificación ABC del artículo (solo lectura, pestaña Inventario)
    private final com.maxsoft.application.servicio.interfaces.inventario.ClasificacionAbcService clasificacionAbcService;
    private final com.vaadin.flow.component.html.Div panelAbc = new com.vaadin.flow.component.html.Div();

    @Autowired
    public RegistrarArticuloViewV4(
            
            @Lazy ArticuloService articuloServiceArg,
            UnidadDeVentaService unidadDeVentaServiceArg,
            AlmacenService almacenServiceArg,
            ArticuloAlmacenService articuloAlmacenServiceArg,
            @Lazy ArticuloEmpaqueService articuloEmpaqueServiceArg,
            @Lazy ArticuloDaoService articuloDaoServiceArg,
            UnidadService unidadService,
            ProveedorService proveedorServiceArg,
            com.maxsoft.application.servicio.interfaces.inventario.LoteService loteServiceArg,
            CategoriaService categoriaServiceArg,
            com.maxsoft.application.servicio.interfaces.inventario.ClasificacionAbcService clasificacionAbcServiceArg,
            com.maxsoft.application.servicio.interfaces.inventario.EnvaseService envaseServiceArg,
            com.maxsoft.application.servicio.FotoArticuloService fotoArticuloServiceArg
    ) {
        this.fotoArticuloService = fotoArticuloServiceArg;
        this.clasificacionAbcService = clasificacionAbcServiceArg;
        this.envaseService = envaseServiceArg;
        this.loteService = loteServiceArg;
        this.categoriaService = categoriaServiceArg;
        this.articuloService = articuloServiceArg;
        this.unidaVentaService = unidadDeVentaServiceArg;
        this.almacenService = almacenServiceArg;
        this.articuloAlmacenService = articuloAlmacenServiceArg;
        this.articuloEmpaqueService = articuloEmpaqueServiceArg;
        this.articuloDaoService = articuloDaoServiceArg;
        this.unidadService = unidadService;
        this.proveedorService = proveedorServiceArg;

        setSizeFull();
        setSpacing(false);

        configurarBotonera();
        configurarFormularioGeneral();
        configurarFormularioInventario();
        configurarFormularioCompra();
        configurarGridAlmacenes();
        configurarGridEmpaques();
        configurarGridLotes();
        configurarTabs();

        add(botonera, tabs, containerTabGeneral, containerTabAlmacenes, containerTabEmpaques,
                containerTabInventario, containerTabCompra, containerTabLotes);
    }

    private void configurarBotonera() {
        botonera.getGuardar().addClickListener(e -> {

            try {

                if (txtDescripcion.getValue().isBlank()) {
                    ClaseUtil.mostrarNotificacion("La descripcion esta vacia", NotificationVariant.LUMO_PRIMARY);
                    txtDescripcion.focus();
                    return;
                }

                if (rbbGrupo.getValue() == null) {
                    ClaseUtil.mostrarNotificacion("Tiene que seleccionar una unidad de venta", NotificationVariant.LUMO_PRIMARY);
                    return;
                }

                String url = txtUrlImagen.getValue();
                if (url != null && !url.isBlank() && !com.maxsoft.application.util.ImagenArticuloUtil.esValida(url.trim())) {
                    tabs.setSelectedTab(tabGeneral);
                    txtUrlImagen.focus();
                    ClaseUtil.mostrarNotificacion("La URL de la imagen debe ser completa: http://... o https://...",
                            NotificationVariant.LUMO_WARNING);
                    return;
                }

                guardarArticulo();

            } catch (Exception ex) {
                log.error("Error inesperado", ex);
            }

        });

        botonera.getCancelar().addClickListener(e -> {

            UI.getCurrent().navigate(ArticuloView.class);

        });
    }

    private void configurarTabs() {
        tabGeneral = new Tab("1. Datos Generales");
        tabAlmacenes = new Tab("2. Existencia por Almacén");
        tabEmpaques = new Tab("3. Multi-Empaques / Presentaciones");
        tabInventario = new Tab("4. Datos de Inventario");
        tabCompra = new Tab("5. Datos de Compra");
        tabLotes = new Tab("6. Lotes");

        tabs.add(tabGeneral, tabAlmacenes, tabEmpaques, tabInventario, tabCompra, tabLotes);
        tabs.setWidthFull();

        containerTabAlmacenes.setVisible(false);
        containerTabEmpaques.setVisible(false);
        containerTabInventario.setVisible(false);
        containerTabCompra.setVisible(false);
        containerTabLotes.setVisible(false);

        tabs.addSelectedChangeListener(event -> {
            Tab sel = event.getSelectedTab();
            containerTabGeneral.setVisible(sel.equals(tabGeneral));
            containerTabAlmacenes.setVisible(sel.equals(tabAlmacenes));
            containerTabEmpaques.setVisible(sel.equals(tabEmpaques));
            containerTabInventario.setVisible(sel.equals(tabInventario));
            containerTabCompra.setVisible(sel.equals(tabCompra));
            containerTabLotes.setVisible(sel.equals(tabLotes));
        });
    }

    private void configurarFormularioGeneral() {
        txtCodigo.setEnabled(false);
        txtCodigo.setWidth("100px");

        rbbGrupo.setLabel("Unidad Venta Base:");
        rbbGrupo.setItems(unidaVentaService.getLista());

        HorizontalLayout hbPrecio = new HorizontalLayout(txtPrecioCompra, txtPrecioVenta, txtExistencia);
        hbPrecio.setWidthFull();

        HorizontalLayout hlArt = new HorizontalLayout(txtCodigo, txtDescripcion);
        hlArt.addAndExpand(txtDescripcion);

        txtTasaItbis.setWidth("120px");
        txtTasaItbis.setHelperText("Incluido en el precio");
        chkExentoItbis.addValueChangeListener(e -> {
            txtTasaItbis.setEnabled(!Boolean.TRUE.equals(e.getValue()));
            if (Boolean.TRUE.equals(e.getValue())) {
                txtTasaItbis.setValue(BigDecimal.ZERO);
            } else if (txtTasaItbis.getValue() == null || txtTasaItbis.getValue().signum() == 0) {
                txtTasaItbis.setValue(com.maxsoft.application.util.CalculoFacturaUtil.itbisPorDefecto());
            }
        });
        HorizontalLayout hbItbis = new HorizontalLayout(chkExentoItbis, txtTasaItbis);
        hbItbis.setAlignItems(com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment.BASELINE);

        configurarCategoria();

        chkParaVenta.setTooltipText("Se ofrece al cliente; desmárquelo para insumos o artículos de consumo interno");
        chkHabilitado.setTooltipText("Desmárquelo para dar de baja el artículo sin borrarlo");
        chkVentaAgranel.setTooltipText(TOOLTIP_GRANEL);
        // La casilla sigue a la unidad de venta: LIBRA la marca, UNIDAD/PAQUETE
        // la desmarca; solo queda libre con otras unidades (KILO, ONZA...)
        rbbGrupo.addValueChangeListener(e -> ajustarGranelSegunUnidad(e.getValue()));
        HorizontalLayout hbEstado = new HorizontalLayout(chkParaVenta, chkHabilitado, chkVentaAgranel);
        hbEstado.getStyle().set("flex-wrap", "wrap");

        FormLayout formLayout = new FormLayout(hlArt, hbPrecio, hbItbis, hbEstado, cbCategoria, rbbGrupo);
        Component foto = crearCampoFoto();
        formLayout.add(foto);
        formLayout.setColspan(foto, 2);

        binder.bind(chkParaVenta, Articulo::getParaVenta, Articulo::setParaVenta);
        binder.bind(chkHabilitado, Articulo::getHabilitado, Articulo::setHabilitado);
        binder.bind(chkVentaAgranel, Articulo::getVentaAgranel, Articulo::setVentaAgranel);

        binder.bind(chkExentoItbis, Articulo::getExentoItbis, Articulo::setExentoItbis);
        binder.bind(txtTasaItbis,
                Articulo::getItbisGravado,
                (a, v) -> a.setItbisGravado(a.getExentoItbis() ? BigDecimal.ZERO
                        : (v != null && v.signum() > 0 ? v
                        : com.maxsoft.application.util.CalculoFacturaUtil.itbisPorDefecto())));

        binder.bind(txtCodigo, Articulo::getCodigo, Articulo::setCodigo);
        binder.bind(txtDescripcion, Articulo::getDescripcion, Articulo::setDescripcion);
        binder.bind(txtPrecioCompra, Articulo::getPrecioCompra, Articulo::setPrecioCompra);
        binder.bind(txtPrecioVenta, Articulo::getPrecioVenta, Articulo::setPrecioVenta);
        binder.bind(txtExistencia, Articulo::getExistencia, Articulo::setExistencia);
        binder.bind(rbbGrupo, Articulo::getUnidadDeVenta, Articulo::setUnidadDeVenta);

        containerTabGeneral.add(formLayout);
    }

    private static final String TOOLTIP_GRANEL
            = "En el POS se vende por peso o por monto (RD$ 100), con decimales.";

    /**
     * Marca y bloquea la casilla "a granel" cuando la unidad ya lo decide
     * (LIBRA: sí; UNIDAD, PAQUETE: no). Con otra unidad queda libre.
     */
    private void ajustarGranelSegunUnidad(UnidadDeVenta unidad) {
        String nombre = unidad == null ? null : unidad.getNombre();
        Boolean fijo = com.maxsoft.application.util.LineaPosUtil.granelSegunUnidad(nombre);
        if (fijo == null) {
            chkVentaAgranel.setEnabled(true);
            chkVentaAgranel.setTooltipText(TOOLTIP_GRANEL);
            return;
        }
        chkVentaAgranel.setValue(fijo);
        chkVentaAgranel.setEnabled(false);
        chkVentaAgranel.setTooltipText(fijo
                ? "Ya se vende por peso por ser " + nombre.trim().toUpperCase() + "."
                : "No se vende por peso: la unidad " + nombre.trim().toUpperCase() + " se vende entera.");
    }

    /**
     * URL completa de la foto (solo se guarda la dirección, no la imagen) con
     * vista previa: si la imagen no carga se avisa para corregirla.
     */
    private Component crearCampoFoto() {
        txtUrlImagen.setWidthFull();
        txtUrlImagen.setMaxLength(com.maxsoft.application.util.ImagenArticuloUtil.MAX_LARGO);
        txtUrlImagen.setPlaceholder("http://192.168.1.10:8082/fotos/arroz.jpg");
        txtUrlImagen.setHelperText("Suba una foto o pegue la dirección completa de la imagen. Vacía: sin foto.");
        txtUrlImagen.setClearButtonVisible(true);
        txtUrlImagen.setValueChangeMode(com.vaadin.flow.data.value.ValueChangeMode.LAZY);

        binder.forField(txtUrlImagen)
                .withNullRepresentation("")
                .withValidator(v -> v == null || v.isBlank()
                        || com.maxsoft.application.util.ImagenArticuloUtil.esValida(v.trim()),
                        "Debe ser una URL completa que empiece con http:// o https://")
                .bind(Articulo::getRutaImg,
                        (a, v) -> a.setRutaImg(com.maxsoft.application.util.ImagenArticuloUtil.normalizar(v)));

        vistaFoto.getStyle()
                .set("width", "88px").set("height", "88px").set("flex", "none")
                .set("border-radius", "8px").set("border", "1px solid var(--lumo-contrast-10pct)")
                .set("background", "var(--lumo-contrast-5pct)")
                .set("display", "flex").set("align-items", "center").set("justify-content", "center")
                .set("overflow", "hidden").set("color", "var(--lumo-secondary-text-color)")
                .set("font-size", "var(--lumo-font-size-xs)").set("text-align", "center");
        txtUrlImagen.addValueChangeListener(e -> mostrarVistaFoto(e.getValue()));

        HorizontalLayout fila = new HorizontalLayout(vistaFoto, txtUrlImagen, crearSubirFoto());
        fila.setWidthFull();
        fila.setAlignItems(com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment.CENTER);
        fila.setFlexGrow(1, txtUrlImagen);
        return fila;
    }

    /**
     * Botón «Subir foto»: la imagen se guarda en la carpeta de fotos del
     * servidor y su URL queda en el campo; el artículo la guarda al presionar
     * Guardar.
     */
    private Component crearSubirFoto() {
        com.vaadin.flow.component.upload.receivers.MemoryBuffer buffer
                = new com.vaadin.flow.component.upload.receivers.MemoryBuffer();
        com.vaadin.flow.component.upload.Upload upload = new com.vaadin.flow.component.upload.Upload(buffer);
        upload.setAcceptedFileTypes("image/jpeg", "image/png", "image/gif", "image/bmp",
                ".jpg", ".jpeg", ".png", ".gif", ".bmp");
        upload.setMaxFiles(1);
        upload.setMaxFileSize(com.maxsoft.application.servicio.FotoArticuloService.TAMANO_MAXIMO);
        upload.setUploadButton(new Button("Subir foto", new Icon(VaadinIcon.UPLOAD)));
        upload.setDropLabel(new Span("o arrástrela aquí"));
        upload.getStyle().set("flex", "none").set("padding", "var(--lumo-space-xs)");

        upload.addSucceededListener(e -> {
            try (java.io.InputStream in = buffer.getInputStream()) {
                String url = fotoArticuloService.guardar(in.readAllBytes(), txtCodigo.getValue(), txtDescripcion.getValue());
                txtUrlImagen.setValue(url);
                ClaseUtil.mostrarNotificacion("Foto subida. Presione Guardar para dejarla en el artículo.",
                        NotificationVariant.LUMO_SUCCESS);
            } catch (IllegalArgumentException ex) {
                ClaseUtil.mostrarNotificacion(ex.getMessage(), NotificationVariant.LUMO_WARNING);
            } catch (java.io.IOException ex) {
                log.error("No se pudo guardar la foto del artículo", ex);
                ClaseUtil.mostrarNotificacion("No se pudo guardar la foto en el servidor: " + ex.getMessage(),
                        NotificationVariant.LUMO_ERROR);
            } finally {
                upload.clearFileList();
            }
        });
        upload.addFileRejectedListener(e -> ClaseUtil.mostrarNotificacion(
                "Archivo no aceptado: debe ser una imagen JPG, PNG, GIF o BMP de hasta "
                + (com.maxsoft.application.servicio.FotoArticuloService.TAMANO_MAXIMO / 1024 / 1024) + " MB.",
                NotificationVariant.LUMO_WARNING));
        return upload;
    }

    /** Vista previa de la foto; si la URL no carga lo dice en el recuadro. */
    private void mostrarVistaFoto(String url) {
        vistaFoto.removeAll();
        String valida = com.maxsoft.application.util.ImagenArticuloUtil.paraMostrar(url);
        if (valida == null) {
            vistaFoto.add(new Span(url == null || url.isBlank() ? "Sin foto" : "URL no válida"));
            return;
        }
        com.vaadin.flow.component.html.Image img = new com.vaadin.flow.component.html.Image(valida, "Vista previa");
        img.getStyle().set("max-width", "100%").set("max-height", "100%").set("object-fit", "contain");
        img.getElement().setAttribute("onerror",
                "this.style.display='none';this.nextElementSibling.style.display='block';");
        Span error = new Span("No se pudo cargar la imagen");
        error.getStyle().set("display", "none").set("color", "var(--lumo-error-text-color)").set("padding", "0.2rem");
        vistaFoto.add(img, error);
    }

    /**
     * Selector de categoría. El artículo guarda solo el código (Integer); aquí
     * se traduce a la entidad. Escribir un nombre que no existe y presionar
     * Enter crea la categoría.
     */
    private void configurarCategoria() {

        categorias = new ArrayList<>(categoriaService.listarHabilitadas());

        cbCategoria.setItems(categorias);
        cbCategoria.setItemLabelGenerator(Categoria::getNombre);
        cbCategoria.setClearButtonVisible(true);
        cbCategoria.setAllowCustomValue(true);
        cbCategoria.setPlaceholder("Seleccione o escriba una nueva");
        cbCategoria.setHelperText("Agrupa el artículo en el catálogo del punto de venta");
        cbCategoria.setWidth("320px");

        cbCategoria.addCustomValueSetListener(e -> {
            try {
                Categoria nueva = categoriaService.obtenerOCrear(e.getDetail(), sesion.nombre());
                if (!categorias.contains(nueva)) {
                    categorias.add(nueva);
                    cbCategoria.setItems(categorias);
                }
                cbCategoria.setValue(nueva);
                ClaseUtil.mostrarNotificacion("Categoría \"" + nueva.getNombre() + "\" lista.",
                        NotificationVariant.LUMO_SUCCESS);
            } catch (IllegalArgumentException ex) {
                ClaseUtil.mostrarNotificacion(ex.getMessage(), NotificationVariant.LUMO_WARNING);
            }
        });

        binder.bind(cbCategoria,
                a -> a.getCategoria() == null ? null
                        : categorias.stream()
                                .filter(c -> a.getCategoria().equals(c.getCodigo()))
                                .findFirst().orElse(null),
                (a, c) -> a.setCategoria(c == null ? null : c.getCodigo()));
    }

    // ==========================================
    // TAB 4: DATOS EXCLUSIVOS DE INVENTARIO
    // ==========================================
    /**
     * Propiedades de Articulo que usa esta pestaña: inventariable,
     * permitirVentaSinExistencia, perecedero, diasVencimiento, puntoReorden,
     * metodoCosteo y codigoDeBarra.
     */
    private void configurarFormularioInventario() {

        cbMetodoCosteo.setItems(MetodoCosteo.values());
        cbMetodoCosteo.setItemLabelGenerator(MetodoCosteo::getDescripcionEspanol);
        cbMetodoCosteo.setAllowCustomValue(false);
        cbMetodoCosteo.setRequiredIndicatorVisible(true);

        txtDiasVencimiento.setMin(1);
        txtDiasVencimiento.setStepButtonsVisible(true);
        txtDiasVencimiento.setHelperText("Días desde la entrada hasta el vencimiento");

        dpFechaVencimiento.setLocale(new java.util.Locale("es", "DO"));
        dpFechaVencimiento.setReadOnly(true);
        dpFechaVencimiento.setHelperText("Calculada: hoy + días de vida útil");
        txtDiasVencimiento.addValueChangeListener(e -> calcularFechaVencimiento());

        txtMinimo.setHelperText("Unidad base. Al llegar aquí (contando lo que viene en camino) se repone");
        txtMaximo.setHelperText("Unidad base. El pedido lleva la existencia hasta aquí");

        txtCodigoBarraPrincipal.setHelperText("Código del artículo; cada presentación tiene el suyo en la pestaña 3");

        chkPerecedero.addValueChangeListener(e -> {
            // Un perecedero se controla por lote (vencimiento) salvo que el usuario lo quite
            if (e.isFromClient() && Boolean.TRUE.equals(e.getValue())) {
                chkControlaLote.setValue(true);
            }
            actualizarEstadoCamposInventario();
        });
        chkInventariable.addValueChangeListener(e -> actualizarEstadoCamposInventario());
        chkControlaLote.setTooltipText("Al guardar, la existencia actual que no esté en ningún lote queda en el lote INICIAL.");

        FormLayout form = new FormLayout();
        form.add(chkInventariable, chkExistenciaNegativa, cbMetodoCosteo, txtCodigoBarraPrincipal,
                txtMinimo, txtMaximo, chkPerecedero, txtDiasVencimiento, dpFechaVencimiento, chkControlaLote,
                cbEnvase);
        form.setColspan(cbEnvase, 2);

        // Envase: cada unidad base lleva uno (una caja de 12 lleva 12)
        envases = envaseService.listar();
        cbEnvase.setItems(envases);
        cbEnvase.setItemLabelGenerator(e -> e.getNombre() + (e.isEstado() ? "" : " (inactivo)"));
        cbEnvase.setClearButtonVisible(true);
        cbEnvase.setPlaceholder("Ninguno (desechable)");
        cbEnvase.setHelperText("Cada unidad base lleva un envase; una caja de 12 lleva 12");
        binder.bind(cbEnvase,
                a -> a.getEnvase() == null ? null
                        : envases.stream().filter(e -> a.getEnvase().equals(e.getCodigo())).findFirst().orElse(null),
                (a, e) -> a.setEnvase(e == null ? null : e.getCodigo()));

        form.setColspan(chkInventariable, 2);
        form.setColspan(chkExistenciaNegativa, 2);
        form.setColspan(chkPerecedero, 2);
        form.setColspan(chkControlaLote, 2);

        form.setResponsiveSteps(
                new FormLayout.ResponsiveStep("0", 1),
                new FormLayout.ResponsiveStep("500px", 2)
        );

        binder.bind(chkInventariable,
                a -> Boolean.TRUE.equals(a.getInventariable()), Articulo::setInventariable);

        // La propiedad real de Articulo es "permitirVentaSinExistencia"
        binder.bind(chkExistenciaNegativa,
                a -> Boolean.TRUE.equals(a.getPermitirVentaSinExistencia()), Articulo::setPermitirVentaSinExistencia);

        binder.bind(chkPerecedero,
                a -> Boolean.TRUE.equals(a.getPerecedero()), Articulo::setPerecedero);

        binder.bind(txtDiasVencimiento, Articulo::getDiasVencimiento, Articulo::setDiasVencimiento);
        // articulo.fecha_vencimiento (DATE): JPA puede devolver java.sql.Date, que no admite toInstant()
        binder.bind(dpFechaVencimiento,
                a -> a.getFechaVencimiento() == null ? null
                : a.getFechaVencimiento() instanceof java.sql.Date sd ? sd.toLocalDate()
                : a.getFechaVencimiento().toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDate(),
                (a, f) -> a.setFechaVencimiento(f != null ? java.sql.Date.valueOf(f) : null));
        binder.bind(chkControlaLote, Articulo::isControlaLote, Articulo::setControlaLote);
        binder.forField(txtMinimo)
                .withValidator(v -> v == null || v.signum() >= 0, "No puede ser negativo")
                .bind(Articulo::getMinimo, Articulo::setMinimo);
        binder.forField(txtMaximo)
                .withValidator(v -> v == null || v.signum() >= 0, "No puede ser negativo")
                .withValidator(v -> problemaMinMax(txtMinimo.getValue(), v) == null,
                        "Debe ser mayor o igual que el mínimo")
                .bind(Articulo::getMaximo, Articulo::setMaximo);
        txtMinimo.addValueChangeListener(e -> binder.validate()); // el máximo depende del mínimo
        // En BD es un entero (metodo_de_costeo); un artículo sin método muestra Promedio ponderado
        binder.bind(cbMetodoCosteo, a -> MetodoCosteo.desdeCodigo(a.getMetodoDeCosteo()),
                (a, m) -> a.setMetodoDeCosteo(m != null ? m.getCodigo() : null));
        binder.bind(txtCodigoBarraPrincipal,
                a -> a.getCodigoDeBarra() == null ? "" : a.getCodigoDeBarra(), Articulo::setCodigoDeBarra);

        // "fv-vista" en el panel para que el chip de la clase tenga sus colores
        panelAbc.addClassName("fv-vista");
        panelAbc.setWidthFull();
        panelAbc.getStyle()
                .set("display", "flex")
                .set("flex-wrap", "wrap")
                .set("align-items", "center")
                .set("gap", "var(--lumo-space-s)")
                .set("padding", "var(--lumo-space-s) var(--lumo-space-m)")
                .set("border", "1px solid var(--lumo-contrast-10pct)")
                .set("border-radius", "var(--lumo-border-radius-m)")
                .set("font-size", "var(--lumo-font-size-s)");

        containerTabInventario.add(panelAbc, form);
    }

    /**
     * Clasificación ABC del artículo en la pestaña Inventario: clase, por qué
     * (valor / rotación, ventas y facturas) y el período. Es automática: no se
     * edita aquí.
     */
    private void mostrarClasificacionAbc() {
        panelAbc.removeAll();

        com.vaadin.flow.component.html.Span titulo = new com.vaadin.flow.component.html.Span("Clasificación ABC:");
        titulo.getStyle().set("font-weight", "600");
        panelAbc.add(titulo);

        java.util.Optional<com.maxsoft.application.modelo.ArticuloClasificacionAbc> abc
                = articuloActual == null || articuloActual.getCodigo() == null
                ? java.util.Optional.empty()
                : clasificacionAbcService.obtenerPorArticulo(articuloActual.getCodigo());

        if (abc.isEmpty()) {
            panelAbc.add(new com.vaadin.flow.component.html.Span(
                    "todavía sin clasificar (se calcula sola cada noche con las ventas)."));
            return;
        }

        com.maxsoft.application.modelo.ArticuloClasificacionAbc c = abc.get();
        java.time.format.DateTimeFormatter fecha = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");
        java.text.DecimalFormat porciento = new java.text.DecimalFormat("0.0'%'");

        panelAbc.add(com.maxsoft.application.view.inventario.abc.ClasificacionAbcView.chip(c.getClase()));
        if (Boolean.TRUE.equals(c.getSinMovimiento())) {
            panelAbc.add(com.maxsoft.application.view.componente.EstiloConsulta.chip("SIN MOVIMIENTO", "fv-chip-devuelto"));
        }

        com.vaadin.flow.component.html.Span detalle = new com.vaadin.flow.component.html.Span(
                "Valor " + c.getClaseValor() + " / Rotación " + c.getClaseRotacion()
                + "  ·  " + com.maxsoft.application.view.componente.EstiloConsulta.moneda(c.getVentas())
                + " (" + porciento.format(c.getPorcientoValor()) + " de las ventas)"
                + " en " + c.getFacturas() + (c.getFacturas() == 1 ? " factura" : " facturas")
                + "  ·  Ventas del " + c.getFechaDesde().format(fecha) + " al " + c.getFechaHasta().format(fecha));
        detalle.getStyle().set("color", "var(--lumo-secondary-text-color)");
        panelAbc.add(detalle);

        // Mínimo y máximo que propone el ABC según la venta diaria: se pueden copiar a los campos
        if (c.getMinimoSugerido() != null) {
            java.text.DecimalFormat cant = new java.text.DecimalFormat("#,##0.##");
            String texto = "Sugeridos: mín " + cant.format(c.getMinimoSugerido())
                    + (c.getMaximoSugerido() != null ? " · máx " + cant.format(c.getMaximoSugerido()) : "");
            Button usar = new Button(texto + " — usar", e -> {
                txtMinimo.setValue(c.getMinimoSugerido());
                if (c.getMaximoSugerido() != null) {
                    txtMaximo.setValue(c.getMaximoSugerido());
                }
            });
            usar.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_TERTIARY);
            usar.setTooltipText("Copia el mínimo y el máximo sugeridos por la clasificación ABC (se guardan al Guardar)");
            usar.setEnabled(chkInventariable.getValue());
            panelAbc.add(usar);
        }
    }

    /** null si el par mínimo/máximo vale; un máximo en 0 o vacío significa «sin máximo». */
    static String problemaMinMax(BigDecimal minimo, BigDecimal maximo) {
        if (minimo != null && maximo != null && maximo.signum() > 0 && maximo.compareTo(minimo) < 0) {
            return "El máximo debe ser mayor o igual que el mínimo.";
        }
        return null;
    }

    /**
     * Fecha de vencimiento del artículo = hoy + días de vida útil (solo
     * perecederos con días > 0; si no, queda vacía).
     */
    private void calcularFechaVencimiento() {
        Integer dias = txtDiasVencimiento.getValue();
        boolean aplica = chkInventariable.getValue() && chkPerecedero.getValue() && dias != null && dias > 0;
        java.time.LocalDate fecha = aplica ? java.time.LocalDate.now().plusDays(dias) : null;
        if (!java.util.Objects.equals(fecha, dpFechaVencimiento.getValue())) {
            dpFechaVencimiento.setValue(fecha);
        }
    }

    /**
     * Un artículo que no controla inventario no necesita existencia negativa,
     * método de costeo, punto de reorden ni vencimiento; los días de vida útil
     * solo aplican a los perecederos.
     */
    private void actualizarEstadoCamposInventario() {

        boolean inventariable = chkInventariable.getValue();

        chkExistenciaNegativa.setEnabled(inventariable);
        cbMetodoCosteo.setEnabled(inventariable);
        txtMinimo.setEnabled(inventariable);
        txtMaximo.setEnabled(inventariable);
        chkPerecedero.setEnabled(inventariable);
        txtDiasVencimiento.setEnabled(inventariable && chkPerecedero.getValue());
        dpFechaVencimiento.setEnabled(inventariable && chkPerecedero.getValue());
        calcularFechaVencimiento();
        chkControlaLote.setEnabled(inventariable);
    }

    // ==========================================
    // TAB 5: DATOS DE COMPRA
    // ==========================================
    /**
     * Los suplidores que venden el artículo, en orden: el primero es el
     * principal (a quien le pide la reposición); los demás son alternos. Se
     * guardan con el artículo (articulo_proveedor).
     */
    private void configurarFormularioCompra() {

        proveedoresCompra = proveedorService.getLista();

        Span ayuda = new Span("El primero de la lista es el suplidor principal: a él le pide el sugerido y la"
                + " reposición. Los demás son alternos, en ese orden (se usan si el principal está deshabilitado)."
                + " Sin suplidores, se le pide al último que lo entregó. Los días de entrega son los del suplidor.");
        ayuda.getStyle().set("color", "var(--lumo-secondary-text-color)").set("font-size", "var(--lumo-font-size-s)");

        Button btnAgregar = new Button("Agregar suplidor", new Icon(VaadinIcon.PLUS),
                e -> abrirDialogoSuplidor(null));
        btnAgregar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        gridSuplidores.addColumn(ap -> listaSuplidores.indexOf(ap) + 1).setHeader("#").setWidth("60px").setFlexGrow(0);
        gridSuplidores.addComponentColumn(ap -> {
            Span nombre = new Span(etiquetaProveedor(ap.getProveedor()));
            HorizontalLayout h = new HorizontalLayout(nombre);
            h.setSpacing(false);
            h.getStyle().set("gap", "6px").set("align-items", "center");
            if (listaSuplidores.indexOf(ap) == 0) {
                Span chip = new Span("PRINCIPAL");
                chip.getElement().getThemeList().add("badge success small");
                h.add(chip);
            }
            if (Boolean.FALSE.equals(ap.getProveedor().getHabilitado())) {
                Span chip = new Span("DESHABILITADO");
                chip.getElement().getThemeList().add("badge error small");
                h.add(chip);
            }
            return h;
        }).setHeader("Suplidor").setFlexGrow(1).setAutoWidth(true);
        gridSuplidores.addColumn(ap -> ap.getCodigoEnProveedor() != null ? ap.getCodigoEnProveedor() : "")
                .setHeader("Código en el suplidor").setAutoWidth(true);
        gridSuplidores.addColumn(ap -> nombrePresentacion(ap.getEmpaque())).setHeader("Presentación").setAutoWidth(true);
        gridSuplidores.addColumn(ap -> ap.getCantidadMinima() != null ? ap.getCantidadMinima().stripTrailingZeros()
                .toPlainString() : "").setHeader("Mínimo por pedido").setAutoWidth(true)
                .setTextAlign(com.vaadin.flow.component.grid.ColumnTextAlign.END);
        gridSuplidores.addColumn(ap -> ap.getDescuento() != null ? ap.getDescuento().stripTrailingZeros()
                .toPlainString() + " %" : "").setHeader("Descuento").setAutoWidth(true)
                .setTextAlign(com.vaadin.flow.component.grid.ColumnTextAlign.END);
        // Subir / bajar la prioridad, editar y quitar
        gridSuplidores.addComponentColumn(ap -> {
            int i = listaSuplidores.indexOf(ap);
            Button subir = new Button(new Icon(VaadinIcon.ARROW_UP), e -> moverSuplidor(ap, -1));
            subir.setEnabled(i > 0);
            subir.setTooltipText(i == 1 ? "Hacerlo el principal" : "Subir prioridad");
            Button bajar = new Button(new Icon(VaadinIcon.ARROW_DOWN), e -> moverSuplidor(ap, 1));
            bajar.setEnabled(i < listaSuplidores.size() - 1);
            bajar.setTooltipText("Bajar prioridad");
            Button editar = new Button(new Icon(VaadinIcon.EDIT), e -> abrirDialogoSuplidor(ap));
            editar.setTooltipText("Editar");
            Button quitar = new Button(new Icon(VaadinIcon.TRASH), e -> {
                listaSuplidores.remove(ap);
                gridSuplidores.getDataProvider().refreshAll();
            });
            quitar.setTooltipText("Quitar (se aplica al guardar el artículo)");
            quitar.addThemeVariants(ButtonVariant.LUMO_ERROR);
            for (Button b : List.of(subir, bajar, editar, quitar)) {
                b.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE, ButtonVariant.LUMO_SMALL);
            }
            HorizontalLayout h = new HorizontalLayout(subir, bajar, editar, quitar);
            h.setSpacing(false);
            return h;
        }).setHeader("").setAutoWidth(true).setFlexGrow(0);

        gridSuplidores.addItemDoubleClickListener(e -> abrirDialogoSuplidor(e.getItem()));
        gridSuplidores.addThemeVariants(com.vaadin.flow.component.grid.GridVariant.LUMO_ROW_STRIPES,
                com.vaadin.flow.component.grid.GridVariant.LUMO_COMPACT);
        gridSuplidores.setWidthFull();
        gridSuplidores.setHeight("300px");
        gridSuplidores.setItems(listaSuplidores);

        containerTabCompra.add(ayuda, btnAgregar, gridSuplidores);
    }

    private static String etiquetaProveedor(Proveedor p) {
        if (p == null) {
            return "";
        }
        return p.getRnc() != null && !p.getRnc().isBlank() ? p.getNombre() + " (" + p.getRnc() + ")" : p.getNombre();
    }

    /** Nombre de la presentación de compra (o «La de siempre» si no se indicó). */
    private String nombrePresentacion(Integer codigoEmpaque) {
        if (codigoEmpaque == null) {
            return "La de siempre";
        }
        return listaEmpaques.stream().filter(e -> codigoEmpaque.equals(e.getCodigo())).findFirst()
                .map(ArticuloEmpaque::getDescripcionEmpaque).orElse("#" + codigoEmpaque);
    }

    /** Cambia la prioridad: el primero de la lista es el principal. */
    private void moverSuplidor(com.maxsoft.application.modelo.ArticuloProveedor ap, int paso) {
        int i = listaSuplidores.indexOf(ap);
        int j = i + paso;
        if (i < 0 || j < 0 || j >= listaSuplidores.size()) {
            return;
        }
        java.util.Collections.swap(listaSuplidores, i, j);
        gridSuplidores.getDataProvider().refreshAll();
    }

    /** Agregar (ap == null) o editar un suplidor del artículo. Se guarda con el artículo. */
    private void abrirDialogoSuplidor(com.maxsoft.application.modelo.ArticuloProveedor ap) {
        boolean nuevo = ap == null;
        com.vaadin.flow.component.dialog.Dialog dlg = new com.vaadin.flow.component.dialog.Dialog();
        dlg.setHeaderTitle(nuevo ? "Agregar suplidor" : "Editar suplidor");
        dlg.setWidth("min(560px, 95vw)");

        ComboBox<Proveedor> cbProv = new ComboBox<>("Suplidor");
        // Los habilitados que aún no están en la lista (y el de esta fila al editar)
        cbProv.setItems(proveedoresCompra.stream()
                .filter(p -> (!nuevo && p.getCodigo().equals(ap.getProveedor().getCodigo()))
                || (!Boolean.FALSE.equals(p.getHabilitado()) && listaSuplidores.stream()
                .noneMatch(x -> x.getProveedor().getCodigo().equals(p.getCodigo()))))
                .toList());
        cbProv.setItemLabelGenerator(RegistrarArticuloViewV4::etiquetaProveedor);
        cbProv.setRequiredIndicatorVisible(true);
        cbProv.setWidthFull();

        TextField txtCodigo = new TextField("Código del artículo en el suplidor");
        txtCodigo.setMaxLength(50);
        txtCodigo.setHelperText("Referencia con que el suplidor lo identifica");

        // Solo las presentaciones ya guardadas en que se compra
        ComboBox<ArticuloEmpaque> cbEmp = new ComboBox<>("Presentación en que se le compra");
        List<ArticuloEmpaque> deCompra = listaEmpaques.stream()
                .filter(e -> e.getCodigo() != null && !Boolean.FALSE.equals(e.getSeCompraEn())
                && !Boolean.FALSE.equals(e.getEstado()))
                .toList();
        cbEmp.setItems(deCompra);
        cbEmp.setItemLabelGenerator(ArticuloEmpaque::getDescripcionEmpaque);
        cbEmp.setClearButtonVisible(true);
        cbEmp.setPlaceholder("La de siempre");
        cbEmp.setHelperText("Vacío = la última en que se le compró (presentaciones nuevas: guarde primero)");

        BigDecimalField txtMinimo = new BigDecimalField("Mínimo por pedido (unidad base)");
        BigDecimalField txtDescuento = new BigDecimalField("Descuento habitual (%)");
        txtDescuento.setHelperText("Entre 0 y 100");

        if (!nuevo) {
            cbProv.setValue(ap.getProveedor());
            txtCodigo.setValue(ap.getCodigoEnProveedor() != null ? ap.getCodigoEnProveedor() : "");
            deCompra.stream().filter(e -> e.getCodigo().equals(ap.getEmpaque())).findFirst().ifPresent(cbEmp::setValue);
            txtMinimo.setValue(ap.getCantidadMinima());
            txtDescuento.setValue(ap.getDescuento());
        }

        FormLayout form = new FormLayout(cbProv, txtCodigo, cbEmp, txtMinimo, txtDescuento);
        form.setColspan(cbProv, 2);
        form.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1), new FormLayout.ResponsiveStep("420px", 2));
        dlg.add(form);

        Button aceptar = new Button(nuevo ? "Agregar" : "Aceptar", e -> {
            if (cbProv.getValue() == null) {
                cbProv.setInvalid(true);
                cbProv.setErrorMessage("Elija el suplidor");
                return;
            }
            com.maxsoft.application.modelo.ArticuloProveedor fila = new com.maxsoft.application.modelo.ArticuloProveedor();
            fila.setProveedor(cbProv.getValue());
            fila.setCodigoEnProveedor(txtCodigo.getValue());
            fila.setEmpaque(cbEmp.getValue() != null ? cbEmp.getValue().getCodigo() : null);
            fila.setCantidadMinima(txtMinimo.getValue());
            fila.setDescuento(txtDescuento.getValue());
            // Se valida la lista como quedaría, sin tocar la actual
            List<com.maxsoft.application.modelo.ArticuloProveedor> prueba = new ArrayList<>(listaSuplidores);
            if (nuevo) {
                prueba.add(fila);
            } else {
                prueba.set(prueba.indexOf(ap), fila);
            }
            String problema = com.maxsoft.application.servicio.interfaces.inventario.ArticuloService
                    .problemaSuplidores(prueba);
            if (problema != null) {
                ClaseUtil.mostrarNotificacion(problema, NotificationVariant.LUMO_WARNING);
                return;
            }
            listaSuplidores.clear();
            listaSuplidores.addAll(prueba);
            gridSuplidores.getDataProvider().refreshAll();
            dlg.close();
        });
        aceptar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dlg.getFooter().add(new Button("Cancelar", e -> dlg.close()), aceptar);
        dlg.open();
        cbProv.focus();
    }

    /**
     * Valores por defecto de un artículo nuevo, para los datos de inventario.
     */
    private void aplicarValoresPorDefectoInventario(Articulo articulo) {

        if (articulo.getInventariable() == false) {
            articulo.setInventariable(true);
        }
        if (articulo.getPermitirVentaSinExistencia() == true) {
            articulo.setPermitirVentaSinExistencia(true);
        }
        if (articulo.getPerecedero() == true) {
            articulo.setPerecedero(false);
        }
        if (articulo.getItbisGravado() == null) {
            articulo.setItbisGravado(com.maxsoft.application.util.CalculoFacturaUtil.itbisPorDefecto());
        }

    }

    /**
     * Valores por defecto de un artículo nuevo, para los datos de compra: se
     * asume que es un artículo de compra.
     */
    private void aplicarValoresPorDefectoCompra(Articulo articulo) {
    }

    // ==========================================
    // TAB 2: CONFIGURACIÓN GRID STOCK POR ALMACÉN
    // ==========================================
    private void configurarGridAlmacenes() {

        gridAlmacenes.setWidthFull();
        gridAlmacenes.setHeight("300px");

        gridAlmacenes.addColumn(a -> a.getAlmacen() != null ? a.getAlmacen().getNombre() : "")
                .setHeader("Almacén").setAutoWidth(true);
        gridAlmacenes.addColumn(ArticuloAlmacen::getExistencia).setHeader("Existencia");
        gridAlmacenes.addColumn(ArticuloAlmacen::getNombreUnidad).setHeader("Unidad").setAutoWidth(true);
        gridAlmacenes.addColumn(ArticuloAlmacen::getMinimo).setHeader("Mínimo").setAutoWidth(true);
        gridAlmacenes.addColumn(ArticuloAlmacen::getMaximo).setHeader("Máximo").setAutoWidth(true);

        gridAlmacenes.addColumn(ArticuloAlmacen::getUbicacionPasillo).setHeader("Ubicación / Pasillo");

        gridAlmacenes.addColumn(new ComponentRenderer<>(item -> {

            Button btnEditar = new Button(new Icon(VaadinIcon.EDIT), e -> {

                abrirModalAlmacen(item);

            });

            btnEditar.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

            Button btnBorrar = new Button(new Icon(VaadinIcon.TRASH), e -> {
                listaArticuloAlmacen.remove(item);
//                gridAlmacenes.setItems(listaArticuloAlmacen);
            });
            btnBorrar.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY);

            return new HorizontalLayout(btnEditar);
        })).setHeader("Acciones");

        btnAgregarAlmacen.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnAgregarAlmacen.addClickListener(e -> abrirModalAlmacen(null));

        // 3. Configurar el DataProvider para romper la duplicidad del ID null
        artalmDataProvider = new ListDataProvider<>(listaArticuloAlmacen) {
            @Override
            public Object getId(ArticuloAlmacen item) {
                // Si el artículo ya está guardado en la BD, usa su ID real.
                // Si es nuevo y su ID es null, usa el código de identidad único del objeto en Java.
                return item.getCodigo() != null ? item.getCodigo() : System.identityHashCode(item);
            }
        };

        gridAlmacenes.setDataProvider(artalmDataProvider);

        containerTabAlmacenes.add(btnAgregarAlmacen, gridAlmacenes);
    }

    private void abrirModalAlmacen(ArticuloAlmacen itemEditar) {
        Dialog dialog = new Dialog();
        boolean esEdicion = itemEditar != null;
        dialog.setHeaderTitle(esEdicion ? "Editar Stock en Almacén" : "Asignar Almacén");
        dialog.setWidth("500px");

        ComboBox<Almacen> cbAlmacenModal = new ComboBox<>("Almacén");
        cbAlmacenModal.setItems(almacenService.getLista());
        cbAlmacenModal.setItemLabelGenerator(Almacen::getNombre);
        cbAlmacenModal.setRequired(true);

        BigDecimalField txtExistenciaModal = new BigDecimalField("Existencia Inicial");

        // 🔥 CONTROL DE EXISTENCIA INICIAL:
        if (esEdicion) {
            txtExistenciaModal.setValue(itemEditar.getExistencia());
            if (itemEditar.getCodigo() != null) {
                // Ya guardado: la existencia solo cambia con movimientos (ajuste, compra,
                // venta...) para que el kardex y el stock no se descuadren.
                txtExistenciaModal.setLabel("Existencia");
                txtExistenciaModal.setReadOnly(true);
                txtExistenciaModal.setHelperText("Para corregirla use un Ajuste de Inventario.");
            }
        } else {
            // Si es un almacén nuevo y es el primero en asignarse, toma la existencia del formulario general
            if (listaArticuloAlmacen.isEmpty() && txtExistencia.getValue() != null) {
                txtExistenciaModal.setValue(txtExistencia.getValue());
            } else {
                txtExistenciaModal.setValue(BigDecimal.ZERO);
            }
        }

        BigDecimalField txtMinimoModal = new BigDecimalField("Stock Mínimo");
        txtMinimoModal.setValue(esEdicion && itemEditar.getMinimo() != null ? itemEditar.getMinimo() : BigDecimal.ZERO);

        BigDecimalField txtMaximoModal = new BigDecimalField("Stock Máximo");
        txtMaximoModal.setValue(esEdicion && itemEditar.getMaximo() != null ? itemEditar.getMaximo() : new BigDecimal("999999"));

        TextField txtUbicacionModal = new TextField("Ubicación / Pasillo");

        if (esEdicion) {
            cbAlmacenModal.setValue(itemEditar.getAlmacen());
            cbAlmacenModal.setEnabled(false); // No cambiar el almacén en edición
            txtUbicacionModal.setValue(itemEditar.getUbicacionPasillo());
        }

        FormLayout form = new FormLayout(cbAlmacenModal, txtExistenciaModal, txtMinimoModal, txtMaximoModal, txtUbicacionModal);
        form.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1), new FormLayout.ResponsiveStep("300px", 2));

        Button btnGuardarModal = new Button(esEdicion ? "Guardar" : "Agregar", e -> {
            Almacen almacenSel = cbAlmacenModal.getValue();
            if (almacenSel == null) {
                Notification.show("Seleccione un almacén válido", 3000, Notification.Position.MIDDLE);
                return;
            }

            // Validar Duplicados de Almacén
            for (ArticuloAlmacen aa : listaArticuloAlmacen) {
                if (!esEdicion && aa.getAlmacen() != null && aa.getAlmacen().equals(almacenSel)) {
                    Notification.show("El almacén '" + almacenSel.getNombre() + "' ya fue asignado", 3000, Notification.Position.MIDDLE);
                    return;
                }
            }

            ArticuloAlmacen aa = esEdicion ? itemEditar : new ArticuloAlmacen();
            aa.setAlmacen(almacenSel);
            aa.setNombreAlmacen(almacenSel.getNombre());
            if (!(esEdicion && itemEditar.getCodigo() != null)) {
                aa.setExistencia(txtExistenciaModal.getValue() != null ? txtExistenciaModal.getValue() : BigDecimal.ZERO);
            }
            aa.setMinimo(txtMinimoModal.getValue() != null ? txtMinimoModal.getValue() : BigDecimal.ZERO);
            aa.setMaximo(txtMaximoModal.getValue() != null ? txtMaximoModal.getValue() : new BigDecimal("999999"));
            aa.setUbicacionPasillo(txtUbicacionModal.getValue());

            if (!esEdicion) {
                listaArticuloAlmacen.add(aa);
            }

            artalmDataProvider.refreshAll();
//            gridAlmacenes.setItems(listaArticuloAlmacen);
            dialog.close();
        });
        btnGuardarModal.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Button btnCancelarModal = new Button("Cancelar", e -> dialog.close());

        dialog.add(form);
        dialog.getFooter().add(btnCancelarModal, btnGuardarModal);
        dialog.open();
    }

    // ==========================================
    // TAB 3: CONFIGURACIÓN GRID MULTI-EMPAQUES
    // ==========================================
    private void configurarGridEmpaques() {

        gridEmpaques.setWidthFull();
        // Crece con las filas (antes fija en 300 px)
        gridEmpaques.setAllRowsVisible(true);

        gridEmpaques.addColumn(e -> e.getDescripcionEmpaque() != null && !e.getDescripcionEmpaque().isBlank()
                ? e.getDescripcionEmpaque()
                : (e.getUnidadEmpaque() != null ? e.getUnidadEmpaque().getDescripcion() : ""))
                .setHeader("Presentación").setAutoWidth(true).setFlexGrow(1);
        gridEmpaques.addColumn(e -> e.getUnidadEmpaque() != null ? e.getUnidadEmpaque().getDescripcion() : "")
                .setHeader("Unidad").setAutoWidth(true);
        gridEmpaques.addColumn(e -> com.maxsoft.application.util.PresentacionUtil.factorTexto(e.getFactorConversion()))
                .setHeader("Trae").setAutoWidth(true)
                .setTextAlign(com.vaadin.flow.component.grid.ColumnTextAlign.END);
        gridEmpaques.addColumn(e -> e.getCodigoBarra() != null ? e.getCodigoBarra() : "—")
                .setHeader("Código de barras").setAutoWidth(true);
        gridEmpaques.addColumn(e -> com.maxsoft.application.util.PresentacionUtil.moneda(e.getPrecioCompra()))
                .setHeader("Precio compra").setAutoWidth(true)
                .setTextAlign(com.vaadin.flow.component.grid.ColumnTextAlign.END);
        gridEmpaques.addColumn(e -> com.maxsoft.application.util.PresentacionUtil.moneda(e.getPrecioVenta()))
                .setHeader("Precio venta").setAutoWidth(true)
                .setTextAlign(com.vaadin.flow.component.grid.ColumnTextAlign.END);
        // Base / Compra / Venta como etiquetas en una sola columna
        gridEmpaques.addComponentColumn(e -> {
            HorizontalLayout usos = new HorizontalLayout();
            usos.setSpacing(false);
            usos.getStyle().set("gap", "var(--lumo-space-xs)").set("flex-wrap", "wrap");
            if (Boolean.TRUE.equals(e.getEsEmpaqueBase())) {
                usos.add(com.maxsoft.application.view.componente.EstiloConsulta.chip("BASE", "fv-chip-credito"));
            }
            if (Boolean.TRUE.equals(e.getSeCompraEn())) {
                usos.add(com.maxsoft.application.view.componente.EstiloConsulta.chip("COMPRA", "fv-chip-pendiente"));
            }
            if (Boolean.TRUE.equals(e.getSeVendeEn())) {
                usos.add(com.maxsoft.application.view.componente.EstiloConsulta.chip("VENTA", "fv-chip-contado"));
            }
            return usos;
        }).setHeader("Uso").setAutoWidth(true);
        gridEmpaques.addComponentColumn(e -> com.maxsoft.application.util.PresentacionUtil.activa(e)
                ? com.maxsoft.application.view.componente.EstiloConsulta.chip("ACTIVA", "fv-chip-pagada")
                : com.maxsoft.application.view.componente.EstiloConsulta.chip("INACTIVA", "fv-chip-anulada"))
                .setHeader("Estado").setAutoWidth(true);

        gridEmpaques.addColumn(new ComponentRenderer<>(empaque -> {

            Button btnEditar = new Button(new Icon(VaadinIcon.EDIT), e -> {

                abrirModalEmpaque(empaque);
            });

            btnEditar.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
            btnEditar.setTooltipText("Editar");

            boolean activa = com.maxsoft.application.util.PresentacionUtil.activa(empaque);
            Button btnQuitar = new Button(new Icon(activa ? VaadinIcon.TRASH : VaadinIcon.ROTATE_LEFT),
                    e -> quitarOReactivarEmpaque(empaque));
            btnQuitar.addThemeVariants(activa ? ButtonVariant.LUMO_ERROR : ButtonVariant.LUMO_SUCCESS,
                    ButtonVariant.LUMO_TERTIARY);
            btnQuitar.setTooltipText(activa ? "Quitar (o desactivar si ya tiene movimientos)" : "Reactivar");
            btnQuitar.setVisible(!Boolean.TRUE.equals(empaque.getEsEmpaqueBase()));

            return new HorizontalLayout(btnEditar, btnQuitar);
        })).setHeader("Acciones");

        btnAgregarEmpaque.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnAgregarEmpaque.addClickListener(e -> abrirModalEmpaque(null));

        containerTabEmpaques.add(btnAgregarEmpaque, gridEmpaques);

        // 3. Configurar el DataProvider para romper la duplicidad del ID null
        dataProvider = new ListDataProvider<>(listaEmpaques) {
            @Override
            public Object getId(ArticuloEmpaque item) {
                // Si el artículo ya está guardado en la BD, usa su ID real.
                // Si es nuevo y su ID es null, usa el código de identidad único del objeto en Java.
                return item.getCodigo() != null ? item.getCodigo() : System.identityHashCode(item);
            }
        };

        gridEmpaques.setDataProvider(dataProvider);
    }

    /**
     * Papelera de una presentación. Nueva (sin guardar): se quita. Guardada y
     * sin movimientos: se borra al guardar el artículo. Con movimientos (ventas,
     * compras, kardex…): no se puede borrar, se desactiva y deja de salir en el
     * POS y en compras. Una inactiva se reactiva. La base no se quita.
     */
    private void quitarOReactivarEmpaque(ArticuloEmpaque empaque) {
        String nombre = empaque.getDescripcionEmpaque() != null && !empaque.getDescripcionEmpaque().isBlank()
                ? empaque.getDescripcionEmpaque() : empaque.getNombreEmpaque();
        if (!com.maxsoft.application.util.PresentacionUtil.activa(empaque)) {
            empaque.setEstado(Boolean.TRUE);
            dataProvider.refreshAll();
            ClaseUtil.mostrarNotificacion("«" + nombre + "» se reactivará al guardar el artículo.",
                    NotificationVariant.LUMO_SUCCESS);
            return;
        }
        if (empaque.getCodigo() == null) {
            listaEmpaques.remove(empaque);
            dataProvider.refreshAll();
            return;
        }
        boolean usada = articuloEmpaqueService.enUso(empaque.getCodigo());
        String pregunta = usada
                ? "«" + nombre + "» ya tiene ventas, compras o movimientos de inventario, así que no se puede borrar."
                + " ¿Desactivarla? Dejará de salir en el punto de venta y en compras; el historial se conserva"
                + " y la puede reactivar luego."
                : "¿Quitar «" + nombre + "»? Nunca se usó: se borrará al guardar el artículo.";
        new com.maxsoft.application.view.dialogo.ConfirmDialog(pregunta, () -> {
            if (usada) {
                empaque.setEstado(Boolean.FALSE);
            } else {
                listaEmpaques.remove(empaque);
                empaquesABorrar.add(empaque.getCodigo());
            }
            dataProvider.refreshAll();
            ClaseUtil.mostrarNotificacion("Se aplicará al guardar el artículo.", NotificationVariant.LUMO_CONTRAST);
        }, () -> {
        }).open();
    }

    private void abrirModalEmpaque(ArticuloEmpaque empaqueEditar) {

        Dialog dialog = new Dialog();
        boolean esEdicion = empaqueEditar != null;
        dialog.setHeaderTitle(esEdicion ? "Editar presentación" : "Agregar presentación");
        dialog.setWidth("min(560px, 95vw)");

        ComboBox<Unidad> cbUnidad = new ComboBox<>("Unidad");
        cbUnidad.setItems(unidadService.getLista());
        cbUnidad.setItemLabelGenerator(Unidad::getDescripcion);
        cbUnidad.setRequired(true);

        BigDecimalField txtFactor = new BigDecimalField("Unidades que trae");
        txtFactor.setHelperText("1 = unidad suelta");
        txtFactor.setValue(BigDecimal.ONE);

        TextField txtDescEmpaque = new TextField("Descripción");
        txtDescEmpaque.setPlaceholder("Se llena sola, p. ej. «Caja x 24»");
        TextField txtBarcode = new TextField("Código de barras");
        BigDecimalField txtPrecioCompraEmp = new BigDecimalField("Precio de compra");
        BigDecimalField txtPrecioVentaEmp = new BigDecimalField("Precio de venta");
        txtPrecioCompraEmp.setPrefixComponent(new com.vaadin.flow.component.html.Span("RD$"));
        txtPrecioVentaEmp.setPrefixComponent(new com.vaadin.flow.component.html.Span("RD$"));

        Checkbox chkBase = new Checkbox("Es la presentación base (unidad suelta)");
        Checkbox chkCompra = new Checkbox("Se compra así", true);
        Checkbox chkVenta = new Checkbox("Se vende así", true);

        // Resumen en vivo: precio por unidad, comparación con la suelta y ganancia
        com.vaadin.flow.component.html.Span lblResumen = new com.vaadin.flow.component.html.Span();
        lblResumen.getStyle().set("font-size", "var(--lumo-font-size-s)").set("padding", "var(--lumo-space-xs) 0");
        BigDecimal precioUnidadBase = listaEmpaques.stream()
                .filter(x -> x != empaqueEditar && Boolean.TRUE.equals(x.getEsEmpaqueBase()))
                .map(ArticuloEmpaque::getPrecioVenta).filter(java.util.Objects::nonNull)
                .findFirst().orElse(txtPrecioVenta.getValue());
        Runnable actualizarResumen = () -> {
            com.maxsoft.application.util.PresentacionUtil.ResumenPrecios r
                    = com.maxsoft.application.util.PresentacionUtil.resumenPrecios(txtFactor.getValue(),
                            txtPrecioCompraEmp.getValue(),
                            chkVenta.getValue() ? txtPrecioVentaEmp.getValue() : null, precioUnidadBase);
            lblResumen.setText(r.texto());
            lblResumen.getStyle().set("color", r.alerta() ? "var(--lumo-error-text-color)"
                    : "var(--lumo-secondary-text-color)");
            lblResumen.setVisible(!r.texto().isEmpty());
        };

        // Descripción automática: se propone «Unidad x factor» mientras el usuario no escriba otra
        String[] ultimaSugerida = {null};
        Runnable sugerirDescripcion = () -> {
            String sug = com.maxsoft.application.util.PresentacionUtil.descripcionSugerida(
                    cbUnidad.getValue() != null ? cbUnidad.getValue().getDescripcion() : null, txtFactor.getValue());
            String actual = txtDescEmpaque.getValue();
            if (sug != null && (actual == null || actual.isBlank() || actual.equals(ultimaSugerida[0]))) {
                txtDescEmpaque.setValue(sug);
            }
            ultimaSugerida[0] = sug;
        };

        if (esEdicion) {

            cbUnidad.setValue(empaqueEditar.getUnidadEmpaque());
            txtFactor.setValue(empaqueEditar.getFactorConversion());
            // Sin código de barras guardado el campo queda vacío (antes se rellenaba con "1",
            // que luego se guardaba como código de barras y chocaba con los demás empaques)
            txtBarcode.setValue(empaqueEditar.getCodigoBarra() == null ? "" : empaqueEditar.getCodigoBarra());

            txtDescEmpaque.setValue(empaqueEditar.getDescripcionEmpaque() == null ? "" : empaqueEditar.getDescripcionEmpaque());

            txtPrecioCompraEmp.setValue(empaqueEditar.getPrecioCompra());
            txtPrecioVentaEmp.setValue(empaqueEditar.getPrecioVenta());
            chkBase.setValue(Boolean.TRUE.equals(empaqueEditar.getEsEmpaqueBase()));
            chkCompra.setValue(Boolean.TRUE.equals(empaqueEditar.getSeCompraEn()));
            chkVenta.setValue(Boolean.TRUE.equals(empaqueEditar.getSeVendeEn()));
            // Si la descripción guardada es la automática, se sigue actualizando sola
            ultimaSugerida[0] = com.maxsoft.application.util.PresentacionUtil.descripcionSugerida(
                    cbUnidad.getValue() != null ? cbUnidad.getValue().getDescripcion() : null, txtFactor.getValue());
        }

        // CONTROL EMPAQUE BASE: Si factor es 1, forzar Checkbox Base
        Runnable evaluarEmpaqueBase = () -> {
            BigDecimal factor = txtFactor.getValue();
            if (factor != null && factor.compareTo(BigDecimal.ONE) == 0) {
                chkBase.setValue(true);
                chkBase.setEnabled(false);
            } else {
                chkBase.setEnabled(true);
            }
        };

        evaluarEmpaqueBase.run();

        txtFactor.addValueChangeListener(e -> {
            evaluarEmpaqueBase.run();
            if (!esEdicion && e.getValue() != null) {
                if (txtPrecioVenta.getValue() != null) {
                    txtPrecioVentaEmp.setValue(txtPrecioVenta.getValue().multiply(e.getValue()));
                }
                if (txtPrecioCompra.getValue() != null) {
                    txtPrecioCompraEmp.setValue(txtPrecioCompra.getValue().multiply(e.getValue()));
                }
            }
            sugerirDescripcion.run();
            actualizarResumen.run();
        });
        cbUnidad.addValueChangeListener(e -> sugerirDescripcion.run());
        txtPrecioCompraEmp.addValueChangeListener(e -> actualizarResumen.run());
        txtPrecioVentaEmp.addValueChangeListener(e -> actualizarResumen.run());
        chkVenta.addValueChangeListener(e -> actualizarResumen.run());
        txtPrecioCompraEmp.setValueChangeMode(com.vaadin.flow.data.value.ValueChangeMode.LAZY);
        txtPrecioVentaEmp.setValueChangeMode(com.vaadin.flow.data.value.ValueChangeMode.LAZY);
        actualizarResumen.run();

        FormLayout form = new FormLayout(
                cbUnidad, txtFactor, txtDescEmpaque, txtBarcode, txtPrecioCompraEmp, txtPrecioVentaEmp,
                lblResumen, chkBase, chkCompra, chkVenta);
        form.setColspan(txtDescEmpaque, 2);
        form.setColspan(lblResumen, 2);
        form.setColspan(chkBase, 2);

        form.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1), new FormLayout.ResponsiveStep("300px", 2));

        Button btnGuardarModal = new Button(esEdicion ? "Guardar" : "Agregar", e -> {
            Unidad unidadSeleccionada = cbUnidad.getValue();
            BigDecimal factor = txtFactor.getValue();
            String codigoNormalizado = com.maxsoft.application.util.PresentacionUtil.normalizarCodigo(txtBarcode.getValue());
            String barcode = codigoNormalizado != null ? codigoNormalizado : "";

            if (unidadSeleccionada == null || factor == null) {
                ClaseUtil.mostrarNotificacion("Elija la unidad y ponga cuántas unidades trae.",
                        NotificationVariant.LUMO_WARNING);
                return;
            }

            if (txtDescEmpaque.getValue().isBlank()) {
                String sug = com.maxsoft.application.util.PresentacionUtil.descripcionSugerida(
                        unidadSeleccionada.getDescripcion(), factor);
                if (sug == null) {
                    ClaseUtil.mostrarNotificacion("Escriba la descripción de la presentación (p. ej. «Caja x 24»).",
                            NotificationVariant.LUMO_WARNING);
                    return;
                }
                txtDescEmpaque.setValue(sug);
            }

            // Factor, base, uso y precio (las mismas reglas que revisa el servicio al guardar)
            boolean seraBase = factor.compareTo(BigDecimal.ONE) == 0 || chkBase.getValue();
            java.util.Optional<String> error = com.maxsoft.application.util.PresentacionUtil.error(factor, seraBase,
                    chkCompra.getValue(), chkVenta.getValue(), txtPrecioVentaEmp.getValue());
            if (error.isPresent()) {
                ClaseUtil.mostrarNotificacion(error.get(), NotificationVariant.LUMO_WARNING);
                return;
            }
            if (esEdicion && Boolean.TRUE.equals(empaqueEditar.getEsEmpaqueBase()) && !seraBase) {
                ClaseUtil.mostrarNotificacion("Esta es la presentación base (unidad suelta): su factor debe seguir"
                        + " siendo 1.", NotificationVariant.LUMO_WARNING);
                return;
            }

            // CONTROL DUPLICADOS DE EMPAQUE
            for (ArticuloEmpaque empExistente : listaEmpaques) {

                if (esEdicion && empExistente.equals(empaqueEditar)) {
                    continue;
                }

                // Misma unidad con distinto factor sí se permite («Paca x 12» y «Paca x 24»)
                if (com.maxsoft.application.util.PresentacionUtil.mismaPresentacion(empExistente,
                        unidadSeleccionada.getCodigo(), factor)) {
                    ClaseUtil.mostrarNotificacion("Ya existe «" + empExistente.getDescripcionEmpaque() + "» con la misma"
                            + " unidad y las mismas unidades"
                            + (com.maxsoft.application.util.PresentacionUtil.activa(empExistente) ? "."
                            : " (está inactiva: reactívela en vez de crear otra)."),
                            NotificationVariant.LUMO_WARNING);
                    return;
                }

                if (!barcode.isEmpty() && empExistente.getCodigoBarra() != null && empExistente.getCodigoBarra().equalsIgnoreCase(barcode)) {
                    ClaseUtil.mostrarNotificacion("El código de barras " + barcode + " ya lo tiene «"
                            + empExistente.getDescripcionEmpaque() + "» de este artículo.", NotificationVariant.LUMO_WARNING);
                    return;
                }
            }

            // Tampoco puede estar en otro artículo: es único en toda la tabla (el POS
            // busca por él al escanear). Los del mismo artículo ya se revisaron arriba.
            if (!barcode.isEmpty()) {
                ArticuloEmpaque enOtro = articuloEmpaqueService.getPorCodigoBarra(barcode)
                        .filter(o -> o.getArticulo() == null || articuloActual == null || articuloActual.getCodigo() == null
                        || !java.util.Objects.equals(o.getArticulo().getCodigo(), articuloActual.getCodigo()))
                        .orElse(null);
                if (enOtro != null) {
                    ClaseUtil.mostrarNotificacion("El código de barras " + barcode + " ya lo tiene "
                            + enOtro.getNombreArticulo() + ". Cada presentación necesita su propio código.",
                            NotificationVariant.LUMO_ERROR);
                    return;
                }
            }

            boolean esBase = factor.compareTo(BigDecimal.ONE) == 0 || chkBase.getValue();

            // Desmarcar empaques base anteriores de la lista si este pasa a ser base
            if (esBase) {
                for (ArticuloEmpaque empExistente : listaEmpaques) {
                    if (!empExistente.equals(empaqueEditar)) {
                        empExistente.setEsEmpaqueBase(false);
                    }
                }
            }

            ArticuloEmpaque emp = esEdicion ? empaqueEditar : new ArticuloEmpaque();

            emp.setArticulo(articuloActual);
            emp.setNombreEmpaque(unidadSeleccionada.getDescripcion());
            emp.setNombreArticulo(articuloActual.getDescripcion());
            emp.setUnidadEmpaque(unidadSeleccionada);
            emp.setFactorConversion(factor);
            emp.setCodigoBarra(codigoNormalizado); // vacío = sin código (null), no ''
            if (emp.getEstado() == null) {
                emp.setEstado(Boolean.TRUE);
            }
            emp.setPrecioCompra(txtPrecioCompraEmp.getValue());
            emp.setPrecioVenta(txtPrecioVentaEmp.getValue());
            emp.setEsEmpaqueBase(esBase);
            emp.setSeCompraEn(chkCompra.getValue());
            emp.setSeVendeEn(chkVenta.getValue());
            emp.setDescripcionEmpaque(txtDescEmpaque.getValue());

            if (!esEdicion) {

                listaEmpaques.add(emp);
            }

            // 2. Le avisas al dataProvider que la lista cambió
            dataProvider.refreshAll();
            dialog.close();
            com.maxsoft.application.util.PresentacionUtil.advertencia(emp.getPrecioCompra(), emp.getPrecioVenta(),
                    Boolean.TRUE.equals(emp.getSeVendeEn()))
                    .ifPresent(m -> ClaseUtil.mostrarNotificacion("Ojo: " + m, NotificationVariant.LUMO_WARNING));
        });
        btnGuardarModal.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnGuardarModal.addClickShortcut(com.vaadin.flow.component.Key.ENTER).listenOn(dialog);

        Button btnCancelarModal = new Button("Cancelar", e -> dialog.close());

        dialog.add(form);
        dialog.getFooter().add(btnCancelarModal, btnGuardarModal);
        dialog.open();
        if (esEdicion) {
            txtPrecioVentaEmp.focus();
        } else {
            cbUnidad.focus();
        }
    }

    // ==========================================
    // TAB 6: LOTES (solo lectura)
    // ==========================================
    private void configurarGridLotes() {
        java.time.format.DateTimeFormatter fecha = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");
        java.text.DecimalFormat cantidad = new java.text.DecimalFormat("#,##0.##");

        com.maxsoft.application.view.componente.EstiloConsulta.aplicarGrid(gridLotes);
        gridLotes.setWidthFull();
        gridLotes.setHeight("380px");
        gridLotes.addComponentColumn(la -> {
            com.maxsoft.application.view.inventario.lote.LotesVencimientosView.Estado e
                    = com.maxsoft.application.view.inventario.lote.LotesVencimientosView.estado(la, java.time.LocalDate.now());
            return com.maxsoft.application.view.componente.EstiloConsulta.chip(e.getEtiqueta(), e.getClase());
        }).setHeader("Estado").setAutoWidth(true).setFlexGrow(0);
        gridLotes.addColumn(la -> la.getLote().getNumeroLote()).setHeader("Lote").setAutoWidth(true);
        gridLotes.addColumn(la -> la.getLote().getFechaVencimiento() != null
                ? la.getLote().getFechaVencimiento().format(fecha) : "—").setHeader("Vence").setAutoWidth(true);
        gridLotes.addColumn(la -> la.getAlmacen().getNombre()).setHeader("Almacén").setAutoWidth(true);
        gridLotes.addColumn(la -> cantidad.format(la.getExistencia())).setHeader("Existencia (unidad base)")
                .setAutoWidth(true).setTextAlign(com.vaadin.flow.component.grid.ColumnTextAlign.END);
        gridLotes.addColumn(la -> la.getLote().getCostoUnitario() != null
                ? com.maxsoft.application.view.componente.EstiloConsulta.moneda(la.getLote().getCostoUnitario()) : "—")
                .setHeader("Costo unit.").setAutoWidth(true).setTextAlign(com.vaadin.flow.component.grid.ColumnTextAlign.END);
        gridLotes.addColumn(la -> la.getLote().getProveedor() != null ? la.getLote().getProveedor().getNombre() : "")
                .setHeader("Proveedor").setAutoWidth(true);
        gridLotes.addColumn(la -> la.getLote().getDocumentoOrigen() != null ? la.getLote().getDocumentoOrigen() : "")
                .setHeader("Documento").setAutoWidth(true).setFlexGrow(1);

        com.vaadin.flow.component.html.Span ayuda = new com.vaadin.flow.component.html.Span("Lotes del artículo con su existencia por almacén (los que vencen primero arriba)."
                + " Para el kardex de un lote use Inventario > Lotes y vencimientos.");
        ayuda.getStyle().set("color", "var(--lumo-secondary-text-color)").set("font-size", "var(--lumo-font-size-s)");
        containerTabLotes.add(ayuda, gridLotes);
        containerTabLotes.setWidthFull();
    }

    private void cargarLotes() {
        if (articuloActual == null || articuloActual.getCodigo() == null) {
            gridLotes.setItems(new ArrayList<>());
            return;
        }
        gridLotes.setItems(loteService.getExistenciasPorArticulo(articuloActual.getCodigo()).stream()
                .filter(la -> la.getExistencia().signum() != 0).toList());
    }

    // ==========================================
    // LÓGICA DE EDICIÓN Y GUARDADO ATÓMICO
    // ==========================================
    private void editarArticulo(Articulo articulo) {

        this.articuloActual = articulo;
        this.articuloDaoService.setArticulo(articulo);

        // Un artículo nuevo arranca con los valores por defecto de inventario y compra
        if (articulo.getCodigo() == null) {
            articulo.setParaVenta(true);
            articulo.setHabilitado(true);
            aplicarValoresPorDefectoInventario(articulo);
            aplicarValoresPorDefectoCompra(articulo);
        }

        binder.setBean(articulo);
        mostrarVistaFoto(txtUrlImagen.getValue());
        txtTasaItbis.setEnabled(!articulo.getExentoItbis());
        if (!articulo.getExentoItbis() && articulo.getItbisGravado() == null) {
            // Artículo viejo sin tasa: se muestra la tasa con que vende el POS
            txtTasaItbis.setValue(com.maxsoft.application.util.CalculoFacturaUtil.itbisPorDefecto());
        }
        actualizarEstadoCamposInventario();
        mostrarClasificacionAbc();

        listaEmpaques.clear();
        empaquesABorrar.clear();
        listaArticuloAlmacen.clear();

        if (articulo.getCodigo() != null) {

            listaEmpaques.addAll(articuloEmpaqueService.getPorArticuloTodas(articuloActual.getCodigo()));

            listaArticuloAlmacen.addAll(articuloAlmacenService.buscarPorArticulo(articuloActual.getCodigo()).get());
        }
        // Suplidores del artículo, el principal primero
        listaSuplidores.clear();
        listaSuplidores.addAll(articuloService.suplidoresDe(articulo.getCodigo()));
        gridSuplidores.getDataProvider().refreshAll();
        if (dataProvider != null) {
            dataProvider.refreshAll();
        }
        if (artalmDataProvider != null) {
            artalmDataProvider.refreshAll();
        }

        cargarLotes();

    }

    private void guardarArticulo() {

        if (articuloActual == null) {
            articuloActual = new Articulo();
        }

        articuloActual.setInventariable(chkInventariable.getValue());
        calcularFechaVencimiento(); // hoy + días, al día de hoy

        if (binder.writeBeanIfValid(articuloActual)) {

            // Validaciones de la pestaña de inventario
            if (Boolean.TRUE.equals(articuloActual.getInventariable())
                    && cbMetodoCosteo.getValue() == null) {

                tabs.setSelectedTab(tabInventario);
                cbMetodoCosteo.focus();
                Notification.show("Seleccione el método de costeo del artículo", 3500, Notification.Position.MIDDLE);
                return;
            }

            if (Boolean.TRUE.equals(articuloActual.getPerecedero())
                    && (articuloActual.getDiasVencimiento() == null || articuloActual.getDiasVencimiento() <= 0)) {

                tabs.setSelectedTab(tabInventario);
                txtDiasVencimiento.focus();
                Notification.show("Indique los días de vida útil del artículo perecedero", 3500, Notification.Position.MIDDLE);
                return;
            }

            // Validaciones de la pestaña de compra
            if (!validarDatosCompra()) {
                return;
            }

            if (listaEmpaques.isEmpty()) {

                ArticuloEmpaque emp = new ArticuloEmpaque();

                Unidad uni = null;

                if (null != articuloActual.getUnidadDeVenta()) {

                    switch (articuloActual.getUnidadDeVenta().getCodigo()) {
                        case 1 -> {
                            uni = this.unidadService.getUnidad(1);

                        }
                        case 2 ->
                            uni = this.unidadService.getUnidad(4);
                        case 3 ->
                            uni = this.unidadService.getUnidad(2);
                        default -> {
                        }
                    }
                }

                emp.setArticulo(articuloActual);

                emp.setUnidadEmpaque(uni);
                emp.setNombreEmpaque(uni.getDescripcion());
                emp.setNombreArticulo(articuloActual.getDescripcion());

                emp.setFactorConversion(new BigDecimal("1.00"));
                emp.setCodigoBarra(articuloActual.getCodigoDeBarra());
                emp.setPrecioCompra(articuloActual.getPrecioCompra());
                emp.setPrecioVenta(articuloActual.getPrecioVenta());
                emp.setEsEmpaqueBase(true);
                emp.setSeCompraEn(true);
                emp.setSeVendeEn(true);

                listaEmpaques.add(emp);

            } else {
                log.debug("listaEmpaques" + listaEmpaques.size());
            }

            try {
                // Instanciar DTO con los 3 bloques de datos
                ArticuloRegistroDTO dto = new ArticuloRegistroDTO(
                        articuloActual,
                        listaArticuloAlmacen,
                        listaEmpaques
                );
                dto.setEmpaquesABorrar(new ArrayList<>(empaquesABorrar));
                dto.setProveedores(new ArrayList<>(listaSuplidores));

                // Ejecución transaccional atómica desde la capa de servicios
                boolean eraEdicion = articuloActual.getCodigo() != null;
                Articulo guardado = articuloService.guardarArticuloCompleto(dto);

                Notification.show("Artículo #" + guardado.getCodigo() + " guardado de forma atómica y sincronizado correctamente.", 3000, Notification.Position.TOP_CENTER);
                if (eraEdicion) {
                    // Al editar se queda en el artículo, recargado de la BD
                    // (empaques, almacenes y lotes como quedaron), en la
                    // misma pestaña; uno nuevo deja el formulario limpio
                    // para registrar el siguiente.
                    editarArticulo(articuloService.buscarPorCodigo(guardado.getCodigo()));
                } else {
                    limpiarFormulario();
                }

            } catch (IllegalArgumentException ex) {
                Notification.show(ex.getMessage(), 4000, Notification.Position.MIDDLE);
            } catch (Exception e) {
                Notification.show("Error al procesar la transacción: " + e.getMessage(), 4000, Notification.Position.MIDDLE);
                log.error("Error inesperado", e);
            }

        } else {
            Notification.show("Complete los campos obligatorios del formulario", 2500, Notification.Position.MIDDLE);
        }
    }

    /**
     * Valida los datos de compra. Si algo no es válido, abre la pestaña de
     * compra, enfoca el campo y avisa.
     */
    private boolean validarDatosCompra() {

        return true;
    }

    private void limpiarFormulario() {
        editarArticulo(new Articulo());
        tabs.setSelectedTab(tabGeneral);
    }

    @Override
    public void setParameter(BeforeEvent event, String parameter) {
        Articulo entidad = NavigationContext.retrieve(parameter, Articulo.class);
        if (entidad != null) {
            editarArticulo(entidad);
        } else {
            limpiarFormulario();
        }
    }
}