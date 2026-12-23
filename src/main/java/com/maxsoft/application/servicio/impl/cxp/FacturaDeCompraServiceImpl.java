/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.maxsoft.application.servicio.impl.cxp;

import com.maxsoft.application.modelo.CajaTurno;
import com.maxsoft.application.modelo.CondicionPago;
import com.maxsoft.application.modelo.DetalleFacturaDeCompra;
import com.maxsoft.application.modelo.DetalleRecepcionMercancia;
import com.maxsoft.application.modelo.EstadoFactura;
import com.maxsoft.application.modelo.FacturaDeCompra;
import com.maxsoft.application.modelo.Proveedor;
import com.maxsoft.application.modelo.RecepcionMercancia;
import com.maxsoft.application.modelo.TipoCompra;
import com.maxsoft.application.modelo.Usuario;
import com.maxsoft.application.repo.FacturaDeCompraRepo;
import com.maxsoft.application.servicio.interfaces.cxp.FacturaDeCompraService;
import com.maxsoft.application.servicio.interfaces.venta.CajaService;
import com.maxsoft.application.util.ClaseUtil;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FacturaDeCompraServiceImpl implements FacturaDeCompraService {

    /** Revisa en el servicio que el rol pueda hacer la operación (no solo en la pantalla). */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.seguridad.Permisos permisos;

    /** Quien está conectado (o SISTEMA): reemplaza los "Admin" de relleno. */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.seguridad.UsuarioActual usuarioActual;

    @Autowired
    FacturaDeCompraRepo repo;

    @Autowired
    private CajaService cajaService;

    @Autowired
    private com.maxsoft.application.repo.ReciboDeEgresoRepo reciboDeEgresoRepo;

    @Override
    public FacturaDeCompra guardar(FacturaDeCompra obj) {
        permisos.exigir(com.maxsoft.application.enums.Permiso.CXP_REGISTRAR_FACTURA);
        return repo.save(obj);
    }

    @Override
    public FacturaDeCompra getFactura(int codigo) {
        return repo.getFactura(codigo);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public FacturaDeCompra procesarFactura(RecepcionMercancia recepcionGuardada, List<DetalleRecepcionMercancia> listaDet) {

        // 2. Crear la factura de compra vinculándola a la recepción
        FacturaDeCompra factura = new FacturaDeCompra();
        factura.setRecepcionMercancia(recepcionGuardada); // <--- Aquí aseguraramos la trazabilidad
        factura.setProveedor(recepcionGuardada.getProveedor());
        factura.setNumeroFactura(recepcionGuardada.getNumeroDocumento());
        factura.setNcf(recepcionGuardada.getNumeroDocumento());
        factura.setCondicionPago(recepcionGuardada.getCondicionPago());
        // La factura lleva la fecha de la recepción (la que se eligió en pantalla)
        Date fecha = fechaDe(recepcionGuardada);
        factura.setFecha(fecha);

        Proveedor proveedor = recepcionGuardada.getProveedor();
        // Asignación de estados según condición de pago
        // Estado: 1 = PENDIENTE, 2 = PAGADA. Nace pendiente; si es de contado, el
        // recibo de egreso que se genera enseguida la pasa a PAGADA.
        if (recepcionGuardada.getCondicionPago().getCodigo() == 2) {//Credito
            int diasCredito = proveedor.getPlazo() != null ? proveedor.getPlazo().getDias() : 0;
            factura.setFechaVencimiento(vencimiento(fecha, diasCredito));
        } else {
            factura.setFechaVencimiento(fecha);
        }
        factura.setEstado(new EstadoFactura(1));

        List<DetalleFacturaDeCompra> detallesFact = new ArrayList<>();
        for (DetalleRecepcionMercancia item : listaDet) {
            detallesFact.add(lineaDeRecepcion(factura, item));
        }


        factura.setTipoCompra(new TipoCompra(proveedor.getTipoSuplidor().getCodigo()));
        factura.setNombreProveedor(proveedor.getNombre());
        factura.setAnulada(false);
        factura.setConcepto("Factura por recepcion de inv no." + recepcionGuardada.getCodigo());
        factura.setNombreEstado("PENDIENTE");
        factura.setUsuario(usuarioActual.entidad());
        factura.setNombreUsaurio(usuarioActual.nombre(recepcionGuardada.getNombreUsuario()));

        factura.setSubTotal(recepcionGuardada.getSubtotal());
        factura.setTotalItbis(recepcionGuardada.getTotalItbis());
        factura.setTotalIsr(BigDecimal.ZERO);
        factura.setTotal(recepcionGuardada.getTotal());
        factura.setTotalPagado(BigDecimal.ZERO);
        factura.setTotalPendiente(recepcionGuardada.getTotal());

        factura.setDetalleFacturaDeCompraCollection(detallesFact);

        FacturaDeCompra factDb = repo.save(factura);

        return factDb;
    }

    @Override
    public List<FacturaDeCompra> getLista() {
        return repo.findAll();
    }

    @Override
    public List<FacturaDeCompra> getEntre(LocalDate desde, LocalDate hasta) {
        return repo.entre(com.maxsoft.application.util.RangoFechas.inicio(desde),
                com.maxsoft.application.util.RangoFechas.finExclusivo(hasta));
    }

    @Override
    public List<DetalleFacturaDeCompra> getDetalle(int obj) {
        return repo.getDetalle(obj);
    }

    @Autowired
    private com.maxsoft.application.repo.EmpresaRepo empresaRepo;

    @Override
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public byte[] pdf(Integer codigo) {
        FacturaDeCompra f = repo.findById(codigo)
                .orElseThrow(() -> new IllegalArgumentException("La factura de compra #" + codigo + " no existe."));
        List<com.maxsoft.application.modelo.DetalleReciboDeEgreso> pagos = f.getDetalleReciboDeEgresoCollection() != null
                ? List.copyOf(f.getDetalleReciboDeEgresoCollection()) : List.of();
        return com.maxsoft.application.reporte.compra.FacturaCompraPdf.generar(f, repo.getDetalle(codigo), pagos,
                empresaRepo.findFirstByOrderByCodigoAsc().orElse(null), usuarioActual.nombre(null));
    }

    /**
     * Anula la factura de compra. Debe estar sin pagos vigentes: los recibos de
     * egreso se anulan antes (así se reversa también la caja).
     */
    @Transactional(rollbackFor = Exception.class)
    @Override
    public FacturaDeCompra anularFactura(Integer idFactura, String motivoAnulacion) {
        permisos.exigir(com.maxsoft.application.enums.Permiso.CXP_ANULAR);

        FacturaDeCompra factura = repo.findById(idFactura)
                .orElseThrow(() -> new IllegalArgumentException("La factura de compra #" + idFactura + " no existe."));
        if (Boolean.TRUE.equals(factura.getAnulada())) {
            throw new IllegalStateException("La factura de compra #" + idFactura + " ya está anulada.");
        }
        Double pagado = reciboDeEgresoRepo.getPagoFacturaCompra(idFactura);
        if (pagado != null && pagado > 0) {
            throw new IllegalStateException("La factura de compra #" + idFactura + " tiene pagos vigentes por RD$ "
                    + String.format("%,.2f", pagado) + ". Anule primero sus recibos de egreso.");
        }

        factura.setAnulada(true);
        factura.setFechaAnulada(new Date());
        factura.setFechaActualizacion(java.time.LocalDateTime.now());
        factura.setNombreEstado("ANULADA");
        factura.setTotalPagado(BigDecimal.ZERO);
        factura.setTotalPendiente(BigDecimal.ZERO);
        String nota = "ANULADA" + (motivoAnulacion != null && !motivoAnulacion.isBlank() ? ": " + motivoAnulacion.trim() : "");
        factura.setConcepto(factura.getConcepto() != null ? factura.getConcepto() + " | " + nota : nota);
        return repo.save(factura);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FacturaDeCompra> getFacturasDeRecepcion(Integer recepcion) {
        return repo.findByRecepcionMercanciaCodigo(recepcion);
    }

    @Override
    public FacturaDeCompra procesarFacturaInformal(RecepcionMercancia recepcionGuardada, List<DetalleRecepcionMercancia> listaDet) {

        // 2. Crear la factura de compra vinculándola a la recepción
        FacturaDeCompra factura = new FacturaDeCompra();
        factura.setRecepcionMercancia(recepcionGuardada); // <--- Aquí aseguraramos la trazabilidad
        factura.setProveedor(recepcionGuardada.getProveedor());

        // Generar un correlativo interno automático para proveedores informales
        String codigoInformal = "REC-INF-" + System.currentTimeMillis();

        factura.setNumeroFactura(codigoInformal);
        factura.setNcf(recepcionGuardada.getNumeroDocumento());
        factura.setCondicionPago(new CondicionPago(1));
        Date fecha = fechaDe(recepcionGuardada);
        factura.setFecha(fecha);

        Proveedor proveedor = recepcionGuardada.getProveedor();
        // Asignación de estados según condición de pago

        factura.setFechaVencimiento(fecha);
        factura.setEstado(new EstadoFactura(1));

        List<DetalleFacturaDeCompra> detallesFact = new ArrayList<>();

        BigDecimal montoTotal = BigDecimal.ZERO;

        for (DetalleRecepcionMercancia item : listaDet) {
            montoTotal = montoTotal.add(item.getTotal());
            detallesFact.add(lineaDeRecepcion(factura, item));
        }

        factura.setTipoCompra(new TipoCompra(2));
        factura.setNombreProveedor(proveedor.getNombre());
        factura.setAnulada(false);
        factura.setConcepto("Factura por recepcion de inv no." + recepcionGuardada.getCodigo());
        factura.setNombreEstado("PENDIENTE");
        factura.setUsuario(usuarioActual.entidad());
        factura.setNombreUsaurio(usuarioActual.nombre(recepcionGuardada.getNombreUsuario()));

        factura.setSubTotal(recepcionGuardada.getSubtotal());
        factura.setTotalItbis(recepcionGuardada.getTotalItbis());
        factura.setTotalIsr(BigDecimal.ZERO);
        factura.setTotal(recepcionGuardada.getTotal());
        factura.setTotalPagado(montoTotal);
        factura.setTotalPendiente(BigDecimal.ZERO);

        factura.setDetalleFacturaDeCompraCollection(detallesFact);

        FacturaDeCompra factDb = repo.save(factura);

        // La salida de efectivo la registra el Recibo de Egreso que genera
        // RecepcionMercanciaServiceImpl (condición de pago contado). Registrarla
        // también aquí la contaba dos veces en la caja.
        return factDb;

    }

    /** Fecha de la recepción (la elegida en pantalla); si no trae, hoy. */
    static Date fechaDe(RecepcionMercancia recepcion) {
        return recepcion.getFecha() != null ? recepcion.getFecha() : new Date();
    }

    /** Vencimiento del crédito contado desde la fecha de la factura. */
    static Date vencimiento(Date fecha, int dias) {
        LocalDate base = fecha.toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDate();
        return ClaseUtil.asDate(base.plusDays(Math.max(dias, 0)));
    }

    /** % de ITBIS real de la línea (0 si es exenta), calculado de sus montos. */
    static BigDecimal porcientoItbis(BigDecimal subTotal, BigDecimal itbis) {
        if (subTotal == null || itbis == null || subTotal.signum() <= 0 || itbis.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        return itbis.multiply(BigDecimal.valueOf(100)).divide(subTotal, 0, java.math.RoundingMode.HALF_UP);
    }

    /**
     * Línea de la factura a partir de la línea recibida. La recepción no maneja
     * descuento ni ISR: van en cero (antes se grababa un descuento fijo de 10 y el
     * ISR igual al ITBIS).
     */
    static DetalleFacturaDeCompra lineaDeRecepcion(FacturaDeCompra factura, DetalleRecepcionMercancia item) {
        DetalleFacturaDeCompra detFact = new DetalleFacturaDeCompra();
        detFact.setFacturaDeCompra(factura);
        detFact.setSubTotal(item.getSubTotal());
        detFact.setTotalItbis(item.getItbis());
        detFact.setTotalIsr(BigDecimal.ZERO);
        detFact.setTotal(item.getTotal());
        detFact.setTotalAPagar(item.getTotal());
        detFact.setTotalDescuento(BigDecimal.ZERO);
        detFact.setOtrosImpuesto(BigDecimal.ZERO);
        detFact.setCantidadFisicaBase(item.getCantidadFisicaBase());
        detFact.setFactorConversion(item.getFactorConversion());
        detFact.setArticuloEmpaque(item.getArticuloEmpaque());
        detFact.setArticulo(item.getArticulo());
        detFact.setCantidad(item.getCantidadRecibida());
        detFact.setDescripcionArticulo(item.getDescripcionArticulo());
        detFact.setPorcientoDescuento(BigDecimal.ZERO);
        detFact.setPorcientoIsr(BigDecimal.ZERO);
        detFact.setPorcientoItbis(porcientoItbis(item.getSubTotal(), item.getItbis()));
        detFact.setPrecioUnitario(item.getPrecioUnitario());
        detFact.setUnidad(item.getUnidad() != null ? item.getUnidad().getCodigo() : null);
        return detFact;
    }

    @Override
    public List<FacturaDeCompra> getListaFactPendiente(int codPro) {
        return repo.getListaFactPendiente(codPro);
    }
}
