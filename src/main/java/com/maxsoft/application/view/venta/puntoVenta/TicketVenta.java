
package com.maxsoft.application.view.venta.puntoVenta;

import com.maxsoft.application.modelo.Cliente;
import com.maxsoft.application.modelo.Delivery;
import com.maxsoft.application.modelo.DetalleFacturaDeVenta;
import com.maxsoft.application.modelo.EstadoFactura;
import com.maxsoft.application.modelo.TipoVenta;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.data.provider.ListDataProvider;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class TicketVenta {

    // DecimalFormat no es thread-safe: una instancia por ticket en lugar de una
    // estática compartida entre todas las sesiones.
    private final DecimalFormat MONEDA_FORMAT = new DecimalFormat("#,##0.00");
    private String id;
    private final int numeroTicket;
    private Cliente cliente;
    private Delivery delivery;
    private TipoVenta tipoVenta;
    private EstadoFactura estadoFactura;
    private final List<DetalleFacturaDeVenta> items = new ArrayList<>();
    private final ListDataProvider<DetalleFacturaDeVenta> dataProvider = new ListDataProvider<>(items);
    private final Grid<DetalleFacturaDeVenta> grid = new Grid<>(DetalleFacturaDeVenta.class, false);
    private final Span totalSpan = new Span("RD$ 0.00");
    private String nombreCliente;
    private String direccion;
    /** Supervisor que autorizó vender de lotes vencidos en este ticket (null = sin autorización). */
    private String autorizadoLoteVencidoPor;
    /**
     * Con cuánto pagó el cliente (cobro) o con cuánto va a pagar (delivery),
     * para mostrar la devuelta después de facturar. null = exacto / no se dijo.
     */
    private BigDecimal efectivoRecibido;

    /** Vacíos que trajo el cliente (código del envase → cantidad); lo llena el diálogo de vacíos. */
    private final java.util.Map<Integer, Integer> vaciosRecibidos = new java.util.LinkedHashMap<>();

    public java.util.Map<Integer, Integer> getVaciosRecibidos() {
        return vaciosRecibidos;
    }

    /** Envases que se le fían al cliente en esta venta a crédito (código del envase → cantidad). */
    private final java.util.Map<Integer, Integer> envasesFiados = new java.util.LinkedHashMap<>();

    public java.util.Map<Integer, Integer> getEnvasesFiados() {
        return envasesFiados;
    }

    public BigDecimal getEfectivoRecibido() {
        return efectivoRecibido;
    }

    public void setEfectivoRecibido(BigDecimal efectivoRecibido) {
        this.efectivoRecibido = efectivoRecibido;
    }

    public String getAutorizadoLoteVencidoPor() {
        return autorizadoLoteVencidoPor;
    }

    public void setAutorizadoLoteVencidoPor(String autorizadoLoteVencidoPor) {
        this.autorizadoLoteVencidoPor = autorizadoLoteVencidoPor;
    }

    /**
     * Quien autorizó fiar esta venta por encima del límite de crédito del
     * cliente (null = sin autorización). El POS la borra al abrir el fiado; si
     * la venta se para por otra causa antes de usarla, se reusa sin pedir la
     * clave otra vez (el servidor la consume al guardar y vence a los 5 min).
     */
    private String autorizadoSobreLimitePor;

    /**
     * Cómo paga el cliente la venta de contado (efectivo, tarjeta,
     * transferencia o mixto). Vacío = todo en efectivo.
     */
    private java.util.List<com.maxsoft.application.util.PagoVentaUtil.Pago> pagos = new java.util.ArrayList<>();

    public java.util.List<com.maxsoft.application.util.PagoVentaUtil.Pago> getPagos() {
        return pagos;
    }

    public void setPagos(java.util.List<com.maxsoft.application.util.PagoVentaUtil.Pago> pagos) {
        this.pagos = pagos != null ? new java.util.ArrayList<>(pagos) : new java.util.ArrayList<>();
    }

    public String getAutorizadoSobreLimitePor() {
        return autorizadoSobreLimitePor;
    }

    public void setAutorizadoSobreLimitePor(String autorizadoSobreLimitePor) {
        this.autorizadoSobreLimitePor = autorizadoSobreLimitePor;
    }

    // 1. Definir la interfaz funcional para notificar cuando se pida editar una fila
    @FunctionalInterface
    public interface AccionEditarDetalle {

        void ejecutar(DetalleFacturaDeVenta detalle);
    }

    public TicketVenta(int numeroTicket, String id) {
        this.numeroTicket = numeroTicket;
        this.id = id;

        // Asignar el DataProvider al Grid
        this.grid.setDataProvider(this.dataProvider);

        totalSpan.getStyle()
                .set("font-size", "1.8rem")
                .set("font-weight", "bold")
                .set("color", "var(--lumo-primary-color)");
    }

    /**
     * Permite escuchar el doble clic sobre cualquier fila del Grid de este
     * ticket.
     *
     * @param listener
     */
    public void alHacerDobleClicEnFila(AccionEditarDetalle listener) {

        grid.addItemDoubleClickListener(e -> {

            DetalleFacturaDeVenta item = e.getItem();

            if (item != null && listener != null) {
                grid.select(item); // Garantizar la selección visual
                listener.ejecutar(item);
            }
        });

    }

    /**
     * Retorna el elemento seleccionado actualmente en el Grid (útil para atajos
     * de teclado).
     *
     * @return
     */
    public Optional<DetalleFacturaDeVenta> getDetalleSeleccionado() {
        return grid.getSelectedItems().stream().findFirst();
    }

    // ... (Tus métodos getters y setters actuales se mantienen igual) ...
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    /**
     * Nombre que el cajero le puso al ticket (ej. "29-5"), o null si conserva
     * el nombre automático "Venta N". En los delivery se usa como dirección
     * de entrega.
     */
    public String getNombrePersonalizado() {
        if (id == null || id.isBlank() || id.trim().matches("Venta \\d+")) {
            return null;
        }
        return id.trim();
    }

    /**
     * Dirección de entrega de un delivery: la escrita en el diálogo o, si está
     * vacía, el nombre personalizado del ticket. Devuelve null si no hay
     * ninguna de las dos: en ese caso el diálogo debe pedirla.
     */
    public String direccionEntrega(String escrita) {
        // Cualquier formato ("29-8", "29 5", "C/5 #12 casa azul"): se guarda
        // tal cual se escribió, igual que el nombre del ticket. Solo se quitan
        // los espacios de los extremos y los repetidos.
        if (escrita != null && !escrita.isBlank()) {
            return escrita.trim().replaceAll("\\s+", " ");
        }
        return getNombrePersonalizado();
    }

    public String getNombreCliente() {
        return nombreCliente;
    }

    public void setNombreCliente(String nombreCliente) {
        this.nombreCliente = nombreCliente;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public int getNumeroTicket() {
        return numeroTicket;
    }

    public List<DetalleFacturaDeVenta> getItems() {
        return items;
    }

    public ListDataProvider<DetalleFacturaDeVenta> getDataProvider() {
        return dataProvider;
    }

    public Grid<DetalleFacturaDeVenta> getGrid() {
        return grid;
    }

    public EstadoFactura getEstadoFactura() {
        return estadoFactura;
    }

    public void setEstadoFactura(EstadoFactura estadoFactura) {
        this.estadoFactura = estadoFactura;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
    }

    public Delivery getDelivery() {
        return delivery;
    }

    public void setDelivery(Delivery delivery) {
        this.delivery = delivery;
    }

    public TipoVenta getTipoVenta() {
        return tipoVenta;
    }

    public void setTipoVenta(TipoVenta tipoVenta) {
        this.tipoVenta = tipoVenta;
    }

    public Span getTotalSpan() {
        return totalSpan;
    }

    public BigDecimal getTotalAmount() {

        BigDecimal subTotal = BigDecimal.ZERO; // Inicializar en CERO

        for (DetalleFacturaDeVenta det : items) {
            // Multiplicamos cantidad por precio y acumulamos el resultado en subTotal
            if (det.getCantidad() == null || det.getPrecioVenta() == null) {
                continue;
            }
            BigDecimal totalItem = det.getCantidad().multiply(det.getPrecioVenta());
            subTotal = subTotal.add(totalItem);
        }

        return subTotal;

    }

    public void updateUI() {
        dataProvider.refreshAll();
        totalSpan.setText("RD$ " + MONEDA_FORMAT.format(getTotalAmount()));
    }
}
