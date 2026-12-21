/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.maxsoft.application.view.componente.pos;

import com.maxsoft.application.modelo.Articulo;
import com.maxsoft.application.modelo.ArticuloEmpaque;
import com.maxsoft.application.servicio.interfaces.inventario.InventarioService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Tarjeta del catálogo rápido: una por artículo. Si el artículo se vende en
 * varias presentaciones (Unidad, Caja x12, Fardo x24...) la tarjeta muestra un
 * selector; el precio y los botones actúan sobre la presentación elegida.
 */
public class TarjetaProductoCompo extends VerticalLayout {

    // DecimalFormat no es thread-safe: instancia propia, no estática compartida
    private final DecimalFormat FORMATO_PRECIO = new DecimalFormat("#,##0.00");

    /** Presentaciones del artículo, de menor a mayor factor. */
    private final List<ArticuloEmpaque> presentaciones;
    private ArticuloEmpaque seleccionada;

    private static final String COLOR_POCO = "#c2410c";
    /** Por debajo de esto (si el artículo no tiene mínimo) se avisa "poco" (Configuración). */
    private final BigDecimal pocoPorDefecto;

    private final Span priceLabel = new Span();
    private final Span existenciaLabel = new Span();
    private final List<Button> botonesPresentacion = new ArrayList<>();
    /** Botón "RD$" (venta por monto); apagado si se vende por unidad. */
    private Button pesoBtn;

    /** Existencia actual (unidad base) por código de artículo. */
    private final Function<Integer, BigDecimal> existenciaDeArticulo;
    /** Mostrador frente a su mínimo y a los otros almacenes, por código (puede ser null). */
    private final Function<Integer, InventarioService.EstadoMostrador> estadoDeArticulo;

    public TarjetaProductoCompo(
            List<ArticuloEmpaque> presentacionesArticulo,
            String imageUrl,
            BiConsumer<ArticuloEmpaque, BigDecimal> onCantidadChanged,
            BiConsumer<ArticuloEmpaque, Boolean> onVentaPorMontoRequested,
            Function<Integer, BigDecimal> existenciaDeArticulo,
            Function<Integer, InventarioService.EstadoMostrador> estadoDeArticulo,
            BigDecimal pocoPorDefecto
    ) {
        this.pocoPorDefecto = pocoPorDefecto;
        this.existenciaDeArticulo = existenciaDeArticulo;
        this.estadoDeArticulo = estadoDeArticulo;
        this.presentaciones = new ArrayList<>(presentacionesArticulo);
        this.presentaciones.sort(Comparator.comparing(TarjetaProductoCompo::factorDe));
        // Por defecto la presentación más pequeña (normalmente la unidad)
        this.seleccionada = presentaciones.get(0);

        // Diseños y estilos de la tarjeta
        getStyle().set("background-color", "var(--lumo-base-color)");
        getStyle().set("border", "1px solid var(--lumo-contrast-10pct)");
        getStyle().set("border-radius", "8px");
        getStyle().set("padding", "0.75rem");
        getStyle().set("box-sizing", "border-box");
        setAlignItems(Alignment.CENTER);
        setSpacing(false);

        // Todas las tarjetas de una fila tienen la misma altura
        setHeight("100%");

        // =========================================================
        // ZONA DE INFORMACIÓN (tocarla agrega 1 de la presentación elegida)
        // =========================================================
        Div info = new Div();
        info.setWidthFull();
        info.getStyle()
                .set("display", "flex")
                .set("flex-direction", "column")
                .set("align-items", "center")
                .set("cursor", "pointer");

        String nombre = seleccionada.getNombreArticulo() != null ? seleccionada.getNombreArticulo() : "";

        // Foto del producto: espacio fijo para que todas las tarjetas queden
        // alineadas. Sin foto, o si no carga (servidor apagado), un ícono.
        info.add(crearFoto(com.maxsoft.application.util.ImagenArticuloUtil.paraMostrar(imageUrl), nombre));

        // Título/Descripción: máximo 2 líneas y altura fija para que los
        // precios y botones queden alineados entre tarjetas
        Span nameLabel = new Span(nombre);
        nameLabel.getElement().setAttribute("title", nombre);
        nameLabel.getStyle()
                .set("font-weight", "650")
                .set("font-size", "0.9rem")
                .set("text-align", "center")
                .set("line-height", "1.2")
                .set("min-height", "2.4em")
                .set("display", "-webkit-box")
                .set("-webkit-line-clamp", "2")
                .set("-webkit-box-orient", "vertical")
                .set("overflow", "hidden");

        priceLabel.getStyle()
                .set("color", "var(--lumo-body-text-color)")
                .set("font-weight", "600")
                .set("font-size", "0.95rem")
                .set("margin-top", "0.25rem");

        info.add(nameLabel);

        // Presentación: una sola se muestra como etiqueta; varias, como
        // selector (los botones no agregan al ticket, solo cambian la elegida).
        if (presentaciones.size() == 1) {
            Span presentacionLabel = new Span(textoPresentacion(seleccionada));
            presentacionLabel.getElement().getThemeList().add("badge contrast");
            presentacionLabel.getStyle()
                    .set("font-size", "0.7rem")
                    .set("margin-top", "0.25rem");
            info.add(presentacionLabel);
        } else {
            info.add(crearSelectorPresentacion());
        }

        existenciaLabel.getStyle()
                .set("font-size", "0.75rem")
                .set("font-weight", "600")
                .set("margin-top", "0.15rem");

        info.add(priceLabel, existenciaLabel);
        actualizarSeleccion();

        info.addClickListener(e -> {
            // Por libra / a granel: se pregunta cuánto (libras o pesos);
            // por unidad: agrega 1 como siempre
            if (seVendePorPeso() && onVentaPorMontoRequested != null) {
                onVentaPorMontoRequested.accept(seleccionada, false);
            } else if (onCantidadChanged != null) {
                onCantidadChanged.accept(seleccionada, BigDecimal.ONE);
            }
        });

        // =========================================================
        // BOTONES DE ACCIÓN (anclados al fondo de la tarjeta)
        // =========================================================
        HorizontalLayout controls = new HorizontalLayout();
        controls.setWidthFull();
        controls.setPadding(false);
        controls.setSpacing(true);
        controls.getStyle().set("margin-top", "auto");

        // Nota: el botón "−" se quitó de la tarjeta. Estaba pegado al "+" y se
        // tocaba por error; para quitar o bajar cantidad se usa el ticket
        // (editar cantidad o eliminar la línea).

        // Venta por monto: "dame 50 pesos de queso"
        pesoBtn = new Button("RD$", e -> {
            if (onVentaPorMontoRequested != null && seVendePorPeso()) {
                onVentaPorMontoRequested.accept(seleccionada, true);
            }
        });
        pesoBtn.addThemeVariants(ButtonVariant.LUMO_CONTRAST);
        pesoBtn.getElement().setAttribute("aria-label", "Vender por monto en pesos");
        pesoBtn.getStyle().set("font-weight", "700");
        actualizarBotonPeso();

        // Botón Sumar (+)
        Button plusBtn = new Button(VaadinIcon.PLUS.create(), e -> {
            if (onCantidadChanged != null) {
                onCantidadChanged.accept(seleccionada, BigDecimal.valueOf(1.00));
            }
        });
        plusBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        plusBtn.setTooltipText("Agregar 1");
        plusBtn.getElement().setAttribute("aria-label", "Agregar una unidad");

        controls.add(pesoBtn, plusBtn);
        // Cada botón ocupa la mitad: blancos más grandes para el dedo
        controls.setFlexGrow(1, pesoBtn, plusBtn);
        pesoBtn.getStyle().set("min-width", "0");
        plusBtn.getStyle().set("min-width", "0");

        // Espacio flexible entre la información y los botones
        info.getStyle().set("margin-bottom", "0.5rem");

        add(info, controls);
    }

    /**
     * Recuadro de la foto (alto fijo). La imagen se pide solo cuando la tarjeta
     * aparece en pantalla (lazy); si falla, se oculta y queda el ícono.
     */
    private static Div crearFoto(String url, String nombre) {
        Div marco = new Div();
        marco.addClassName("pc-foto");
        Div sinFoto = new Div(VaadinIcon.PACKAGE.create());
        sinFoto.addClassName("pc-foto-vacia");
        if (url != null) {
            Image img = new Image(url, nombre);
            img.addClassName("pc-foto-img");
            img.getElement().setAttribute("loading", "lazy");
            img.getElement().setAttribute("decoding", "async");
            // Imagen rota: se quita y se muestra el ícono
            img.getElement().setAttribute("onerror",
                    "this.style.display='none';this.nextElementSibling.style.display='flex';");
            sinFoto.getStyle().set("display", "none");
            marco.add(img);
        }
        marco.add(sinFoto);
        return marco;
    }

    /**
     * Botones pequeños "Unidad | Caja x12": el elegido queda resaltado. El
     * clic no llega a la zona de información (no agrega al ticket).
     */
    private Div crearSelectorPresentacion() {

        // Una sola fila compacta: [UND] [PAQ×5] [CAJA×10]. Antes cada botón
        // ocupaba su propia línea y la tarjeta quedaba el doble de alta.
        Div selector = new Div();
        selector.setWidthFull();
        selector.getStyle()
                .set("display", "flex")
                .set("flex-wrap", "wrap")
                .set("justify-content", "center")
                .set("gap", "2px")
                .set("margin-top", "0.25rem");

        for (ArticuloEmpaque ae : presentaciones) {
            Button b = new Button(textoCorto(ae));
            b.addThemeVariants(ButtonVariant.LUMO_SMALL);
            b.getStyle()
                    .set("border-radius", "6px")
                    .set("margin", "0")
                    .set("font-size", "0.68rem")
                    .set("font-weight", "700")
                    .set("height", "1.6rem")
                    .set("min-width", "0")
                    .set("padding", "0 0.4em")
                    .set("white-space", "nowrap");
            b.setTooltipText(textoPresentacion(ae) + " — RD$ " + FORMATO_PRECIO.format(precioDe(ae)));
            // Que el clic no burbujee a la zona de información
            b.getElement().addEventListener("click", ev -> {
            }).stopPropagation();
            b.addClickListener(e -> {
                seleccionada = ae;
                actualizarSeleccion();
            });
            botonesPresentacion.add(b);
            selector.add(b);
        }
        return selector;
    }

    /** Refresca el precio, el botón resaltado y el borde según la elegida. */
    private void actualizarSeleccion() {

        priceLabel.setText("RD$ " + FORMATO_PRECIO.format(precioDe(seleccionada)));

        for (int i = 0; i < botonesPresentacion.size(); i++) {
            Button b = botonesPresentacion.get(i);
            if (presentaciones.get(i) == seleccionada) {
                b.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            } else {
                b.removeThemeVariants(ButtonVariant.LUMO_PRIMARY);
            }
        }

        // Caja, fardo, paquete...: borde azul para no confundirla con la unidad
        if (esEmpaqueMultiple(seleccionada)) {
            getStyle().set("border", "1px solid var(--lumo-primary-color-50pct)");
            getStyle().set("border-top", "4px solid var(--lumo-primary-color)");
        } else {
            getStyle().set("border", "1px solid var(--lumo-contrast-10pct)");
            getStyle().remove("border-top");
        }

        actualizarExistencia();
        actualizarBotonPeso();
    }

    /** true si la presentación elegida se vende por libra, pesada o a granel. */
    private boolean seVendePorPeso() {
        return com.maxsoft.application.util.LineaPosUtil.permiteDecimales(seleccionada);
    }

    /** "RD$" solo para lo que se vende por peso; por unidad queda apagado. */
    private void actualizarBotonPeso() {
        if (pesoBtn == null) {
            return; // aún en el constructor
        }
        boolean porPeso = seVendePorPeso();
        pesoBtn.setEnabled(porPeso);
        pesoBtn.setTooltipText(porPeso
                ? "Vender por monto: cuántos pesos quiere el cliente"
                : "Se vende por unidad: no se vende por monto");
    }

    /**
     * Muestra cuánto queda en la presentación elegida: verde si hay, naranja si
     * queda poco (mínimo del artículo, o 5 si no tiene) y rojo "Agotado" sin
     * existencia (la tarjeta se ve apagada, pero se puede tocar: la alerta de
     * existencia decide). Los artículos no inventariables no muestran nada.
     */
    public void actualizarExistencia() {

        Articulo articulo = seleccionada.getArticulo();
        if (articulo == null || !articulo.getInventariable()) {
            existenciaLabel.setVisible(false);
            getStyle().remove("opacity");
            return;
        }

        BigDecimal base = existenciaDeArticulo != null ? existenciaDeArticulo.apply(articulo.getCodigo()) : null;
        if (base == null) {
            base = articulo.getExistencia() != null ? articulo.getExistencia() : BigDecimal.ZERO;
        }

        BigDecimal factor = factorDe(seleccionada);
        BigDecimal enPresentacion = factor.signum() > 0
                ? base.divide(factor, 2, RoundingMode.DOWN)
                : base;
        // Cajas, fardos...: solo enteras; la unidad puede tener decimales (libras)
        if (esEmpaqueMultiple(seleccionada)) {
            enPresentacion = enPresentacion.setScale(0, RoundingMode.DOWN);
        }

        InventarioService.EstadoMostrador estado = estadoDeArticulo != null
                ? estadoDeArticulo.apply(articulo.getCodigo()) : null;

        // "Poco" se mide contra el mínimo del mostrador (lo que se vende de
        // aquí); si no tiene, el mínimo del artículo; si tampoco, un valor fijo
        BigDecimal minimo;
        if (estado != null && estado.minimo() != null && estado.minimo().signum() > 0) {
            minimo = estado.minimo();
        } else if (articulo.getMinimo() != null && articulo.getMinimo().signum() > 0) {
            minimo = articulo.getMinimo();
        } else {
            minimo = pocoPorDefecto;
        }

        // Mostrador en su mínimo (o agotado) y hay en otro almacén: se dice
        // cuánto hay atrás, para que lo traigan con un traslado
        String atras = "";
        if (estado != null && estado.tocaTrasladar()) {
            BigDecimal otros = enPresentacion(estado.enOtrosAlmacenes(), factor);
            atras = " · " + (otros.signum() > 0 ? otros.stripTrailingZeros().toPlainString() : "hay")
                    + " en almacén";
            existenciaLabel.getElement().setAttribute("title",
                    "Hay en otro almacén: haga un traslado al mostrador");
        } else {
            existenciaLabel.getElement().removeAttribute("title");
        }

        existenciaLabel.setVisible(true);
        if (enPresentacion.signum() <= 0) {
            existenciaLabel.setText("Agotado" + atras);
            existenciaLabel.getStyle().set("color", atras.isEmpty()
                    ? "var(--lumo-error-text-color)"
                    : COLOR_POCO);
            getStyle().set("opacity", "0.6");
        } else {
            String cantidad = enPresentacion.stripTrailingZeros().toPlainString();
            existenciaLabel.setText("Quedan " + cantidad + atras);
            existenciaLabel.getStyle().set("color", base.compareTo(minimo) <= 0 || !atras.isEmpty()
                    ? COLOR_POCO
                    : "var(--lumo-success-text-color)");
            getStyle().remove("opacity");
        }
    }

    /** Unidades base llevadas a la presentación elegida (enteras si es caja, fardo...). */
    private BigDecimal enPresentacion(BigDecimal base, BigDecimal factor) {
        BigDecimal valor = factor.signum() > 0 ? base.divide(factor, 2, RoundingMode.DOWN) : base;
        return esEmpaqueMultiple(seleccionada) ? valor.setScale(0, RoundingMode.DOWN) : valor;
    }

    private static BigDecimal factorDe(ArticuloEmpaque ae) {
        return ae.getFactorConversion() != null ? ae.getFactorConversion() : BigDecimal.ONE;
    }

    private static BigDecimal precioDe(ArticuloEmpaque ae) {
        return ae.getPrecioVenta() != null ? ae.getPrecioVenta() : BigDecimal.ZERO;
    }

    /**
     * true si la presentación agrupa varias unidades base (factor mayor que 1).
     */
    private static boolean esEmpaqueMultiple(ArticuloEmpaque ae) {
        return factorDe(ae).compareTo(BigDecimal.ONE) > 0;
    }

    /**
     * Texto de la presentación: "Unidad", "Caja x12", etc.
     */
    private static String textoPresentacion(ArticuloEmpaque ae) {

        String unidad = (ae.getUnidadEmpaque() != null && ae.getUnidadEmpaque().getDescripcion() != null)
                ? ae.getUnidadEmpaque().getDescripcion()
                : "Unidad";

        BigDecimal factor = ae.getFactorConversion();
        if (factor != null && factor.compareTo(BigDecimal.ONE) != 0) {
            return unidad + " x" + factor.stripTrailingZeros().toPlainString();
        }
        return unidad;
    }

    /**
     * Texto corto para el selector: "UND", "PAQ×5", "CAJA×10". El nombre
     * completo y el precio quedan en el tooltip.
     */
    private static String textoCorto(ArticuloEmpaque ae) {
        // La misma abreviatura que la columna "Unidad" del ticket
        return com.maxsoft.application.util.LineaPosUtil.presentacionCorta(ae);
    }

    /** Presentación elegida en este momento. */
    public ArticuloEmpaque getArticulo() {
        return seleccionada;
    }
}
