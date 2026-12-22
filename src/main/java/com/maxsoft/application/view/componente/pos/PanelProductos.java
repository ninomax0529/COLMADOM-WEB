/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.maxsoft.application.view.componente.pos;

import com.maxsoft.application.modelo.ArticuloEmpaque;
import com.maxsoft.application.modelo.FacturaDeVenta;
import com.maxsoft.application.servicio.interfaces.inventario.ArticuloEmpaqueService;
import com.maxsoft.application.servicio.interfaces.cxc.FacturaDeVentaService;
import com.maxsoft.application.servicio.interfaces.inventario.InventarioService;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.maxsoft.application.modelo.Categoria;
import com.maxsoft.application.util.LineaPosUtil;
import com.vaadin.flow.component.html.Span;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public class PanelProductos extends VerticalLayout {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(PanelProductos.class);


    /**
     * Cuántas tarjetas se dibujan por lote en el catálogo rápido. El resto se
     * encuentra con el buscador o con "Mostrar más".
     */
    private static final int TARJETAS_POR_LOTE = 60;

    /**
     * Días de ventas que se miran para ordenar el catálogo: lo que más se
     * vendió en este período sale primero (en el catálogo y en el buscador).
     * Configuración: {@code POS_MAS_VENDIDOS_DIAS}.
     */
    private final int diasMasVendidos;

    /**
     * Tope de tarjetas de "Más vendidos" (la vista con que abre el catálogo):
     * los artículos de mayor rotación, es decir, vendidos en los últimos
     * diasMasVendidos días, del que más veces se vendió al que menos.
     * Configuración: {@code POS_MAS_VENDIDOS_MAXIMO}.
     */
    private final int maximoMasVendidos;

    /**
     * Existencia que se marca como "poca" en la tarjeta cuando ni el mostrador
     * ni el artículo tienen mínimo. Configuración: {@code POS_EXISTENCIA_POCA}.
     */
    private final java.math.BigDecimal existenciaPoca;

    /** Artículos (clave de tarjeta) de mayor rotación; vacío si aún no hay ventas. */
    private final Set<Object> masVendidos;

    // DecimalFormat no es thread-safe: instancia propia, no estática compartida
    private final DecimalFormat FORMATO_PRECIO = new DecimalFormat("#,##0.00");

    private ComboBox<ArticuloEmpaque> searchBox;
    FacturaDeVentaService facturaDeVentaService;

    // Catálogo (se carga una sola vez desde el servicio)
    private final List<ArticuloEmpaque> catalogo;
    // Tarjetas que se muestran según la categoría elegida (al inicio, todo):
    // una por artículo, con todas sus presentaciones
    private List<List<ArticuloEmpaque>> catalogoFiltrado;
    private final HorizontalLayout barraCategorias = new HorizontalLayout();
    private final Div gridContainer = new Div();
    private final Button btnMostrarMas = new Button();
    private int tarjetasCargadas = 0;
    /** Tarjetas ya creadas por artículo: al cambiar de categoría se reutilizan. */
    private final Map<Object, TarjetaProductoCompo> tarjetasHechas = new java.util.HashMap<>();
    /** Contenedor con scroll del catálogo (vuelve arriba al cambiar de categoría). */
    private final Div scrollCatalogo = new Div();

    // Botones de caja: se muestran u ocultan según el estado de la caja
    // (ver actualizarEstadoCaja)
    private Button btnAbrirCaja;
    private Button btnCerrarCaja;
    private Button btnMovimientoPos;

    // "Caja abierta desde 8:05 AM · Admin · 37 ventas · RD$ 12,450.00"
    // como etiquetas de colores con ícono (ver mostrarTurnoAbierto)
    private final Div barraEstadoTurno = new Div();

    // Avisa a la vista que cambiaron las ventas (p. ej. una devolución) para
    // refrescar el estado del turno
    private Runnable onVentasCambiadas;

    /** Pide supervisor si hace falta: recibe qué se autoriza y a quién entregar el nombre autorizado. */
    private java.util.function.BiConsumer<String, Consumer<String>> autorizador;

    // Existencia por artículo (unidad base) que muestran las tarjetas. Se
    // recarga después de cada venta, anulación o devolución.
    private final InventarioService inventarioService;
    /** Quien está conectado (para las devoluciones). */
    private final java.util.function.Supplier<String> usuario;
    private Map<Integer, BigDecimal> existencias;
    /** Mostrador frente a su mínimo y a los otros almacenes (aviso "en almacén" de la tarjeta). */
    private Map<Integer, InventarioService.EstadoMostrador> estadosMostrador = Map.of();

    private final BiConsumer<ArticuloEmpaque, BigDecimal> onAgregarCantidadAlTicketActivo;
    /** Qué trae la etiqueta de la balanza (pos.balanza.valor). */
    private com.maxsoft.application.util.BalanzaUtil.Valor valorBalanza
            = com.maxsoft.application.util.BalanzaUtil.Valor.PRECIO;
    private final java.util.function.BiConsumer<ArticuloEmpaque, Boolean> onAbrirVentaPorMonto;
    private final Consumer<ArticuloEmpaque> onAgregarAlTicketActivo;
    /** Para decir por qué un código escaneado no está en el catálogo del mostrador. */
    private final ArticuloEmpaqueService articuloEmpaqueService;

    public PanelProductos(
            ArticuloEmpaqueService articuloServicel,
            Consumer<ArticuloEmpaque> onAgregarAlTicketActivo,
            BiConsumer<ArticuloEmpaque, BigDecimal> onAgregarCantidadAlTicketActivo,
            java.util.function.BiConsumer<ArticuloEmpaque, Boolean> onAbrirVentaPorMonto,
            Runnable onAbrirAperturaCaja,
            Runnable onAbrirCierreCaja,
            Runnable onAbrirMovimientoPos,
            FacturaDeVentaService facturaDeVentaService,
            List<Categoria> categorias,
            InventarioService inventarioService,
            java.util.function.Supplier<String> usuario,
            int diasMasVendidos,
            int maximoMasVendidos,
            java.math.BigDecimal existenciaPoca
    ) {
        setSpacing(true);
        this.diasMasVendidos = diasMasVendidos;
        this.maximoMasVendidos = maximoMasVendidos;
        this.existenciaPoca = existenciaPoca;

        this.inventarioService = inventarioService;
        this.usuario = java.util.Objects.requireNonNull(usuario, "usuario");
        this.existencias = inventarioService.existenciasPorArticulo();
        this.estadosMostrador = leerEstadosMostrador();

        this.facturaDeVentaService = facturaDeVentaService;
        this.onAgregarCantidadAlTicketActivo = onAgregarCantidadAlTicketActivo;
        this.onAbrirVentaPorMonto = onAbrirVentaPorMonto;
        this.onAgregarAlTicketActivo = onAgregarAlTicketActivo;
        this.articuloEmpaqueService = articuloServicel;

        // Una sola consulta al servicio para el buscador y para el catálogo.
        // Solo los artículos registrados en el almacén de venta (mostrador):
        // los que están solo en el almacén principal no se venden en el POS.
        Map<Integer, Long> vecesVendido = articuloServicel.vecesVendidoUltimosDias(diasMasVendidos);
        this.catalogo = ordenarPorMasVendidos(
                articuloServicel.getArticuloEmpaqueParaVenta().stream()
                        .filter(ae -> ae.getArticulo() != null
                        && existencias.containsKey(ae.getArticulo().getCodigo()))
                        .toList(),
                vecesVendido);
        this.masVendidos = articulosDeMayorRotacion(catalogo, vecesVendido, maximoMasVendidos);
        // Al abrir se ven solo los de mayor rotación; sin ventas todavía, todo
        this.catalogoFiltrado = agruparPorArticulo(masVendidos.isEmpty() ? catalogo
                : catalogo.stream().filter(ae -> masVendidos.contains(claveGrupo(ae))).toList());

        // Título compacto: no compite con el buscador y el catálogo por espacio
        H2 title = new H2("Colmado - Punto de Venta");
        title.getStyle().set("margin", "0").set("font-size", "1.25rem");

        searchBox = crearBuscador();

        // Botones de Gestión de Caja
        // Los atajos Alt+A/M/E/Q los resuelve ScriptsNavegadorPos haciendo clic en
        // estos botones por su id (así respetan si están visibles y habilitados)
        btnCerrarCaja = new Button("Cerrar Caja [Alt+Q]", VaadinIcon.LOCK.create(), e -> {
            if (onAbrirCierreCaja != null) {
                onAbrirCierreCaja.run();
            }
        });
        btnCerrarCaja.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ERROR);
        btnCerrarCaja.setId(ScriptsNavegadorPos.ID_CERRAR_CAJA);

        btnAbrirCaja = new Button("Abrir Caja [Alt+A]", VaadinIcon.UNLOCK.create(), e -> {
            if (onAbrirAperturaCaja != null) {
                onAbrirAperturaCaja.run();
            }
        });
        btnAbrirCaja.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_SUCCESS);
        btnAbrirCaja.setId(ScriptsNavegadorPos.ID_ABRIR_CAJA);

        // Tarjeta/datáfono y entradas de efectivo (fondo extra)
        btnMovimientoPos = new Button("Movimiento de Caja [Alt+M]", VaadinIcon.CREDIT_CARD.create(), e -> {
            try {
                if (onAbrirMovimientoPos != null) {
                    onAbrirMovimientoPos.run();
                }
            } catch (Exception ex) {
                log.error("Error inesperado", ex);
            }
        });

        btnMovimientoPos.addThemeVariants(ButtonVariant.LUMO_SMALL);
        btnMovimientoPos.setId(ScriptsNavegadorPos.ID_MOVIMIENTO_CAJA);

        // Mismo estilo que "Movimiento de Caja": antes era negro sólido y resaltaba
        // más que cualquier otra acción de la pantalla.
        Button btnDevolucion = new Button("Devolución [Alt+E]", new Icon(VaadinIcon.ARROW_BACKWARD));
        btnDevolucion.addThemeVariants(ButtonVariant.LUMO_SMALL);
        btnDevolucion.setId(ScriptsNavegadorPos.ID_DEVOLUCION);
        btnDevolucion.setTooltipText("Devolver productos de una factura");

        // Evento de clic
        btnDevolucion.addClickListener(e -> {
            // Un cajero necesita la clave de un supervisor; la devolución queda a nombre de quien autoriza
            if (autorizador != null) {
                autorizador.accept("Devolución de venta", this::abrirModalBuscarFactura);
            } else {
                abrirModalBuscarFactura(usuario.get());
            }
        });

        // Orden: acciones del día a día primero, cerrar caja al final.
        // Botones tipo "píldora" con color propio (ver pos-cabecera.css)
        btnAbrirCaja.addClassNames("pc-btn", "pc-btn-abrir");
        btnMovimientoPos.addClassNames("pc-btn", "pc-btn-mov");
        btnDevolucion.addClassNames("pc-btn", "pc-btn-dev");
        btnCerrarCaja.addClassNames("pc-btn", "pc-btn-cerrar");
        BotonAtajo.aplicar(btnAbrirCaja, "Abrir caja");
        BotonAtajo.aplicar(btnMovimientoPos, "Movimiento");
        BotonAtajo.aplicar(btnDevolucion, null);
        BotonAtajo.aplicar(btnCerrarCaja, "Cerrar caja");
        searchBox.addClassName("pos-buscador");
        Div cajaButtonsLayout = new Div(btnAbrirCaja, btnMovimientoPos, btnDevolucion, btnCerrarCaja);
        cajaButtonsLayout.addClassName("pc-acciones");

        // Encabezado en tarjeta: marca a la izquierda, acciones de caja a la
        // derecha y debajo el estado del turno en mosaicos grandes
        title.setText("Punto de Venta");
        title.addClassName("pc-titulo");
        title.getStyle().remove("font-size");
        Div logo = new Div(VaadinIcon.SHOP.create());
        logo.addClassName("pc-logo");
        com.vaadin.flow.component.html.Span subtitulo = new com.vaadin.flow.component.html.Span("Colmado · ventas del mostrador");
        subtitulo.addClassName("pc-sub");
        Div textos = new Div(title, subtitulo);
        textos.addClassName("pc-textos");
        Div marca = new Div(logo, textos);
        marca.addClassName("pc-marca");

        Div filaSuperior = new Div(marca, cajaButtonsLayout);
        filaSuperior.addClassName("pc-fila");

        barraEstadoTurno.addClassName("pc-kpis");

        Div encabezado = new Div(filaSuperior, barraEstadoTurno);
        encabezado.addClassName("pos-cabecera");
        encabezado.setWidthFull();

        searchBox.addValueChangeListener(e -> {
            if (e.getValue() != null) {
                if (onAgregarAlTicketActivo != null) {
                    onAgregarAlTicketActivo.accept(e.getValue());
                }
                searchBox.clear();
                // Listo para el siguiente producto / lectura del escáner
                searchBox.focus();
            }
        });

        // Catálogo en cuadrícula
        gridContainer.getStyle().set("display", "grid");
        gridContainer.getStyle().set("grid-template-columns", "repeat(auto-fill, minmax(165px, 1fr))");
        gridContainer.getStyle().set("gap", "1rem");
        gridContainer.setWidthFull();

        btnMostrarMas.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        btnMostrarMas.addClickListener(e -> cargarMasTarjetas());

        configurarBarraCategorias(categorias);

        cargarMasTarjetas();

        // El catálogo tiene su propio scroll: título, botones y buscador quedan
        // siempre visibles mientras se recorre el catálogo.
        VerticalLayout contenidoCatalogo = new VerticalLayout(gridContainer, btnMostrarMas);
        contenidoCatalogo.setPadding(false);
        contenidoCatalogo.setSpacing(true);
        contenidoCatalogo.setAlignItems(FlexComponent.Alignment.CENTER);
        // Margen inferior: la última fila de tarjetas se ve completa al
        // llegar al final del scroll (antes quedaba cortada contra el borde).
        contenidoCatalogo.getStyle().set("padding-bottom", "var(--lumo-space-l)");

        scrollCatalogo.add(contenidoCatalogo);
        scrollCatalogo.setWidthFull();
        scrollCatalogo.getStyle().set("overflow-y", "auto").set("min-height", "0");

        // Categorías en una columna a la izquierda del catálogo
        HorizontalLayout cuerpo = new HorizontalLayout(barraCategorias, scrollCatalogo);
        cuerpo.setWidthFull();
        cuerpo.setPadding(false);
        cuerpo.setSpacing(true);
        cuerpo.setAlignItems(FlexComponent.Alignment.STRETCH);
        cuerpo.getStyle().set("min-height", "0");
        cuerpo.expand(scrollCatalogo);

        add(encabezado, searchBox, cuerpo);
        expand(cuerpo);
    }

    // ============================================================
    // BUSCADOR
    // ============================================================
    private ComboBox<ArticuloEmpaque> crearBuscador() {

        // Sin etiqueta: el texto de ayuda (placeholder) ya lo explica y la
        // etiqueta ocupaba una línea. Se conserva para lectores de pantalla.
        ComboBox<ArticuloEmpaque> combo = new ComboBox<>();
        combo.setAriaLabel("Buscar producto o escanear código");

        // Cada opción muestra producto, presentación, factor y precio: así se
        // distinguen las presentaciones del mismo artículo.
        combo.setItemLabelGenerator(this::etiquetaEmpaque);

        // Filtro en memoria: todas las palabras escritas deben aparecer en el
        // nombre, la presentación o el código.
        combo.setItems((empaque, texto) -> coincide(empaque, texto), catalogo);

        combo.setPlaceholder("Buscar producto o escanear código [F4]  ·  Cantidad: 2*  ·  Monto: 100$");
        combo.setPrefixComponent(VaadinIcon.SEARCH.create());
        combo.setWidthFull();
        combo.setClearButtonVisible(true);
        combo.setAutofocus(true);
        combo.addFocusShortcut(Key.F4);

        // Escáner: manda el código y Enter. Si el combo no tiene un producto
        // resaltado, el texto llega como "valor propio" y se busca ese código
        // exacto (código de barras o código interno del empaque).
        combo.setAllowCustomValue(true);
        combo.addCustomValueSetListener(e -> agregarPorCodigo(e.getDetail()));

        return combo;
    }

    /**
     * Agrega al ticket la presentación con ese código exacto. Si no está en el
     * catálogo dice por qué (no existe, o no está en el mostrador). Un texto
     * que no parece código (un nombre a medio escribir) se deja como está
     * para que el cajero elija de la lista.
     */
    private void agregarPorCodigo(String texto) {

        String codigo = texto != null ? texto.trim() : "";
        if (codigo.isEmpty()) {
            return;
        }

        ArticuloEmpaque empaque = LineaPosUtil.buscarPorCodigo(codigo, catalogo).orElse(null);
        if (empaque != null) {
            if (onAgregarAlTicketActivo != null) {
                onAgregarAlTicketActivo.accept(empaque);
            }
            limpiarBuscador();
            return;
        }

        if (codigo.contains(" ") || codigo.chars().noneMatch(Character::isDigit)) {
            return; // es una búsqueda por nombre: que elija de la lista
        }

        // Etiqueta de la balanza (20 + PLU + precio o peso)
        if (agregarDeBalanza(codigo)) {
            limpiarBuscador();
            return;
        }

        ArticuloEmpaque fueraDelCatalogo = articuloEmpaqueService.getPorCodigoBarra(codigo).orElse(null);
        String mensaje = fueraDelCatalogo != null
                ? "\"" + etiquetaEmpaque(fueraDelCatalogo) + "\" no está a la venta en el mostrador "
                + "(inactivo o sin registrar en el almacén de venta)."
                : "No hay ningún producto con el código " + codigo + ".";
        Notification n = Notification.show(mensaje, 3500, Notification.Position.MIDDLE);
        n.addThemeVariants(NotificationVariant.LUMO_ERROR);
        limpiarBuscador();
    }

    /** Qué trae la etiqueta de la balanza: precio (por defecto) o peso. */
    public void setValorBalanza(com.maxsoft.application.util.BalanzaUtil.Valor valor) {
        this.valorBalanza = valor != null ? valor : com.maxsoft.application.util.BalanzaUtil.Valor.PRECIO;
    }

    /**
     * Etiqueta de balanza etiquetadora: agrega la presentación cuyo código
     * interno es el PLU, con la cantidad del peso o del precio impreso.
     *
     * @return false si el código no es una etiqueta de balanza
     */
    private boolean agregarDeBalanza(String codigo) {

        var tipo = valorBalanza;
        var lectura = com.maxsoft.application.util.BalanzaUtil.leer(codigo, tipo).orElse(null);
        if (lectura == null) {
            return false;
        }

        ArticuloEmpaque empaque = catalogo.stream()
                .filter(ae -> ae.getCodigo() != null && ae.getCodigo() == lectura.plu())
                .findFirst().orElse(null);
        if (empaque == null) {
            avisoBalanza("La etiqueta de balanza es del producto con código " + lectura.plu()
                    + ", que no está a la venta en el mostrador.");
            return true;
        }
        if (!LineaPosUtil.permiteDecimales(empaque)) {
            avisoBalanza("\"" + etiquetaEmpaque(empaque) + "\" no se vende por peso. Márquelo en su ficha"
                    + " como «Se vende por peso / a granel».");
            return true;
        }

        BigDecimal cantidad = com.maxsoft.application.util.BalanzaUtil.cantidad(
                lectura, tipo, LineaPosUtil.precioEmpaque(empaque, empaque));
        if (cantidad == null || cantidad.signum() <= 0) {
            avisoBalanza("La etiqueta de balanza no trae un valor válido o el producto no tiene precio.");
            return true;
        }

        if (onAgregarCantidadAlTicketActivo != null) {
            onAgregarCantidadAlTicketActivo.accept(empaque, cantidad);
        }
        return true;
    }

    private void avisoBalanza(String mensaje) {
        Notification.show(mensaje, 4000, Notification.Position.MIDDLE)
                .addThemeVariants(NotificationVariant.LUMO_ERROR);
    }

    /** Vacía el texto del buscador (y su filtro) y lo deja listo para el siguiente escaneo. */
    private void limpiarBuscador() {
        searchBox.clear();
        searchBox.getElement().executeJs(
                "this.filter = ''; if (this.inputElement) { this.inputElement.value = ''; }");
        searchBox.focus();
    }

    private String etiquetaEmpaque(ArticuloEmpaque ae) {

        StringBuilder sb = new StringBuilder();
        sb.append(ae.getNombreArticulo() != null ? ae.getNombreArticulo() : "Artículo");

        if (ae.getUnidadEmpaque() != null && ae.getUnidadEmpaque().getDescripcion() != null) {
            sb.append(" · ").append(ae.getUnidadEmpaque().getDescripcion());
        }

        BigDecimal factor = ae.getFactorConversion();
        if (factor != null && factor.compareTo(BigDecimal.ONE) != 0) {
            sb.append(" (x").append(factor.stripTrailingZeros().toPlainString()).append(")");
        }

        if (ae.getPrecioVenta() != null) {
            sb.append(" — RD$ ").append(FORMATO_PRECIO.format(ae.getPrecioVenta()));
        }

        return sb.toString();
    }

    private boolean coincide(ArticuloEmpaque ae, String texto) {

        if (texto == null || texto.trim().isEmpty()) {
            return true;
        }

        StringBuilder pajar = new StringBuilder(etiquetaEmpaque(ae).toLowerCase());
        if (ae.getCodigo() != null) {
            pajar.append(' ').append(ae.getCodigo());
        }
        if (ae.getArticulo() != null && ae.getArticulo().getCodigo() != null) {
            pajar.append(' ').append(ae.getArticulo().getCodigo());
        }
        if (ae.getCodigoBarra() != null && !ae.getCodigoBarra().isBlank()) {
            pajar.append(' ').append(ae.getCodigoBarra().trim().toLowerCase());
        }

        String contenido = pajar.toString();
        for (String palabra : texto.toLowerCase().trim().split("\\s+")) {
            if (!contenido.contains(palabra)) {
                return false;
            }
        }
        return true;
    }

    // ============================================================
    // CATEGORÍAS
    // ============================================================
    /**
     * Botones "Todos" + una por categoría que tenga productos en el catálogo
     * (las vacías no se muestran) + "Sin categoría" si hay productos sin ella.
     * El botón elegido queda resaltado. Sin categorías asignadas no se muestra
     * la barra.
     */
    private void configurarBarraCategorias(List<Categoria> categorias) {

        barraCategorias.setSpacing(false);
        barraCategorias.addClassName("pos-categorias");

        // Productos (tarjetas) por categoría: el número que lleva cada botón
        Map<Integer, Set<Object>> porCategoria = new HashMap<>();
        Set<Object> sinCategoria = new HashSet<>();
        Set<Object> todosLosArticulos = new HashSet<>();
        for (ArticuloEmpaque ae : catalogo) {
            Integer cat = categoriaDe(ae);
            todosLosArticulos.add(claveGrupo(ae));
            if (cat == null) {
                sinCategoria.add(claveGrupo(ae));
            } else {
                porCategoria.computeIfAbsent(cat, k -> new HashSet<>()).add(claveGrupo(ae));
            }
        }

        List<Categoria> visibles = categorias == null ? List.of()
                : categorias.stream().filter(c -> porCategoria.containsKey(c.getCodigo())).toList();

        if (visibles.isEmpty() && masVendidos.isEmpty()) {
            barraCategorias.setVisible(false);
            return;
        }

        List<Button> botones = new ArrayList<>();

        // "Más vendidos" (artículos de mayor rotación) es la vista inicial
        if (!masVendidos.isEmpty()) {
            Button top = crearBotonCategoria("Más vendidos", VaadinIcon.STAR, "#ea580c",
                    masVendidos.size(), ae -> masVendidos.contains(claveGrupo(ae)), botones);
            top.setTooltipText("Los " + masVendidos.size() + " artículos que más se vendieron en los últimos "
                    + diasMasVendidos + " días. Los demás: «Todos», una categoría o el buscador.");
            top.addClassName("pos-cat-activa");
            barraCategorias.add(top);
        }

        Button todos = crearBotonCategoria("Todos", VaadinIcon.GRID_BIG, "#334155",
                todosLosArticulos.size(), ae -> true, botones);
        if (masVendidos.isEmpty()) {
            todos.addClassName("pos-cat-activa");
        }
        barraCategorias.add(todos);

        for (Categoria c : visibles) {
            barraCategorias.add(crearBotonCategoria(c.getNombre(), iconoCategoria(c.getNombre()),
                    colorCategoria(c.getCodigo()), porCategoria.get(c.getCodigo()).size(),
                    ae -> c.getCodigo().equals(categoriaDe(ae)), botones));
        }

        if (!sinCategoria.isEmpty()) {
            barraCategorias.add(crearBotonCategoria("Sin categoría", VaadinIcon.QUESTION_CIRCLE_O, "#64748b",
                    sinCategoria.size(), ae -> categoriaDe(ae) == null, botones));
        }
    }

    /**
     * Botón de categoría: ícono en un círculo del color de la categoría, el
     * nombre y cuántos productos tiene. El elegido se rellena con su color.
     * Estilo en venta-view.css (clases pos-cat-*).
     */
    private Button crearBotonCategoria(String texto, VaadinIcon icono, String color, int cantidad,
            Predicate<ArticuloEmpaque> filtro, List<Button> botones) {

        Icon ic = icono.create();
        ic.addClassName("pos-cat-icono");
        Button boton = new Button(texto, ic);
        boton.addClassName("pos-cat");
        boton.getStyle().set("--cat-color", color);
        boton.setTooltipText(texto + ": " + cantidad + (cantidad == 1 ? " producto" : " productos"));

        Span contador = new Span(String.valueOf(cantidad));
        contador.addClassName("pos-cat-cantidad");
        contador.getElement().setAttribute("slot", "suffix");
        boton.getElement().appendChild(contador.getElement());

        botones.add(boton);
        boton.addClickListener(e -> {
            botones.forEach(b -> b.removeClassName("pos-cat-activa"));
            boton.addClassName("pos-cat-activa");
            mostrarCatalogo(catalogo.stream().filter(filtro).toList());
            // Al principio de la lista de la categoría elegida
            scrollCatalogo.getElement().executeJs("this.scrollTop = 0");
            // El foco vuelve al buscador / lector de códigos
            searchBox.focus();
        });

        return boton;
    }

    /** Colores bien distintos entre sí; cada categoría conserva el suyo (por su código). */
    private static final String[] COLORES_CATEGORIA = {
        "#2563eb", "#16a34a", "#d97706", "#db2777", "#7c3aed",
        "#0891b2", "#dc2626", "#65a30d", "#c2410c", "#4f46e5", "#0d9488", "#9333ea"};

    private static String colorCategoria(Integer codigo) {
        int i = codigo == null ? 0 : Math.floorMod(codigo - 1, COLORES_CATEGORIA.length);
        return COLORES_CATEGORIA[i];
    }

    /** Ícono según el nombre de la categoría (las de un colmado); si no se reconoce, una etiqueta. */
    private static VaadinIcon iconoCategoria(String nombre) {
        String n = nombre == null ? "" : java.text.Normalizer.normalize(nombre, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase();
        if (n.contains("cerveza") || n.contains("licor") || n.contains("ron") || n.contains("vino")) {
            return VaadinIcon.GLASS;
        }
        if (n.contains("bebida") || n.contains("refresco") || n.contains("jugo") || n.contains("agua")) {
            return VaadinIcon.COFFEE;
        }
        if (n.contains("lacteo") || n.contains("huevo") || n.contains("leche")) {
            return VaadinIcon.DROP;
        }
        if (n.contains("embutido") || n.contains("carne") || n.contains("pollo")) {
            return VaadinIcon.CUTLERY;
        }
        if (n.contains("fruta") || n.contains("vegetal") || n.contains("verdura")) {
            return VaadinIcon.PANEL;
        }
        if (n.contains("pan")) {
            return VaadinIcon.SHOP;
        }
        if (n.contains("picadera") || n.contains("dulce") || n.contains("galleta") || n.contains("snack")) {
            return VaadinIcon.GIFT;
        }
        if (n.contains("limpieza")) {
            return VaadinIcon.MAGIC;
        }
        if (n.contains("higiene") || n.contains("personal")) {
            return VaadinIcon.HEART;
        }
        if (n.contains("cigarr") || n.contains("tabaco")) {
            return VaadinIcon.FIRE;
        }
        if (n.contains("viver")) {
            return VaadinIcon.CART;
        }
        if (n.contains("otro")) {
            return VaadinIcon.ELLIPSIS_DOTS_H;
        }
        return VaadinIcon.TAG;
    }

    /**
     * Más vendidos primero (veces vendido en los últimos días); a igual número
     * de ventas, por nombre. Lo que nunca se vendió queda al final en orden
     * alfabético.
     */
    private static List<ArticuloEmpaque> ordenarPorMasVendidos(List<ArticuloEmpaque> lista, Map<Integer, Long> veces) {
        List<ArticuloEmpaque> ordenada = new ArrayList<>(lista);
        ordenada.sort(Comparator
                .comparing((ArticuloEmpaque ae) -> veces.getOrDefault(ae.getCodigo(), 0L))
                .reversed()
                .thenComparing(ae -> ae.getNombreArticulo() == null ? "" : ae.getNombreArticulo(),
                        String.CASE_INSENSITIVE_ORDER));
        return ordenada;
    }

    /**
     * Artículos de mayor rotación: suma las ventas de todas sus presentaciones,
     * deja los que se vendieron al menos una vez y toma los primeros
     * {@code maximo}, del más vendido al menos vendido.
     */
    static Set<Object> articulosDeMayorRotacion(List<ArticuloEmpaque> catalogo, Map<Integer, Long> veces, int maximo) {
        Map<Object, Long> porArticulo = new LinkedHashMap<>();
        for (ArticuloEmpaque ae : catalogo) {
            long v = veces.getOrDefault(ae.getCodigo(), 0L);
            if (v > 0) {
                porArticulo.merge(claveGrupo(ae), v, Long::sum);
            }
        }
        Set<Object> top = new java.util.LinkedHashSet<>();
        porArticulo.entrySet().stream()
                .sorted(Map.Entry.<Object, Long>comparingByValue().reversed())
                .limit(maximo)
                .forEach(e -> top.add(e.getKey()));
        return top;
    }

    /**
     * Junta las presentaciones de cada artículo en una sola tarjeta. Respeta el
     * orden de la lista: el artículo queda donde aparece su presentación más
     * vendida.
     */
    private List<List<ArticuloEmpaque>> agruparPorArticulo(List<ArticuloEmpaque> lista) {
        Map<Object, List<ArticuloEmpaque>> grupos = new LinkedHashMap<>();
        for (ArticuloEmpaque ae : lista) {
            grupos.computeIfAbsent(claveGrupo(ae), k -> new ArrayList<>()).add(ae);
        }
        List<List<ArticuloEmpaque>> resultado = new ArrayList<>(grupos.values());
        // Los agotados al final: primero lo que se puede vender. El orden es
        // estable, así que dentro de cada bloque sigue el de más vendidos.
        resultado.sort(Comparator.comparing(grupo -> estaAgotado(grupo.get(0))));
        return resultado;
    }

    /**
     * Misma regla que la etiqueta "Agotado" de la tarjeta: artículo
     * inventariable sin existencia en el almacén de venta.
     */
    private boolean estaAgotado(ArticuloEmpaque ae) {
        if (ae.getArticulo() == null || !ae.getArticulo().getInventariable()) {
            return false;
        }
        BigDecimal existencia = existencias.get(ae.getArticulo().getCodigo());
        return existencia == null || existencia.signum() <= 0;
    }

    /** Una tarjeta por artículo (con todas sus presentaciones). */
    private static Object claveGrupo(ArticuloEmpaque ae) {
        return (ae.getArticulo() != null && ae.getArticulo().getCodigo() != null)
                ? ae.getArticulo().getCodigo()
                : "empaque-" + ae.getCodigo();
    }

    private static Integer categoriaDe(ArticuloEmpaque ae) {
        return ae.getArticulo() == null ? null : ae.getArticulo().getCategoria();
    }

    /** Reemplaza las tarjetas por las de la lista (se dibujan por lotes). */
    private void mostrarCatalogo(List<ArticuloEmpaque> lista) {
        catalogoFiltrado = agruparPorArticulo(lista);
        gridContainer.removeAll();
        tarjetasCargadas = 0;
        cargarMasTarjetas();
    }

    // ============================================================
    // CATÁLOGO RÁPIDO
    // ============================================================
    private void cargarMasTarjetas() {

        int hasta = Math.min(tarjetasCargadas + TARJETAS_POR_LOTE, catalogoFiltrado.size());

        for (int i = tarjetasCargadas; i < hasta; i++) {
            // Cambiar de categoría reutiliza las tarjetas ya hechas (más rápido)
            List<ArticuloEmpaque> grupo = catalogoFiltrado.get(i);
            gridContainer.add(tarjetasHechas.computeIfAbsent(claveGrupo(grupo.get(0)), k -> crearTarjeta(grupo)));
        }

        tarjetasCargadas = hasta;

        int restantes = catalogoFiltrado.size() - tarjetasCargadas;
        btnMostrarMas.setVisible(restantes > 0);
        btnMostrarMas.setText("Mostrar más (" + restantes + " restantes)");
    }

    private TarjetaProductoCompo crearTarjeta(List<ArticuloEmpaque> presentaciones) {

        return new TarjetaProductoCompo(
                presentaciones,
                presentaciones.get(0).getArticulo() != null ? presentaciones.get(0).getArticulo().getRutaImg() : null,
                (articulo, cantidad) -> {
                    if (onAgregarCantidadAlTicketActivo != null) {
                        onAgregarCantidadAlTicketActivo.accept(articulo, cantidad);
                    }
                },
                (articulo, enfocarMonto) -> {
                    if (onAbrirVentaPorMonto != null) {
                        onAbrirVentaPorMonto.accept(articulo, enfocarMonto);
                    }
                },
                codigoArticulo -> existencias.get(codigoArticulo),
                codigoArticulo -> estadosMostrador.get(codigoArticulo),
                existenciaPoca
        );
    }

    /** El aviso de traslado es informativo: si falla, la tarjeta sale como antes. */
    private Map<Integer, InventarioService.EstadoMostrador> leerEstadosMostrador() {
        try {
            return inventarioService.estadosMostrador();
        } catch (RuntimeException ex) {
            log.warn("No se pudo leer la existencia de los otros almacenes", ex);
            return Map.of();
        }
    }

    /**
     * Vuelve a leer la existencia de la BD y la actualiza en las tarjetas
     * visibles. Se llama al completar una venta, anulación o devolución.
     */
    public void refrescarExistencias() {
        try {
            existencias = inventarioService.existenciasPorArticulo();
            estadosMostrador = leerEstadosMostrador();
            // Todas las tarjetas hechas, también las de otras categorías que no están a la vista
            tarjetasHechas.values().forEach(TarjetaProductoCompo::actualizarExistencia);
        } catch (Exception ex) {
            // Mostrar existencia es informativo: nunca debe frenar la venta
            log.warn("No se pudo refrescar la existencia del catálogo", ex);
        }
    }

    // Método para permitir enfocar el buscador externamente si es necesario
    public ComboBox<ArticuloEmpaque> getSearchBox() {
        return searchBox;
    }

    /**
     * Ajusta los botones de caja al estado real del turno: con la caja abierta
     * se oculta "Abrir Caja"; sin caja se oculta "Cerrar Caja" y se desactivan
     * los movimientos. La vista del POS lo llama cada vez que cambia el estado.
     */
    /** Texto de la línea de estado del turno (lo arma la vista). */
    /**
     * Estado del turno como etiquetas de colores:
     * [● Caja abierta 4:43 p. m.] [👤 Admin] [🧾 12 ventas] [💵 RD$ 3,375.00] [📒 Fiado RD$ 1,370.00]
     */
    public void mostrarTurnoAbierto(String nombreCaja, String desde, String cajero, long ventas,
            BigDecimal total, BigDecimal fiado) {

        barraEstadoTurno.removeAll();
        // [● CJ-01 (ABIERTA)]
        //    desde 10:41 a. m.     -- punto verde que "late", borde verde
        Div punto = new Div();
        punto.addClassName("pc-punto");
        com.vaadin.flow.component.html.Span caja = new com.vaadin.flow.component.html.Span(
                nombreCaja != null ? nombreCaja : "Caja");
        caja.addClassName("pc-estado-caja");
        com.vaadin.flow.component.html.Span badge = new com.vaadin.flow.component.html.Span("ABIERTA");
        badge.addClassName("pc-estado-badge");
        Div fila = new Div(caja, badge);
        fila.addClassName("pc-estado-fila");
        com.vaadin.flow.component.html.Span hora = new com.vaadin.flow.component.html.Span("desde " + desde);
        hora.addClassName("pc-estado-desde");
        Div textos = new Div(fila, hora);
        textos.addClassName("pc-kpi-textos");
        Div estado = new Div(punto, textos);
        estado.addClassNames("pc-kpi", "pc-kpi-estado");
        permitirCambiarCaja(estado);
        barraEstadoTurno.add(estado);
        if (cajero != null && !cajero.isBlank()) {
            barraEstadoTurno.add(kpi(VaadinIcon.USER, "Cajero", cajero, "cajero"));
        }
        barraEstadoTurno.add(kpi(VaadinIcon.RECORDS, "Ventas", String.valueOf(ventas), "ventas"));
        barraEstadoTurno.add(kpi(VaadinIcon.CASH, "Vendido", "RD$ " + FORMATO_PRECIO.format(total), "total"));

        if (fiado != null && fiado.signum() > 0) {
            // Naranja: dinero que no entró a la gaveta
            barraEstadoTurno.add(kpi(VaadinIcon.BOOK, "Fiado", "RD$ " + FORMATO_PRECIO.format(fiado), "fiado"));
        }
    }

    /**
     * Franja ámbar debajo del estado: ya es hora de cerrar la caja. Tocarla
     * abre el cierre (si se indicó cómo).
     */
    public void mostrarAvisoCierre(String texto, Runnable alTocar) {
        Div aviso = kpi(VaadinIcon.CLOCK, "Recuerde cerrar la caja hoy", texto, "aviso");
        if (alTocar != null) {
            aviso.getElement().setAttribute("title", "Cerrar la caja ahora");
            aviso.addClickListener(e -> alTocar.run());
        }
        barraEstadoTurno.add(aviso);
    }

    public void mostrarCajaCerrada(String nombreCaja) {
        barraEstadoTurno.removeAll();
        Div estado = kpi(VaadinIcon.LOCK, (nombreCaja != null ? nombreCaja : "Caja") + " cerrada",
                "Abra la caja para vender [Alt+A]", "cerrada");
        permitirCambiarCaja(estado);
        barraEstadoTurno.add(estado);
    }

    /** Con más de una caja: tocar el estado cambia la caja de esta computadora. */
    private Runnable onCambiarCaja;

    public void setOnCambiarCaja(Runnable onCambiarCaja) {
        this.onCambiarCaja = onCambiarCaja;
    }

    private void permitirCambiarCaja(Div estado) {
        if (onCambiarCaja == null) {
            return;
        }
        estado.getStyle().set("cursor", "pointer");
        estado.getElement().setAttribute("title", "Cambiar la caja de esta computadora");
        estado.addClickListener(e -> onCambiarCaja.run());
    }

    /**
     * Mosaico del estado del turno: ícono, etiqueta pequeña y valor grande.
     * {@code tipo} da el color (pc-kpi-estado, -total, -fiado, -cerrada...).
     */
    private static Div kpi(VaadinIcon icono, String etiqueta, String valor, String tipo) {
        Div k = new Div();
        k.addClassNames("pc-kpi", "pc-kpi-" + tipo);
        if (icono != null) {
            Icon i = icono.create();
            i.addClassName("pc-kpi-icono");
            k.add(i);
        }
        com.vaadin.flow.component.html.Span et = new com.vaadin.flow.component.html.Span(etiqueta);
        et.addClassName("pc-kpi-etiqueta");
        com.vaadin.flow.component.html.Span va = new com.vaadin.flow.component.html.Span(valor);
        va.addClassName("pc-kpi-valor");
        Div textos = new Div(et, va);
        textos.addClassName("pc-kpi-textos");
        k.add(textos);
        return k;
    }

    public void setAutorizador(java.util.function.BiConsumer<String, Consumer<String>> autorizador) {
        this.autorizador = autorizador;
    }

    public void setOnVentasCambiadas(Runnable onVentasCambiadas) {
        this.onVentasCambiadas = onVentasCambiadas;
    }

    public void actualizarEstadoCaja(boolean cajaAbierta) {

        btnAbrirCaja.setVisible(!cajaAbierta);
        btnCerrarCaja.setVisible(cajaAbierta);
        btnMovimientoPos.setEnabled(cajaAbierta);
    }

    // ============================================================
    // DEVOLUCIÓN
    // ============================================================
    private void abrirModalBuscarFactura(String usuarioDevolucion) {

        Dialog dialogBuscar = new Dialog();
        dialogBuscar.setHeaderTitle("Buscar Factura para Devolución");
        dialogBuscar.addClassName("pos-dialogo");
        dialogBuscar.setWidth("min(700px, 95vw)");

        TextField txtCodigo = new TextField("Número de Factura");
        txtCodigo.setPlaceholder("Ej: 1045");
        txtCodigo.setWidthFull();
        txtCodigo.setAutofocus(true);

        Button btnBuscar = new Button("Buscar [Enter]", new Icon(VaadinIcon.SEARCH));
        btnBuscar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btnBuscar.addClickShortcut(Key.ENTER);

        HorizontalLayout searchLayout = new HorizontalLayout(txtCodigo, btnBuscar);
        searchLayout.setAlignItems(FlexComponent.Alignment.END);
        searchLayout.setWidthFull();

        btnBuscar.addClickListener(e -> {
            String codigo = txtCodigo.getValue();
            if (codigo == null || codigo.trim().isEmpty()) {
                Notification.show("Ingrese un número de factura válido", 3000, Notification.Position.MIDDLE);
                return;
            }

            // El código de factura es numérico: evita la excepción con texto
            int codigoFactura;
            try {
                codigoFactura = Integer.parseInt(codigo.trim());
            } catch (NumberFormatException ex) {
                Notification.show("El número de factura debe ser numérico", 3000, Notification.Position.MIDDLE)
                        .addThemeVariants(NotificationVariant.LUMO_WARNING);
                return;
            }

            // Buscar factura en la base de datos
            FacturaDeVenta factura = this.facturaDeVentaService.getFactura(codigoFactura);

            if (factura != null) {

                if (Boolean.TRUE.equals(factura.getAnulada())) {
                    Notification.show("La factura ya está totalmente anulada/devuelta.", 3000, Notification.Position.MIDDLE)
                            .addThemeVariants(NotificationVariant.LUMO_ERROR);
                    return;
                }

                dialogBuscar.close();

                // Abrir el modal de selección de ítems (Modal 2)
                DialogoDevolucionVenta dialogoDev = new DialogoDevolucionVenta(
                        factura,
                        this.facturaDeVentaService,
                        usuarioDevolucion, // el conectado o el supervisor que autorizó
                        () -> {
                            Notification.show("Devolución completada con éxito", 3000, Notification.Position.TOP_CENTER);
                            refrescarExistencias();
                            if (onVentasCambiadas != null) {
                                onVentasCambiadas.run();
                            }
                        }
                );
                dialogoDev.open();

            } else {
                Notification.show("No se encontró ninguna factura con el código: " + codigo, 3000, Notification.Position.MIDDLE)
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });

        VerticalLayout content = new VerticalLayout(searchLayout);
        dialogBuscar.add(content);

        Button btnCerrar = new Button("Cancelar [Esc]", e -> dialogBuscar.close());
        dialogBuscar.getFooter().add(btnCerrar);

        dialogBuscar.open();
    }
}
