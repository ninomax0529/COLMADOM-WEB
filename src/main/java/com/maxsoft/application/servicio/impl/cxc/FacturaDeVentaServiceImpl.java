/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.maxsoft.application.servicio.impl.cxc;

import com.maxsoft.application.dto.SolicitudDevolucionDto;
import com.maxsoft.application.modelo.Almacen;
import com.maxsoft.application.modelo.Articulo;
import com.maxsoft.application.modelo.CajaTurno;
import com.maxsoft.application.modelo.DetalleFacturaDeVenta;
import com.maxsoft.application.modelo.EntradaInventario;
import com.maxsoft.application.modelo.FacturaDeVenta;
import com.maxsoft.application.modelo.ReciboDeIngreso;
import com.maxsoft.application.servicio.interfaces.cxc.CuentaPorCobrarService;
import com.maxsoft.application.servicio.interfaces.cxc.ReciboDeIngresoService;
import com.maxsoft.application.servicio.interfaces.inventario.AlmacenService;
import com.maxsoft.application.servicio.interfaces.inventario.ArticuloService;
import com.maxsoft.application.servicio.interfaces.inventario.EntradaDeInventarioService;
import com.maxsoft.application.servicio.interfaces.inventario.LoteService;
import com.maxsoft.application.servicio.interfaces.inventario.LoteVencidoException;
import com.maxsoft.application.servicio.interfaces.inventario.InventarioService;
import com.maxsoft.application.servicio.interfaces.inventario.SalidaInventarioService;
import com.maxsoft.application.servicio.interfaces.venta.CajaService;
import com.maxsoft.application.servicio.interfaces.cxc.FacturaDeVentaService;
import com.maxsoft.application.view.venta.puntoVenta.TicketVenta;
import com.maxsoft.application.util.CalculoFacturaUtil;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.maxsoft.application.repo.FacturaDeventaRepo;
import com.maxsoft.application.repo.FormaPagoFacturaVentaRepo;
import com.maxsoft.application.modelo.FormaPagoFacturaVenta;
import com.maxsoft.application.enums.FormaPago;
import com.maxsoft.application.util.PagoVentaUtil;
import com.maxsoft.application.util.PagoReciboUtil;
import com.maxsoft.application.util.ReembolsoUtil;

@Service
public class FacturaDeVentaServiceImpl implements FacturaDeVentaService {

    /** Revisa en el servicio que el rol pueda hacer la operación (no solo en la pantalla). */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.seguridad.Permisos permisos;

    /** Quien está conectado (o SISTEMA): reemplaza los "Admin" de relleno. */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.seguridad.UsuarioActual usuarioActual;

    private static final Logger log = LoggerFactory.getLogger(FacturaDeVentaServiceImpl.class);

    /** Lo que queda anotado en los lotes vendidos sin clave cuando Configuración lo permite. */
    public static final String AVISO_SIN_CLAVE = "Con aviso (Configuración)";

    @Autowired
    private com.maxsoft.application.servicio.interfaces.configuracion.ConfiguracionService configuracion;

    @Autowired
    private FacturaDeventaRepo facttRepo;

    @Autowired
    private CajaService cajaService;

    @Autowired
    private InventarioService inventarioService;
    @Autowired
    private EntradaDeInventarioService entradaInventarioService;
    @Autowired
    SalidaInventarioService salidaInventarioService;
    @Autowired
    ReciboDeIngresoService reciboDeIngresoService;
    @Autowired
    CuentaPorCobrarService cuentaPorCobrarService;

    @Autowired
    ArticuloService articuloService;
    @Autowired
    AlmacenService almacenService;
    @Autowired
    LoteService loteService;
    @Autowired
    com.maxsoft.application.servicio.interfaces.inventario.EnvaseService envaseService;
    @Autowired
    FormaPagoFacturaVentaRepo formaPagoRepo;
    @Autowired
    com.maxsoft.application.repo.FormaPagoDevolucionVentaRepo formaPagoDevolucionRepo;
    @Autowired
    com.maxsoft.application.repo.EmpresaRepo empresaRepo;
    @Autowired
    com.maxsoft.application.repo.DevolucionVentaRepo devolucionVentaRepo;
    @Autowired
    com.maxsoft.application.repo.DetalleDevolucionVentaRepo detalleDevolucionVentaRepo;

    @Transactional(rollbackFor = Exception.class)
    @Override
    public FacturaDeVenta procesarVenta(TicketVenta ticketVenta, String nombreUsuario) {
        permisos.exigir(com.maxsoft.application.enums.Permiso.VENTA_POS);

        // 1. Validación de Caja
        CajaTurno turnoActual = cajaService.obtenerCajaAbierta()
                .orElseThrow(() -> new IllegalStateException("Debe abrir una caja antes de registrar movimientos de POS"));
        // Un turno de otro día no vende (también al fiado, que no mueve la gaveta)
        cajaService.exigirVigente(turnoActual);

        // 2. Validaciones de Negocio e Inventario
        if (ticketVenta.getItems() == null || ticketVenta.getItems().isEmpty()) {
            throw new IllegalArgumentException("La factura no tiene detalle.");
        }

        // Se vende del almacén de venta (mostrador), no del principal
        Almacen alm = this.almacenService.getAlmacen(InventarioService.ALMACEN_VENTA);
        java.util.Map<Integer, BigDecimal> requeridoBasePorArticulo = new java.util.LinkedHashMap<>();

        for (DetalleFacturaDeVenta det : ticketVenta.getItems()) {

            BigDecimal cantidad = det.getCantidad() != null ? det.getCantidad() : BigDecimal.ZERO;

            if (cantidad.compareTo(BigDecimal.ZERO) <= 0) {

                throw new IllegalArgumentException("El artículo '"
                        + (det.getDescripcionArticulo() != null ? det.getDescripcionArticulo() : "Desconocido")
                        + "' tiene la cantidad en cero o no válida.");
            }

            // Decimales (2.5) solo en libra / pesado / fraccionado
            if (com.maxsoft.application.util.LineaPosUtil.tieneDecimales(cantidad)
                    && !com.maxsoft.application.util.LineaPosUtil.permiteDecimales(det.getArticuloEmpaque())) {
                throw new IllegalArgumentException("'"
                        + (det.getDescripcionArticulo() != null ? det.getDescripcionArticulo() : "Desconocido")
                        + "' se vende por unidad: la cantidad debe ser entera.");
            }

            // Asignación de almacén predeterminado
            det.setAlmacen(alm);
            det.setNombreAlmacen(alm.getNombre());

            // Acumular en UNIDAD BASE por artículo (un mismo artículo puede
            // venir en varias presentaciones: unidad, caja, fardo...)
            if (det.getArticulo() != null && det.getArticulo().getCodigo() != null
                    && Boolean.TRUE.equals(det.getArticulo().getInventariable())) {

                BigDecimal factor = (det.getArticuloEmpaque() != null
                        && det.getArticuloEmpaque().getFactorConversion() != null
                        && det.getArticuloEmpaque().getFactorConversion().signum() > 0)
                        ? det.getArticuloEmpaque().getFactorConversion()
                        : BigDecimal.ONE;
                requeridoBasePorArticulo.merge(det.getArticulo().getCodigo(),
                        cantidad.multiply(factor), BigDecimal::add);
            }
        }

        // Validar stock antes de guardar nada (respeta "permitir venta sin existencia")
        for (java.util.Map.Entry<Integer, BigDecimal> req : requeridoBasePorArticulo.entrySet()) {
            inventarioService.validarStockDisponible(req.getKey(), req.getValue());
        }

        // Lotes vencidos: si lo vigente no alcanza y habría que vender de un lote vencido,
        // se bloquea salvo que un supervisor lo haya autorizado (el POS lo pide y reintenta).
        java.util.List<String> ventaDeVencidos = new java.util.ArrayList<>();
        for (java.util.Map.Entry<Integer, BigDecimal> req : requeridoBasePorArticulo.entrySet()) {
            Articulo art = articuloService.buscarPorCodigo(req.getKey());
            String aviso = loteService.describirVentaDeVencidos(art, alm, req.getValue());
            if (aviso != null) {
                ventaDeVencidos.add(aviso);
            }
        }
        // Qué se hace lo dice Configuración: no se vende, con clave de supervisor o con aviso
        String autorizadoVencido = ticketVenta.getAutorizadoLoteVencidoPor();
        java.util.List<String> avisoVencidos = null;
        if (!ventaDeVencidos.isEmpty()) {
            String modo = configuracion.valor(com.maxsoft.application.enums.Parametro.LOTE_VENTA_VENCIDO);
            if (com.maxsoft.application.enums.Parametro.LoteVencido.BLOQUEAR.equals(modo)) {
                throw new com.maxsoft.application.servicio.interfaces.inventario.LoteVencidoBloqueadoException(
                        ventaDeVencidos);
            }
            if (com.maxsoft.application.enums.Parametro.LoteVencido.AVISAR.equals(modo)) {
                if (autorizadoVencido == null || autorizadoVencido.isBlank()) {
                    autorizadoVencido = AVISO_SIN_CLAVE;
                }
                avisoVencidos = java.util.List.copyOf(ventaDeVencidos);
            } else if (autorizadoVencido == null || autorizadoVencido.isBlank()) {
                throw new LoteVencidoException(ventaDeVencidos);
            }
        }

        // 2.1 Contado en el mostrador: cómo paga (efectivo, tarjeta, transferencia o
        // mixto). Sin pagos es todo efectivo. Fiado y delivery no usan esto.
        boolean contadoMostrador = ticketVenta.getTipoVenta() != null
                && ticketVenta.getTipoVenta().getCodigo() == 1 && ticketVenta.getDelivery() == null;
        List<PagoVentaUtil.Pago> pagos = contadoMostrador
                ? PagoVentaUtil.validar(ticketVenta.getPagos(), ticketVenta.getTotalAmount())
                : List.of();

        // 3. Mapeo y Construcción de la Factura
        FacturaDeVenta factura = new FacturaDeVenta();
        factura.setUsuario(1);
        factura.setEstadoFactura(ticketVenta.getEstadoFactura());
        factura.setTipoVenta(ticketVenta.getTipoVenta());
        factura.setCliente(ticketVenta.getCliente());
        factura.setNombreCliente(ticketVenta.getNombreCliente());
        factura.setDireccion(ticketVenta.getDireccion());
        factura.setAnulada(Boolean.FALSE);

        if (ticketVenta.getDelivery() != null) {
            factura.setDelivery(ticketVenta.getDelivery());
            factura.setNombreDelivery(ticketVenta.getDelivery().getNombre());
            factura.setEstadoEntrega(com.maxsoft.application.enums.EstadoEntrega.EN_RUTA.name());
        } else {
            factura.setDelivery(null);
            factura.setNombreDelivery("N/A");
        }
        // Con cuánto paga el cliente: el ticket imprime recibido y devuelta, y en
        // delivery el monitor muestra la devuelta que lleva el motorista
        BigDecimal pagaCon = ticketVenta.getEfectivoRecibido();
        factura.setPagaCon(pagaCon != null && pagaCon.signum() > 0 ? pagaCon.setScale(2, java.math.RoundingMode.HALF_UP) : null);

        factura.setFecha(new Date());
        factura.setFechaCreacion(new Date());
        factura.setFechaActualizacion(new Date());
        factura.setNombreUsuario(nombreUsuario);
        // De qué caja sale la venta (el ticket imprime su nombre)
        factura.setCajaTurno(turnoActual.getId());

        // ITBIS incluido en el precio: cada línea toma la tasa de su artículo según la
        // ficha actual (0 si es exento) y desglosa el ITBIS dentro de lo cobrado.
        BigDecimal sumaItbis = BigDecimal.ZERO;
        for (DetalleFacturaDeVenta item : ticketVenta.getItems()) {
            Articulo artActual = item.getArticulo() != null && item.getArticulo().getCodigo() != null
                    ? articuloService.buscarPorCodigo(item.getArticulo().getCodigo()) : null;
            item.setPorcientoItbis(CalculoFacturaUtil.tasaItbis(artActual != null ? artActual : item.getArticulo()));
            CalculoFacturaUtil.calcularLineaItbisIncluido(item);
            sumaItbis = sumaItbis.add(item.getTotalItbis());
        }

        BigDecimal totalCobrado = ticketVenta.getTotalAmount();
        factura.setSubTotal(totalCobrado.subtract(sumaItbis));
        factura.setTotal(totalCobrado);
        factura.setTotalItbis(sumaItbis);
        factura.setPorcientoDescuento(BigDecimal.ZERO);
        factura.setPorcientoItbis(BigDecimal.ZERO);

        if (factura.getTipoVenta().getCodigo() == 1 && factura.getDelivery() == null) {

            factura.setTotalDescuento(BigDecimal.ZERO);
            factura.setTotalPendiente(BigDecimal.ZERO);
            factura.setTotalPagado(ticketVenta.getTotalAmount());

        } else if (factura.getTipoVenta().getCodigo() == 1 && factura.getDelivery() != null) {

            factura.setTotalDescuento(BigDecimal.ZERO);
            factura.setTotalPendiente(ticketVenta.getTotalAmount());
            factura.setTotalPagado(BigDecimal.ZERO);

        } else {

            factura.setTotalDescuento(BigDecimal.ZERO);
            factura.setTotalPendiente(ticketVenta.getTotalAmount());
            factura.setTotalPagado(BigDecimal.ZERO);
            // Crédito: queda PENDIENTE (1) hasta que un recibo la salde y la pase a PAGADA (2)
            factura.setEstadoFactura(new com.maxsoft.application.modelo.EstadoFactura(1));
        }

        // Asignar bidireccionalidad en los ítems
        ticketVenta.getItems().forEach(item -> {

            item.setFactura(factura);
            item.setCantidadDevuelta(BigDecimal.ZERO);

            item.setFactorConversion(item.getArticuloEmpaque().getFactorConversion());
            item.setCantidadFisicaBase(item.getFactorConversion().multiply(item.getCantidad()));

            // Costo de la línea en la unidad vendida: costo base actual (leído de la BD,
            // no el que tenía el POS en memoria) × factor del empaque.
            BigDecimal costoBase = BigDecimal.ZERO;
            if (item.getArticulo() != null && item.getArticulo().getCodigo() != null) {
                Articulo actual = articuloService.buscarPorCodigo(item.getArticulo().getCodigo());
                if (actual != null && actual.getPrecioCompra() != null) {
                    costoBase = actual.getPrecioCompra();
                }
            }
            BigDecimal factorCosto = item.getFactorConversion() != null && item.getFactorConversion().signum() > 0
                    ? item.getFactorConversion() : BigDecimal.ONE;
            BigDecimal precioCompra = costoBase.multiply(factorCosto).setScale(2, java.math.RoundingMode.HALF_UP);

            item.setPrecioCompra(precioCompra);
            item.setCodigo(null); // Asegura que Hibernate lo interprete como inserción
        });

        factura.setDetalleFacturaDeVentaCollection(ticketVenta.getItems());
        factura.setAutorizadoLoteVencidoPor(ventaDeVencidos.isEmpty() ? null : autorizadoVencido);
        factura.setAvisoLoteVencido(avisoVencidos);

        // 4. Persistencia de la factura
        FacturaDeVenta facturaGuardada = facttRepo.saveAndFlush(factura);

        // 4.1 Venta a crédito (libreta, mostrador o delivery): débito en el estado de
        // cuenta del cliente. Valida el límite de crédito; si se excede sin la
        // autorización de un supervisor, se revierte todo.
        if (facturaGuardada.getTipoVenta().getCodigo() == CuentaPorCobrarService.TIPO_VENTA_CREDITO) {
            cuentaPorCobrarService.registrarFacturaCredito(facturaGuardada, nombreUsuario,
                    ticketVenta.getAutorizadoSobreLimitePor());
        }

        // 5. Generar la Salida de Inventario (Nombre de variable en minúscula).
        // El depósito de envase no es mercancía: no mueve inventario.
        List<DetalleFacturaDeVenta> listaDet = sinDepositos(this.facttRepo.getDetalle(factura.getCodigo()));

        if (!listaDet.isEmpty()) {
            this.salidaInventarioService.crearSalidaPorVenta(facturaGuardada, listaDet);
        }

        // 5.1 Vacíos que trajo el cliente (casco, garrafón). En delivery los trae
        // el motorista y entran al liquidar.
        if (facturaGuardada.getDelivery() == null) {
            envaseService.registrarVaciosDeVenta(facturaGuardada.getCodigo(), ticketVenta.getVaciosRecibidos(),
                    nombreUsuario);
        }
        // 5.2 Envases que se le fían al cliente (venta a crédito, sin depósito)
        if (!ticketVenta.getEnvasesFiados().isEmpty()) {
            envaseService.fiarEnvases(ticketVenta.getCliente() != null ? ticketVenta.getCliente().getCodigo() : null,
                    facturaGuardada.getCodigo(), ticketVenta.getEnvasesFiados(), nombreUsuario);
        }

        if (facturaGuardada.getTipoVenta().getCodigo() == 1 && facturaGuardada.getDelivery() == null) {// de contado y en el mostrador

            ReciboDeIngreso reciGuardado = this.reciboDeIngresoService.procesarReciboDeIngresoPos(facturaGuardada);

            // 5.3 Formas de pago de la factura
            Date ahora = new Date();
            for (PagoVentaUtil.Pago p : pagos) {
                FormaPagoFacturaVenta fp = new FormaPagoFacturaVenta();
                fp.setFactura(facturaGuardada);
                fp.setForma(p.forma());
                fp.setMonto(p.monto());
                fp.setReferencia(p.referencia());
                fp.setFechaCreacion(ahora);
                formaPagoRepo.save(fp);
            }

            // 6. Caja: el efectivo entra a la gaveta; tarjeta y transferencia van
            // aparte como referencia (no cambian el efectivo esperado)
            BigDecimal tarjeta = PagoVentaUtil.montoDe(pagos, FormaPago.TARJETA);
            BigDecimal transferencia = PagoVentaUtil.montoDe(pagos, FormaPago.TRANSFERENCIA);
            BigDecimal efectivo = reciGuardado.getTotalPagado().subtract(tarjeta).subtract(transferencia);
            String venta = "venta #" + facturaGuardada.getCodigo() + " Recibo de Ingreso #" + reciGuardado.getCodigo();
            if (efectivo.signum() > 0) {
                cajaService.registrarMovimientoPos(turnoActual.getId().intValue(), CajaService.TIPO_VENTA,
                        efectivo, "Ingreso por " + venta, nombreUsuario);
            }
            if (tarjeta.signum() > 0) {
                cajaService.registrarMovimientoPos(turnoActual.getId().intValue(), CajaService.TIPO_VENTA_TARJETA,
                        tarjeta, "Tarjeta: " + venta + referencia(pagos, FormaPago.TARJETA), nombreUsuario);
            }
            if (transferencia.signum() > 0) {
                cajaService.registrarMovimientoPos(turnoActual.getId().intValue(),
                        CajaService.TIPO_VENTA_TRANSFERENCIA, transferencia,
                        "Transferencia: " + venta + referencia(pagos, FormaPago.TRANSFERENCIA), nombreUsuario);
            }
        }

        return facturaGuardada;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public FacturaDeVenta anularVenta(Integer idFactura, String motivoAnulacion,
            String nombreUsuario
    ) {
        permisos.exigir(com.maxsoft.application.enums.OperacionSupervisor.ANULAR_FACTURA);

        // 1. Validar existencia y estado de la factura
        FacturaDeVenta factura = facttRepo.findById(idFactura)
                .orElseThrow(() -> new IllegalArgumentException("La factura ID " + idFactura + " no existe."));

        if (Boolean.TRUE.equals(factura.getAnulada())) {
            throw new IllegalStateException("La factura #" + idFactura + " ya se encuentra anulada.");
        }

        // Con devoluciones parciales, anular devolvería otra vez al inventario y a la
        // caja lo ya devuelto. Se debe devolver el resto de los artículos.
        if (factura.getTotalDevuelto().signum() > 0) {
            throw new IllegalStateException("La factura #" + idFactura + " tiene devoluciones registradas (RD$ "
                    + String.format("%,.2f", factura.getTotalDevuelto())
                    + "). En lugar de anularla, devuelva los artículos restantes.");
        }

        // 2. Verificar que la caja actual esté abierta para registrar la salida de dinero
        CajaTurno turnoActual = cajaService.obtenerCajaAbierta()
                .orElseThrow(() -> new IllegalStateException("Debe abrir una caja para procesar la anulación."));
        cajaService.exigirVigente(turnoActual);

        // 2.1 Si era a crédito, el cliente deja de deber lo que quedaba pendiente
        if (cuentaPorCobrarService.facturaEnEstadoDeCuenta(factura)) {
            cuentaPorCobrarService.registrarAnulacionFactura(factura, motivoAnulacion, nombreUsuario);
        }

        // 2.2 Los vacíos que trajo el cliente vuelven a salir
        envaseService.revertirVaciosDeVenta(factura.getCodigo(), nombreUsuario);
        // ... y el cliente deja de deber los envases que se le fiaron
        envaseService.revertirFiadoDeVenta(factura.getCodigo(), nombreUsuario);

        // 3. Marcar factura como ANULADA
        factura.setAnulada(true);
        factura.setFechaActualizacion(new Date());
        factura.setFechaAnulada(new Date());
        factura.setAnuladaPor(nombreUsuario);

        FacturaDeVenta facturaAnulada = facttRepo.save(factura);
        List<DetalleFacturaDeVenta> listaDetFactura = sinDepositos(facttRepo.getDetalle(facturaAnulada.getCodigo()));

        if (!listaDetFactura.isEmpty()) {
            this.entradaInventarioService.crearEntradaPorAnulacionVenta(factura, listaDetFactura);
        }

        // 4. Revertir de caja solo lo que realmente se cobró. Una venta fiada o un
        // delivery sin liquidar no entraron a la gaveta. Lo cobrado con tarjeta
        // o transferencia se revierte aparte: no sale efectivo de la gaveta.
        BigDecimal cobrado = facturaAnulada.getTotalPagado() != null ? facturaAnulada.getTotalPagado() : BigDecimal.ZERO;
        List<FormaPagoFacturaVenta> formas = formaPagoRepo.findByFactura(facturaAnulada.getCodigo());
        BigDecimal tarjeta = BigDecimal.ZERO;
        BigDecimal transferencia = BigDecimal.ZERO;
        for (FormaPagoFacturaVenta fp : formas) {
            if (fp.getForma() == FormaPago.TARJETA) {
                tarjeta = tarjeta.add(fp.getMonto());
            } else if (fp.getForma() == FormaPago.TRANSFERENCIA) {
                transferencia = transferencia.add(fp.getMonto());
            }
        }
        String motivo = "Anulación de Venta #" + facturaAnulada.getCodigo()
                + cajaService.notaOtraCaja(facturaAnulada, turnoActual, "venta")
                + ". Motivo: " + motivoAnulacion;
        BigDecimal efectivo = cobrado.subtract(tarjeta).subtract(transferencia);
        if (efectivo.signum() > 0) {
            cajaService.registrarMovimientoPos(
                    turnoActual.getId().intValue(),
                    CajaService.TIPO_ANULACION_VENTA,
                    efectivo.negate(),
                    motivo,
                    nombreUsuario
            );
        }
        if (tarjeta.signum() > 0) {
            cajaService.registrarMovimientoPos(turnoActual.getId().intValue(),
                    CajaService.TIPO_ANULACION_VENTA_TARJETA, tarjeta.negate(),
                    motivo + " (devolver por el datáfono)", nombreUsuario);
        }
        if (transferencia.signum() > 0) {
            cajaService.registrarMovimientoPos(turnoActual.getId().intValue(),
                    CajaService.TIPO_ANULACION_VENTA_TRANSFERENCIA, transferencia.negate(),
                    motivo + " (devolver por transferencia)", nombreUsuario);
        }

        return facturaAnulada;
    }

    /**
     * Devolución (parcial o total) de artículos de una factura.
     * <p>
     * El monto devuelto (a precio cobrado) se aplica primero a lo que la
     * factura tenga pendiente y solo el resto se reembolsa en efectivo:
     * <ul>
     * <li>Contado en mostrador (ya pagada): todo se reembolsa de la caja.</li>
     * <li>Fiado: rebaja la deuda del cliente (estado de cuenta); si había
     * abonado más de lo que queda, el excedente se le devuelve en efectivo.</li>
     * <li>Delivery sin liquidar: rebaja lo que el motorista debe entregar;
     * no sale dinero de la caja.</li>
     * </ul>
     * Todo en una sola transacción: si algo falla, no se aplica nada.
     */
    @Transactional(rollbackFor = Exception.class)
    @Override
    public DevolucionProcesada procesarDevolucion(SolicitudDevolucionDto solicitud) {
        permisos.exigir(com.maxsoft.application.enums.OperacionSupervisor.DEVOLUCION_VENTA);

        if (solicitud == null || solicitud.getIdFactura() == null) {
            throw new IllegalArgumentException("Indique la factura a devolver.");
        }
        if (solicitud.getItems() == null || solicitud.getItems().isEmpty()) {
            throw new IllegalArgumentException("Seleccione al menos un artículo para devolver.");
        }
        String usuario = usuarioActual.nombre(solicitud.getUsuario());

        // 1. Factura
        FacturaDeVenta factura = facttRepo.findById(solicitud.getIdFactura())
                .orElseThrow(() -> new IllegalArgumentException("La factura ID " + solicitud.getIdFactura() + " no existe."));

        if (Boolean.TRUE.equals(factura.getAnulada())) {
            throw new IllegalStateException("No se pueden realizar devoluciones sobre una factura anulada.");
        }

        // 2. Validar ítems y calcular el monto devuelto (precio realmente cobrado por unidad)
        BigDecimal montoDevuelto = BigDecimal.ZERO;
        List<DetalleFacturaDeVenta> listaDetFactura = facttRepo.getDetalle(factura.getCodigo());
        java.util.Set<Integer> depositos = envaseService.articulosDeposito();
        List<TicketDevolucionVenta.Linea> lineasTicket = new ArrayList<>();
        List<Integer> lineasFactura = new ArrayList<>(); // detalle de factura de cada línea del ticket

        for (SolicitudDevolucionDto.ItemDevolucionDto itemDev : solicitud.getItems()) {

            DetalleFacturaDeVenta detalle = listaDetFactura.stream()
                    .filter(d -> d.getCodigo().equals(itemDev.getIdDetalleFactura()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("El detalle enviado no pertenece a la factura #" + factura.getCodigo()));

            if (detalle.getArticulo() != null && depositos.contains(detalle.getArticulo().getCodigo())) {
                throw new IllegalArgumentException("El depósito de envase no se devuelve aquí: cuando el cliente"
                        + " traiga los vacíos se le devuelve desde el POS (Recibir vacíos).");
            }

            BigDecimal cantidadDev = itemDev.getCantidadADevolver() != null
                    ? new BigDecimal(itemDev.getCantidadADevolver().toString()) : BigDecimal.ZERO;
            BigDecimal devueltoPrevio = detalle.getCantidadDevuelta() != null ? detalle.getCantidadDevuelta() : BigDecimal.ZERO;
            BigDecimal disponible = detalle.getCantidad().subtract(devueltoPrevio);

            if (cantidadDev.signum() <= 0 || cantidadDev.compareTo(disponible) > 0) {
                throw new IllegalArgumentException("Cantidad inválida para " + detalle.getArticulo().getDescripcion()
                        + ". Máximo disponible para devolver: " + disponible.stripTrailingZeros().toPlainString());
            }
            // Lo que se vende por unidad se devuelve por unidad (no medio refresco)
            if (com.maxsoft.application.util.LineaPosUtil.decimalesNoPermitidos(cantidadDev, detalle.getArticuloEmpaque())) {
                throw new IllegalArgumentException("'" + (detalle.getDescripcionArticulo() != null
                        ? detalle.getDescripcionArticulo() : detalle.getArticulo().getDescripcion())
                        + "' se vende por unidad: la cantidad a devolver debe ser entera.");
            }

            detalle.setCantidadDevuelta(devueltoPrevio.add(cantidadDev));

            BigDecimal montoLinea = precioUnitarioCobrado(detalle).multiply(cantidadDev);
            montoDevuelto = montoDevuelto.add(montoLinea);
            lineasTicket.add(new TicketDevolucionVenta.Linea(detalle.getDescripcionArticulo() != null
                    ? detalle.getDescripcionArticulo() : detalle.getArticulo().getDescripcion(),
                    cantidadDev, montoLinea.setScale(2, java.math.RoundingMode.HALF_UP)));
            lineasFactura.add(detalle.getCodigo());
        }

        // 2.1 Devolución total: toda la mercancía (el depósito de envase no cuenta) quedó
        // devuelta. Las botellas vuelven con el producto: el depósito cobrado entra al reembolso.
        boolean esDevolucionTotal = esDevolucionTotal(listaDetFactura, depositos);
        BigDecimal depositoDevuelto = BigDecimal.ZERO;
        if (esDevolucionTotal) {
            depositoDevuelto = devolverDepositos(listaDetFactura, depositos).setScale(2, java.math.RoundingMode.HALF_UP);
            montoDevuelto = montoDevuelto.add(depositoDevuelto);
        }
        montoDevuelto = montoDevuelto.setScale(2, java.math.RoundingMode.HALF_UP);

        // 3. Repartir: primero rebaja lo pendiente, el resto se reembolsa en efectivo
        BigDecimal total = factura.getTotal() != null ? factura.getTotal() : BigDecimal.ZERO;
        BigDecimal pagado = factura.getTotalPagado() != null ? factura.getTotalPagado() : BigDecimal.ZERO;
        BigDecimal pendienteActual = total.subtract(factura.getTotalDevuelto()).subtract(pagado).max(BigDecimal.ZERO);

        BigDecimal aplicadoAPendiente = montoDevuelto.min(pendienteActual);
        // Lo que se le devuelve al cliente (antes siempre en efectivo)
        BigDecimal reembolso = montoDevuelto.subtract(aplicadoAPendiente);

        // 3.1 Reparto del reembolso: datáfono y transferencia hasta lo cobrado así; el resto en efectivo
        List<PagoVentaUtil.Pago> reembolsos = reembolso.signum() > 0
                ? ReembolsoUtil.armar(reembolso, solicitud.getReembolsoTarjeta(), solicitud.getReferenciaTarjeta(),
                        solicitud.getReembolsoTransferencia(), solicitud.getReferenciaTransferencia(),
                        disponiblesReembolso(factura.getCodigo()))
                : List.of();
        BigDecimal reembolsoEfectivo = PagoVentaUtil.montoDe(reembolsos, FormaPago.EFECTIVO);

        CajaTurno turnoActual = null;
        if (reembolso.signum() > 0) {
            turnoActual = cajaService.obtenerCajaAbierta()
                    .orElseThrow(() -> new IllegalStateException("Debe abrir una caja: se reembolsarán RD$ "
                    + String.format("%,.2f", reembolso) + "."));
            cajaService.exigirVigente(turnoActual);
            // No se puede devolver más efectivo del que hay en la gaveta
            cajaService.validarEfectivoDisponible(turnoActual.getId().intValue(), reembolsoEfectivo,
                    "reembolsar la devolución de la factura #" + factura.getCodigo());
        }

        // 4. Estado de cuenta del cliente (fiado): el crédito por lo devuelto
        if (aplicadoAPendiente.signum() > 0 && cuentaPorCobrarService.facturaEnEstadoDeCuenta(factura)) {
            cuentaPorCobrarService.registrarDevolucion(factura, aplicadoAPendiente, solicitud.getMotivo(), usuario);
        }

        // 5. Factura
        factura.setTotalDevuelto(factura.getTotalDevuelto().add(montoDevuelto));
        factura.setTotalPagado(pagado.subtract(reembolso).max(BigDecimal.ZERO));
        factura.setTotalPendiente(pendienteActual.subtract(aplicadoAPendiente));
        if (esDevolucionTotal) {
            factura.setAnulada(true);
            factura.setFechaAnulada(new Date());
            factura.setAnuladaPor(usuario);
        }
        factura.setFechaActualizacion(new Date());
        FacturaDeVenta facturaGuardada = facttRepo.save(factura);

        // 5.1 Devolución total = la venta queda anulada: como en la anulación, se le devuelven
        // al cliente los vacíos que trajo y deja de deber los envases que se le fiaron.
        if (esDevolucionTotal) {
            envaseService.revertirVaciosDeVenta(facturaGuardada.getCodigo(), usuario);
            envaseService.revertirFiadoDeVenta(facturaGuardada.getCodigo(), usuario);
        }

        // 6. Inventario: entra lo devuelto
        EntradaInventario entradaCreada = entradaInventarioService.crearEntradaPorDevolucion(facturaGuardada, solicitud);
        log.info("Devolución factura #{}: entrada {} , devuelto RD$ {}, a pendiente RD$ {}, reembolso {}",
                facturaGuardada.getCodigo(), entradaCreada != null ? entradaCreada.getCodigo() : null,
                montoDevuelto, aplicadoAPendiente, PagoReciboUtil.detalle(reembolsos));

        // 6.1 La devolución queda registrada (consulta y reimpresión del comprobante)
        java.time.LocalDateTime cuando = java.time.LocalDateTime.now();
        com.maxsoft.application.modelo.DevolucionVenta devolucion = new com.maxsoft.application.modelo.DevolucionVenta();
        devolucion.setFactura(facturaGuardada);
        devolucion.setFecha(cuando);
        devolucion.setUsuario(usuario);
        devolucion.setMotivo(solicitud.getMotivo());
        devolucion.setTotal(montoDevuelto);
        devolucion.setDeposito(depositoDevuelto);
        devolucion.setAPendiente(aplicadoAPendiente);
        devolucion.setReembolso(reembolso);
        devolucion.setDevolucionTotal(esDevolucionTotal);
        devolucion.setCajaTurno(turnoActual != null ? turnoActual.getId() : null);
        devolucion.setEntradaInventario(entradaCreada != null ? entradaCreada.getCodigo() : null);
        devolucion = devolucionVentaRepo.save(devolucion);
        for (int i = 0; i < lineasTicket.size(); i++) {
            TicketDevolucionVenta.Linea l = lineasTicket.get(i);
            com.maxsoft.application.modelo.DetalleDevolucionVenta det = new com.maxsoft.application.modelo.DetalleDevolucionVenta();
            det.setDevolucion(devolucion);
            det.setDetalleFactura(lineasFactura.get(i));
            det.setDescripcion(l.descripcion() != null && l.descripcion().length() > 255
                    ? l.descripcion().substring(0, 255) : (l.descripcion() != null ? l.descripcion() : ""));
            det.setCantidad(l.cantidad());
            det.setMonto(l.monto());
            detalleDevolucionVentaRepo.save(det);
        }

        // 7. Reembolso por forma: queda guardado (tope de las próximas devoluciones) y en la caja.
        // El efectivo sale de la gaveta; datáfono y transferencia quedan como referencia.
        String texto = (esDevolucionTotal ? "Devolución Total" : "Devolución Parcial")
                + " Factura #" + facturaGuardada.getCodigo()
                + cajaService.notaOtraCaja(facturaGuardada, turnoActual, "venta")
                + ". Motivo: " + solicitud.getMotivo();
        Date ahora = new Date();
        for (PagoVentaUtil.Pago p : reembolsos) {
            com.maxsoft.application.modelo.FormaPagoDevolucionVenta fila = new com.maxsoft.application.modelo.FormaPagoDevolucionVenta();
            fila.setFactura(facturaGuardada);
            fila.setForma(p.forma());
            fila.setMonto(p.monto());
            fila.setReferencia(p.referencia());
            fila.setUsuario(usuario);
            fila.setFechaCreacion(ahora);
            fila.setDevolucion(devolucion.getCodigo());
            formaPagoDevolucionRepo.save(fila);

            String tipo = switch (p.forma()) {
                case TARJETA -> CajaService.TIPO_DEVOLUCION_TARJETA;
                case TRANSFERENCIA -> CajaService.TIPO_DEVOLUCION_TRANSFERENCIA;
                default -> CajaService.TIPO_DEVOLUCION;
            };
            cajaService.registrarMovimientoPos(turnoActual.getId().intValue(), tipo, p.monto().negate(),
                    texto + (p.forma() == FormaPago.TARJETA ? " (devolver por el datáfono"
                            + (p.referencia() != null ? ", ref. " + p.referencia() : "") + ")"
                            : p.forma() == FormaPago.TRANSFERENCIA ? " (por transferencia, ref. " + p.referencia() + ")"
                            : ""),
                    usuario);
        }

        // 8. Comprobante para el cliente (ticket de 80 mm)
        String ticket = TicketDevolucionVenta.html(empresaRepo.findFirstByOrderByCodigoAsc().orElse(null),
                new TicketDevolucionVenta.Datos(facturaGuardada.getCodigo(), devolucion.getNombreCliente(),
                        cuando, usuario, solicitud.getMotivo(), lineasTicket, montoDevuelto,
                        depositoDevuelto, aplicadoAPendiente, reembolsos, esDevolucionTotal),
                devolucion.getCodigo(), false);
        return new DevolucionProcesada(facturaGuardada, ticket);
    }

    @Transactional(readOnly = true)
    @Override
    public List<com.maxsoft.application.modelo.DevolucionVenta> devolucionesEntre(java.time.LocalDate desde,
            java.time.LocalDate hasta) {
        java.time.LocalDateTime d = desde != null ? desde.atStartOfDay() : java.time.LocalDateTime.of(2000, 1, 1, 0, 0);
        java.time.LocalDateTime h = hasta != null ? hasta.plusDays(1).atStartOfDay() : java.time.LocalDateTime.of(9999, 1, 1, 0, 0);
        return devolucionVentaRepo.findEntre(d, h);
    }

    @Transactional(readOnly = true)
    @Override
    public List<com.maxsoft.application.modelo.DetalleDevolucionVenta> detalleDevolucion(Integer devolucion) {
        return detalleDevolucionVentaRepo.findByDevolucion(devolucion);
    }

    @Transactional(readOnly = true)
    @Override
    public List<com.maxsoft.application.modelo.FormaPagoDevolucionVenta> reembolsosDevolucion(Integer devolucion) {
        return formaPagoDevolucionRepo.findByDevolucion(devolucion);
    }

    /** Copia del comprobante, armada con lo que quedó guardado (sale marcada "REIMPRESIÓN"). */
    @Transactional(readOnly = true)
    @Override
    public String comprobanteDevolucion(Integer codigo) {
        com.maxsoft.application.modelo.DevolucionVenta d = devolucionVentaRepo.findConFactura(codigo)
                .orElseThrow(() -> new IllegalArgumentException("La devolución #" + codigo + " no existe."));
        List<TicketDevolucionVenta.Linea> lineas = detalleDevolucionVentaRepo.findByDevolucion(codigo).stream()
                .map(l -> new TicketDevolucionVenta.Linea(l.getDescripcion(), l.getCantidad(), l.getMonto())).toList();
        List<PagoVentaUtil.Pago> reembolsos = formaPagoDevolucionRepo.findByDevolucion(codigo).stream()
                .map(f -> new PagoVentaUtil.Pago(f.getForma(), f.getMonto(), f.getReferencia())).toList();
        return TicketDevolucionVenta.html(empresaRepo.findFirstByOrderByCodigoAsc().orElse(null),
                new TicketDevolucionVenta.Datos(d.getFactura().getCodigo(), d.getNombreCliente(), d.getFecha(),
                        d.getUsuario(), d.getMotivo(), lineas, d.getTotal(), d.getDeposito(), d.getAPendiente(),
                        reembolsos, d.isDevolucionTotal()),
                d.getCodigo(), true);
    }

    /**
     * Lo que todavía se puede devolver por tarjeta y por transferencia en la
     * factura; null si no tiene formas de pago guardadas (sin tope por forma).
     */
    private java.util.Map<FormaPago, BigDecimal> disponiblesReembolso(Integer factura) {
        List<PagoVentaUtil.Pago> cobrado = formaPagoRepo.findByFactura(factura).stream()
                .map(f -> new PagoVentaUtil.Pago(f.getForma(), f.getMonto(), f.getReferencia())).toList();
        List<PagoVentaUtil.Pago> reembolsado = formaPagoDevolucionRepo.findByFactura(factura).stream()
                .map(f -> new PagoVentaUtil.Pago(f.getForma(), f.getMonto(), f.getReferencia())).toList();
        return ReembolsoUtil.disponibles(cobrado, reembolsado);
    }

    @Transactional(readOnly = true)
    @Override
    public com.maxsoft.application.dto.InfoReembolsoDTO infoReembolso(Integer codigoFactura) {
        FacturaDeVenta factura = facttRepo.findById(codigoFactura)
                .orElseThrow(() -> new IllegalArgumentException("La factura ID " + codigoFactura + " no existe."));
        BigDecimal total = factura.getTotal() != null ? factura.getTotal() : BigDecimal.ZERO;
        BigDecimal pagado = factura.getTotalPagado() != null ? factura.getTotalPagado() : BigDecimal.ZERO;
        BigDecimal pendiente = total.subtract(factura.getTotalDevuelto()).subtract(pagado).max(BigDecimal.ZERO);
        java.util.Set<Integer> depositos = envaseService.articulosDeposito();
        java.util.Set<Integer> lineasDeposito = new java.util.HashSet<>();
        BigDecimal deposito = BigDecimal.ZERO;
        for (DetalleFacturaDeVenta d : facttRepo.getDetalle(codigoFactura)) {
            if (esDeposito(d, depositos)) {
                lineasDeposito.add(d.getCodigo());
                deposito = deposito.add(precioUnitarioCobrado(d).multiply(d.getCantidad().subtract(devuelta(d))));
            }
        }
        return new com.maxsoft.application.dto.InfoReembolsoDTO(pendiente, disponiblesReembolso(codigoFactura),
                lineasDeposito, deposito.setScale(2, java.math.RoundingMode.HALF_UP));
    }

    /** " (ref. 12345)" si la forma de pago trae referencia; si no, vacío. */
    private static String referencia(List<PagoVentaUtil.Pago> pagos, FormaPago forma) {
        return pagos.stream()
                .filter(p -> p.forma() == forma && p.referencia() != null)
                .map(p -> " (ref. " + p.referencia() + ")")
                .findFirst().orElse("");
    }

    /** Las líneas sin el depósito de envase (no es mercancía: no mueve inventario). */
    private List<DetalleFacturaDeVenta> sinDepositos(List<DetalleFacturaDeVenta> lineas) {
        java.util.Set<Integer> depositos = envaseService.articulosDeposito();
        if (depositos.isEmpty()) {
            return lineas;
        }
        return lineas.stream()
                .filter(d -> d.getArticulo() == null || !depositos.contains(d.getArticulo().getCodigo()))
                .toList();
    }

    private static boolean esDeposito(DetalleFacturaDeVenta d, java.util.Set<Integer> depositos) {
        return d.getArticulo() != null && depositos.contains(d.getArticulo().getCodigo());
    }

    private static BigDecimal devuelta(DetalleFacturaDeVenta d) {
        return d.getCantidadDevuelta() != null ? d.getCantidadDevuelta() : BigDecimal.ZERO;
    }

    /**
     * true si toda la mercancía de la factura quedó devuelta. Las líneas de
     * depósito de envase no cuentan: no se devuelven desde la devolución.
     */
    static boolean esDevolucionTotal(List<DetalleFacturaDeVenta> lineas, java.util.Set<Integer> depositos) {
        List<DetalleFacturaDeVenta> mercancia = lineas.stream().filter(d -> !esDeposito(d, depositos)).toList();
        return !mercancia.isEmpty() && mercancia.stream().allMatch(d -> devuelta(d).compareTo(d.getCantidad()) >= 0);
    }

    /**
     * Marca como devueltas las líneas de depósito de envase y devuelve lo
     * cobrado por ellas (sin redondear).
     */
    static BigDecimal devolverDepositos(List<DetalleFacturaDeVenta> lineas, java.util.Set<Integer> depositos) {
        BigDecimal monto = BigDecimal.ZERO;
        for (DetalleFacturaDeVenta d : lineas) {
            BigDecimal resto = d.getCantidad().subtract(devuelta(d));
            if (esDeposito(d, depositos) && resto.signum() > 0) {
                d.setCantidadDevuelta(d.getCantidad());
                monto = monto.add(precioUnitarioCobrado(d).multiply(resto));
            }
        }
        return monto;
    }

    /** Precio por unidad realmente cobrado en la línea (incluye descuentos si los hubo). */
    static BigDecimal precioUnitarioCobrado(DetalleFacturaDeVenta detalle) {

        BigDecimal cantidad = detalle.getCantidad();
        if (detalle.getTotal() != null && cantidad != null && cantidad.signum() > 0) {
            return detalle.getTotal().divide(cantidad, 4, java.math.RoundingMode.HALF_UP);
        }
        if (detalle.getPrecioVenta() != null) {
            return detalle.getPrecioVenta();
        }
        throw new IllegalStateException("La línea de " + detalle.getDescripcionArticulo() + " no tiene precio de venta.");
    }

    @Override
    public FacturaDeVenta guardar(FacturaDeVenta obj
    ) {
        return facttRepo.save(obj);
    }

    @Override
    public List<FacturaDeVenta> getLista() {
        return facttRepo.findAll();
    }

    @Override
    public List<DetalleFacturaDeVenta> getDetalle(int obj
    ) {
        return facttRepo.getDetalle(obj);
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.Map<Integer, List<PagoVentaUtil.Pago>> formasDePago(java.util.Collection<Integer> facturas) {
        java.util.Map<Integer, List<PagoVentaUtil.Pago>> resultado = new java.util.HashMap<>();
        if (facturas == null || facturas.isEmpty()) {
            return resultado;
        }
        List<Integer> codigos = new java.util.ArrayList<>(facturas);
        // Por bloques: una consulta por cada 1000 facturas, no una por factura
        for (int i = 0; i < codigos.size(); i += 1000) {
            for (Object[] fila : formaPagoRepo.findByFacturas(codigos.subList(i, Math.min(i + 1000, codigos.size())))) {
                resultado.computeIfAbsent((Integer) fila[0], k -> new java.util.ArrayList<>())
                        .add(new PagoVentaUtil.Pago((FormaPago) fila[1], (BigDecimal) fila[2], (String) fila[3]));
            }
        }
        return resultado;
    }

    @Override
    public FacturaDeVenta getFactura(int codigo
    ) {

        return facttRepo.getFactura(codigo);

    }

    @Override
    public List<FacturaDeVenta> getListaFactPendiente(int cliente
    ) {

        return facttRepo.getListaFactPendiente(cliente);
    }

    @Override
    @Transactional(readOnly = true)
    public com.maxsoft.application.dto.ResumenVentasTurnoDTO resumenVentasDesde(java.time.LocalDateTime desde) {
        return resumen(facttRepo.resumenVentasDesde(desde));
    }

    @Override
    @Transactional(readOnly = true)
    public com.maxsoft.application.dto.ResumenVentasTurnoDTO resumenVentasTurno(Long turno) {
        return resumen(facttRepo.resumenVentasTurno(turno));
    }

    private static com.maxsoft.application.dto.ResumenVentasTurnoDTO resumen(List<Object[]> filas) {
        if (filas.isEmpty()) {
            return new com.maxsoft.application.dto.ResumenVentasTurnoDTO(0, BigDecimal.ZERO, BigDecimal.ZERO);
        }
        Object[] f = filas.get(0);
        return new com.maxsoft.application.dto.ResumenVentasTurnoDTO(
                ((Number) f[0]).longValue(),
                new BigDecimal(f[1].toString()),
                new BigDecimal(f[2].toString()));
    }

}
