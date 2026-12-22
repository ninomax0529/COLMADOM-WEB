/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.maxsoft.application.servicio.impl.cxc;

import com.maxsoft.application.dto.PedidoDeliveryDTO;
import com.maxsoft.application.enums.FormaPago;
import com.maxsoft.application.modelo.CajaTurno;
import com.maxsoft.application.modelo.Cliente;
import com.maxsoft.application.modelo.DetalleLiquidacionDelivery;
import com.maxsoft.application.modelo.DetalleReciboDeIngreso;
import com.maxsoft.application.modelo.EstadoFactura;
import com.maxsoft.application.modelo.FacturaDeVenta;
import com.maxsoft.application.modelo.ReciboDeEgreso;
import com.maxsoft.application.modelo.ReciboDeIngreso;
import com.maxsoft.application.modelo.Usuario;
import com.maxsoft.application.repo.ReciboDeIngresoRepo;
import com.maxsoft.application.servicio.interfaces.cxc.CuentaPorCobrarService;
import com.maxsoft.application.servicio.interfaces.cxc.FacturaDeVentaService;
import com.maxsoft.application.servicio.interfaces.cxc.ReciboDeIngresoService;
import com.maxsoft.application.modelo.FormaPagoReciboIngreso;
import com.maxsoft.application.repo.FormaPagoReciboIngresoRepo;
import com.maxsoft.application.util.PagoReciboUtil;
import com.maxsoft.application.util.PagoVentaUtil;
import com.maxsoft.application.util.PagoVentaUtil.Pago;
import java.math.BigDecimal;
import com.maxsoft.application.servicio.interfaces.venta.CajaService;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReciboDeIngresoServiceImpl implements ReciboDeIngresoService {

    /** Revisa en el servicio que el rol pueda hacer la operación (no solo en la pantalla). */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.seguridad.Permisos permisos;

    /** Quien está conectado (o SISTEMA): reemplaza los "Admin" de relleno. */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.seguridad.UsuarioActual usuarioActual;

    @Autowired
    ReciboDeIngresoRepo repo;

    @Autowired
    FormaPagoReciboIngresoRepo formaPagoRepo;

    @Autowired
    @Lazy
    FacturaDeVentaService facturaDeVentaService;

    @Autowired
    CuentaPorCobrarService cuentaPorCobrarService;

    @Autowired
    @Lazy
    CajaService cajaService;

    @Override
    public ReciboDeIngreso guardar(ReciboDeIngreso obj) {
        return repo.save(obj);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public ReciboDeIngreso getReciboDeIngreso(int codigo) {
        return repo.getReferenceById(codigo);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public ReciboDeIngreso procesarReciboDeIngresoPos(FacturaDeVenta factura) {

        ReciboDeIngreso recibo = new ReciboDeIngreso();
        Date fechaActual = new Date();

        recibo.setTotalPagado(factura.getTotal());
        recibo.setBalancePendienteAntes(factura.getTotal());
        recibo.setBalancePendienteDespues(BigDecimal.ZERO);

        recibo.setFecha(factura.getFecha() != null ? factura.getFecha() : fechaActual);
        recibo.setFechaCreacion(fechaActual);
        recibo.setFecha(factura.getFecha() != null ? factura.getFecha() : fechaActual);
        recibo.setCliente(factura.getCliente());
        recibo.setNombreCliente(factura.getCliente().getNombre());

        recibo.setUsuario(usuarioActual.entidad());
        recibo.setNombreUsuario(usuarioActual.nombre(factura.getNombreUsuario()));
        recibo.setAnulado(false);
        recibo.setConcepto("Recibo automática por Factura de venta #" + factura.getCodigo());

        List<DetalleReciboDeIngreso> detalles = new ArrayList<>();

        DetalleReciboDeIngreso detSalida = new DetalleReciboDeIngreso();

        detSalida.setReciboIngreso(recibo);
        detSalida.setFactura(factura);
        detSalida.setConcepto("PAgo Factura de venta #" + factura.getCodigo());

        detSalida.setTotal(factura.getTotal());
        detSalida.setBalancePendienteAntes(factura.getTotal());
        detSalida.setBalancePendienteDespues(BigDecimal.ZERO);

        detalles.add(detSalida);

        recibo.setDetalleReciboDeIngresoCollection(detalles);

        ReciboDeIngreso reciGurad = this.repo.saveAndFlush(recibo);
        
        factura.setTotalPagado(reciGurad.getTotalPagado());
        // Venta de contado en mostrador: queda saldada en el mismo momento
        factura.setTotalPendiente(BigDecimal.ZERO);
        this.facturaDeVentaService.guardar(factura);

        return reciGurad;
    }

    @Override
    public List<ReciboDeIngreso> getLista() {
        return repo.findAll();
    }

    @Override
    public List<DetalleReciboDeIngreso> getDetalle(int obj) {
        return repo.getDetalle(obj);
    }

    /** Conceptos de recibos que se crean solos y no se anulan desde aquí. */
    private static final String CONCEPTO_RECIBO_POS = "Recibo automática por Factura de venta";
    private static final String CONCEPTO_RECIBO_LIQUIDACION = "Pago con liquidacion de factura";

    @Transactional(rollbackFor = Exception.class)
    @Override
    public ReciboDeIngreso anularReciboDeIngreso(Integer id, String motivo, String usuario) {
        permisos.exigir(com.maxsoft.application.enums.Permiso.CXC_ANULAR_RECIBO);

        String user = usuarioActual.nombre(usuario);
        ReciboDeIngreso recibo = repo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("El recibo de ingreso #" + id + " no existe."));
        if (Boolean.TRUE.equals(recibo.getAnulado())) {
            throw new IllegalStateException("El recibo de ingreso #" + id + " ya está anulado.");
        }
        String concepto = recibo.getConcepto() != null ? recibo.getConcepto() : "";
        if (concepto.startsWith(CONCEPTO_RECIBO_POS)) {
            throw new IllegalStateException("El recibo #" + id + " es el cobro automático de una venta del POS. "
                    + "Para revertirlo, anule o devuelva la factura de venta.");
        }
        if (concepto.startsWith(CONCEPTO_RECIBO_LIQUIDACION)) {
            throw new IllegalStateException("El recibo #" + id + " se generó en una liquidación de delivery "
                    + "y no se puede anular por separado.");
        }

        // Cada forma de pago se revierte por separado: solo el efectivo sale de la gaveta
        List<Pago> pagos = pagosDe(recibo);
        BigDecimal efectivo = PagoVentaUtil.montoDe(pagos, FormaPago.EFECTIVO);

        // Si el cobro entró a la gaveta, el efectivo sale: caja abierta y con fondos
        CajaTurno turno = null;
        if (recibo.getCajaChica() != null && efectivo.signum() > 0) {
            turno = cajaService.obtenerCajaAbierta()
                    .orElseThrow(() -> new IllegalStateException(
                    "Debe abrir una caja: el recibo #" + id + " se cobró en efectivo y ese dinero sale de la gaveta."));
            cajaService.exigirVigente(turno);
            cajaService.validarEfectivoDisponible(turno.getId().intValue(), efectivo,
                    "devolver el cobro del recibo #" + id);
        }

        ReciboDeIngreso anulado = revertirRecibo(recibo, motivo, user);
        String textoMotivo = motivo != null && !motivo.isBlank() ? ". Motivo: " + motivo.trim() : "";

        // 4. Caja: sale el efectivo que había entrado con el cobro
        if (turno != null) {
            cajaService.registrarMovimientoPos(
                    turno.getId().intValue(),
                    CajaService.TIPO_ANULACION_COBRO_CXC,
                    efectivo.negate(),
                    "Anulación Recibo de Ingreso #" + id + textoMotivo,
                    user);
        }

        // Tarjeta o transferencia: se revierte la referencia (no sale efectivo) en la caja abierta, si hay
        CajaTurno abierta = cajaService.obtenerCajaAbierta().orElse(null);
        for (Pago p : pagos) {
            String tipoReverso = CajaService.tipoReferencia(p.forma(),
                    CajaService.TIPO_ANULACION_COBRO_CXC_TARJETA, CajaService.TIPO_ANULACION_COBRO_CXC_TRANSFERENCIA,
                    CajaService.TIPO_ANULACION_COBRO_CXC_CHEQUE);
            if (abierta == null || tipoReverso == null || p.monto() == null || p.monto().signum() <= 0) {
                continue;
            }
            cajaService.registrarMovimientoPos(
                    abierta.getId().intValue(),
                    tipoReverso,
                    p.monto().negate(),
                    "Anulación Recibo de Ingreso #" + id + " ("
                    + (p.forma() == FormaPago.TARJETA ? "devolver por el datáfono"
                    : p.forma() == FormaPago.CHEQUE ? "devolver el cheque" : "devolver por transferencia")
                    + ")" + textoMotivo,
                    user);
        }
        return anulado;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public int anularRecibosLiquidacionDelivery(Integer codigoFactura, String motivo, String usuario) {
        permisos.exigir(com.maxsoft.application.enums.Permiso.DELIVERY_ANULAR_LIQUIDACION);

        String user = usuarioActual.nombre(usuario);
        List<ReciboDeIngreso> recibos = repo.findVigentesPorFacturaYConcepto(codigoFactura, CONCEPTO_RECIBO_LIQUIDACION);
        for (ReciboDeIngreso r : recibos) {
            // Sin movimiento de caja: quien anula la liquidación saca el efectivo completo
            revertirRecibo(r, motivo, user);
        }
        return recibos.size();
    }

    @Transactional(readOnly = true)
    @Override
    public List<ReciboDeIngreso> getRecibosVigentesDeFactura(Integer codigoFactura) {
        return repo.findVigentesPorFactura(codigoFactura);
    }

    /**
     * Pasos comunes de una anulación: las facturas vuelven a deber lo pagado,
     * el estado de cuenta se reversa y el recibo queda anulado. No toca caja.
     */
    private ReciboDeIngreso revertirRecibo(ReciboDeIngreso recibo, String motivo, String user) {

        Integer id = recibo.getCodigo();
        String concepto = recibo.getConcepto() != null ? recibo.getConcepto() : "";

        // 1. Facturas: vuelven a deber lo que este recibo les pagó
        for (DetalleReciboDeIngreso det : repo.getDetalle(id)) {
            if (det.getFactura() == null) {
                continue;
            }
            FacturaDeVenta factura = facturaDeVentaService.getFactura(det.getFactura().getCodigo());
            BigDecimal monto = det.getTotal() != null ? det.getTotal() : BigDecimal.ZERO;

            BigDecimal pagado = (factura.getTotalPagado() != null ? factura.getTotalPagado() : BigDecimal.ZERO)
                    .subtract(monto).max(BigDecimal.ZERO);
            factura.setTotalPagado(pagado);
            if (!Boolean.TRUE.equals(factura.getAnulada())) {
                BigDecimal pendiente = netoFactura(factura).subtract(pagado).max(BigDecimal.ZERO);
                factura.setTotalPendiente(pendiente);
                if (pendiente.signum() > 0) {
                    factura.setEstadoFactura(new EstadoFactura(1));
                }
            }
            factura.setFechaActualizacion(new Date());
            facturaDeVentaService.guardar(factura);

            // 2. Estado de cuenta: el cliente vuelve a deber (si el pago estaba ahí)
            cuentaPorCobrarService.registrarAnulacionRecibo(recibo, factura, motivo, user);
        }

        // 3. Recibo anulado
        recibo.setAnulado(true);
        String nota = "ANULADO" + (motivo != null && !motivo.isBlank() ? ": " + motivo.trim() : "");
        recibo.setConcepto(concepto.isBlank() ? nota : concepto + " | " + nota);
        return repo.save(recibo);
    }

    @Override
    public Double getPagoFacturaVenta(int fact) {
        return repo.getPagoFacturaVenta(fact);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public ReciboDeIngreso procesarReciboDeIngreso(ReciboDeIngreso obj, List<DetalleReciboDeIngreso> listaDet) {

        if (listaDet == null || listaDet.isEmpty()) {
            throw new IllegalArgumentException("El recibo no tiene facturas a pagar.");
        }

        // 1. Calcular y validar TODAS las líneas antes de guardar. Los pagos previos
        // se leen una sola vez por factura; si el recibo trae varias líneas de la
        // misma factura, se acumulan en memoria.
        java.util.Map<Integer, BigDecimal> pagadoPorFactura = new java.util.HashMap<>();
        java.util.Map<Integer, FacturaDeVenta> facturas = new java.util.LinkedHashMap<>();
        BigDecimal totalRecibo = BigDecimal.ZERO;

        for (DetalleReciboDeIngreso det : listaDet) {

            Integer codigoFactura = det.getFactura().getCodigo();
            FacturaDeVenta factura = facturas.computeIfAbsent(codigoFactura,
                    c -> this.facturaDeVentaService.getFactura(c));

            BigDecimal totalPago = pagadoPorFactura.computeIfAbsent(codigoFactura, c -> {
                Double pagado = this.repo.getPagoFacturaVenta(c);
                return pagado != null ? BigDecimal.valueOf(pagado) : BigDecimal.ZERO;
            });
            BigDecimal balanceAntrior = netoFactura(factura).subtract(totalPago).max(BigDecimal.ZERO);

            if (Boolean.TRUE.equals(factura.getAnulada())) {
                throw new IllegalStateException("La factura #" + factura.getCodigo() + " está anulada.");
            }
            if (det.getTotal() == null || det.getTotal().signum() <= 0) {
                throw new IllegalArgumentException("El monto a pagar a la factura #" + factura.getCodigo()
                        + " debe ser mayor que cero.");
            }
            if (det.getTotal().compareTo(balanceAntrior) > 0) {
                throw new IllegalArgumentException("La factura #" + factura.getCodigo() + " solo tiene pendiente RD$ "
                        + String.format("%,.2f", balanceAntrior) + "; no se puede pagar RD$ "
                        + String.format("%,.2f", det.getTotal()) + ".");
            }
            BigDecimal nuevoPagado = totalPago.add(det.getTotal());
            BigDecimal balanceActual = netoFactura(factura).subtract(nuevoPagado).max(BigDecimal.ZERO);
            pagadoPorFactura.put(codigoFactura, nuevoPagado);

            det.setBalancePendienteAntes(balanceAntrior);
            det.setBalancePendienteDespues(balanceActual);
            det.setConcepto(balanceActual.signum() == 0
                    ? "Pago total a factura en este recibo "
                    : "Abono a factura en este recibo ");
            det.setReciboIngreso(obj);
            det.setFactura(factura);

            factura.setTotalPagado(nuevoPagado);
            factura.setTotalPendiente(balanceActual);
            factura.setFechaActualizacion(new Date());
            if (balanceActual.signum() == 0) {
                factura.setEstadoFactura(new EstadoFactura(2));
            }

            totalRecibo = totalRecibo.add(det.getTotal());
        }

        // 2. Guardar el recibo (con sus líneas) una sola vez y actualizar las facturas
        obj.setTotalPagado(totalRecibo);
        obj.setDetalleReciboDeIngresoCollection(listaDet);
        obj = this.repo.saveAndFlush(obj);

        for (FacturaDeVenta factura : facturas.values()) {
            this.facturaDeVentaService.guardar(factura);
        }

        // Los pagos a facturas a crédito rebajan el estado de cuenta del cliente
        for (DetalleReciboDeIngreso det : listaDet) {
            if (det.getFactura().getTipoVenta() != null
                    && det.getFactura().getTipoVenta().getCodigo() == CuentaPorCobrarService.TIPO_VENTA_CREDITO) {
                this.cuentaPorCobrarService.registrarPago(obj, det, obj.getNombreUsuario());
            }
        }

        return obj;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public ReciboDeIngreso registrarCobroCliente(ReciboDeIngreso recibo, List<DetalleReciboDeIngreso> detalles,
            List<Pago> pagos, String usuario) {
        permisos.exigir(com.maxsoft.application.enums.Permiso.CXC_COBRAR);

        // Total del recibo (lo que se aplica a las facturas): los pagos deben sumarlo exacto
        BigDecimal totalDetalles = BigDecimal.ZERO;
        if (detalles != null) {
            for (DetalleReciboDeIngreso d : detalles) {
                totalDetalles = totalDetalles.add(d.getTotal() != null ? d.getTotal() : BigDecimal.ZERO);
            }
        }
        List<Pago> validados = PagoReciboUtil.validar(pagos, totalDetalles);
        BigDecimal efectivo = PagoVentaUtil.montoDe(validados, FormaPago.EFECTIVO);

        // El efectivo entra a la gaveta: hace falta un turno abierto antes de tocar nada.
        // Tarjeta y transferencia se anotan en la caja abierta como referencia (si hay una).
        boolean conEfectivo = efectivo.signum() > 0;
        CajaTurno turno = conEfectivo
                ? cajaService.obtenerCajaAbierta()
                        .orElseThrow(() -> new IllegalStateException("Debe abrir una caja antes de cobrar en efectivo."))
                : cajaService.obtenerCajaAbierta().orElse(null);
        if (turno != null) {
            cajaService.exigirVigente(turno); // no se cobra en el turno de otro día
        }

        String nombreUsuario = usuarioActual.nombre(usuario);
        recibo.setNombreUsuario(nombreUsuario);
        // Resumen en el recibo; el detalle de cada forma va en forma_pago_recibo_ingreso
        recibo.setFormaPago(PagoReciboUtil.formaPrincipal(validados));
        recibo.setReferencia(PagoReciboUtil.referenciaPrincipal(validados));
        recibo.setMontoEfectivo(efectivo);
        // Liga el recibo al turno solo si entró efectivo: así su anulación sabe que debe sacarlo de la caja
        recibo.setCajaChica(conEfectivo ? turno.getId().intValue() : null);
        if (recibo.getCliente() != null) {
            recibo.setNombreCliente(recibo.getCliente().getNombre());
        }

        ReciboDeIngreso guardado = procesarReciboDeIngreso(recibo, detalles);

        Date ahora = new Date();
        for (Pago p : validados) {
            FormaPagoReciboIngreso fila = new FormaPagoReciboIngreso();
            fila.setRecibo(guardado);
            fila.setForma(p.forma());
            fila.setMonto(p.monto());
            fila.setReferencia(p.referencia());
            fila.setFechaCreacion(ahora);
            formaPagoRepo.save(fila);
        }

        String textoRecibo = "Cobro a cliente " + guardado.getNombreCliente() + " - Recibo de Ingreso #" + guardado.getCodigo();
        boolean combinado = validados.size() > 1;
        for (Pago p : validados) {
            // Efectivo entra a la gaveta; tarjeta, transferencia y cheque quedan como referencia
            String tipo = p.forma().esEfectivo() ? CajaService.TIPO_COBRO_CXC
                    : CajaService.tipoReferencia(p.forma(), CajaService.TIPO_COBRO_CXC_TARJETA,
                            CajaService.TIPO_COBRO_CXC_TRANSFERENCIA, CajaService.TIPO_COBRO_CXC_CHEQUE);
            if (turno == null || tipo == null) {
                continue;
            }
            String nota = p.forma().esEfectivo()
                    ? (combinado ? " (parte en efectivo, pago combinado)" : "")
                    : " (" + p.forma().getDescripcion().toLowerCase()
                    + (p.referencia() != null ? ", ref. " + p.referencia() : "")
                    + (combinado ? ", pago combinado" : "") + ")";
            cajaService.registrarMovimientoPos(turno.getId().intValue(), tipo, p.monto(), textoRecibo + nota,
                    nombreUsuario);
        }
        return guardado;
    }

    /** Formas de pago de un recibo: las guardadas o, en recibos anteriores, las que se deducen. */
    private List<Pago> pagosDe(ReciboDeIngreso r) {
        List<FormaPagoReciboIngreso> filas = formaPagoRepo.findByRecibo(r.getCodigo());
        if (!filas.isEmpty()) {
            return filas.stream().map(f -> new Pago(f.getForma(), f.getMonto(), f.getReferencia())).toList();
        }
        return PagoReciboUtil.pagosAnteriores(r.getFormaPago(), r.getReferencia(), r.getMontoEfectivo(),
                r.getCajaChica(), r.getTotalPagado());
    }

    @Transactional(readOnly = true)
    @Override
    public java.util.Map<Integer, List<Pago>> formasDePago(java.util.Collection<ReciboDeIngreso> recibos) {
        java.util.Map<Integer, List<Pago>> resultado = new java.util.HashMap<>();
        if (recibos == null || recibos.isEmpty()) {
            return resultado;
        }
        List<Integer> ids = recibos.stream().map(ReciboDeIngreso::getCodigo).filter(java.util.Objects::nonNull).toList();
        // En bloques, para no armar un IN gigante
        for (int i = 0; i < ids.size(); i += 1000) {
            for (Object[] fila : formaPagoRepo.findByRecibos(ids.subList(i, Math.min(i + 1000, ids.size())))) {
                resultado.computeIfAbsent((Integer) fila[0], k -> new ArrayList<>())
                        .add(new Pago((FormaPago) fila[1], (BigDecimal) fila[2], (String) fila[3]));
            }
        }
        // Recibos anteriores a la tabla: se deducen del resumen del recibo
        for (ReciboDeIngreso r : recibos) {
            if (r.getCodigo() != null && !resultado.containsKey(r.getCodigo())) {
                List<Pago> anteriores = PagoReciboUtil.pagosAnteriores(r.getFormaPago(), r.getReferencia(),
                        r.getMontoEfectivo(), r.getCajaChica(), r.getTotalPagado());
                if (!anteriores.isEmpty()) {
                    resultado.put(r.getCodigo(), anteriores);
                }
            }
        }
        return resultado;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public ReciboDeIngreso abonarLibreta(Integer clienteId, BigDecimal monto, String usuario) {

        if (clienteId == null) {
            throw new IllegalArgumentException("Seleccione el cliente.");
        }
        if (monto == null || monto.signum() <= 0) {
            throw new IllegalArgumentException("Ingrese un monto de abono mayor que cero.");
        }

        List<FacturaDeVenta> pendientes = facturasLibretaPendientes(clienteId);
        BigDecimal totalPendiente = BigDecimal.ZERO;
        for (FacturaDeVenta f : pendientes) {
            totalPendiente = totalPendiente.add(pendienteFactura(f));
        }
        if (totalPendiente.signum() <= 0) {
            throw new IllegalStateException("El cliente no tiene facturas a crédito pendientes.");
        }
        if (monto.compareTo(totalPendiente) > 0) {
            throw new IllegalArgumentException("El abono (RD$ " + String.format("%,.2f", monto)
                    + ") es mayor que lo pendiente en la libreta (RD$ " + String.format("%,.2f", totalPendiente) + ").");
        }

        Cliente cliente = pendientes.get(0).getCliente();

        ReciboDeIngreso recibo = new ReciboDeIngreso();
        Date ahora = new Date();
        recibo.setAnulado(false);
        recibo.setFecha(ahora);
        recibo.setFechaCreacion(ahora);
        recibo.setCliente(cliente);
        recibo.setUsuario(usuarioActual.entidad());
        recibo.setConcepto("Abono a libreta desde el POS");
        recibo.setTotalPagado(monto);
        recibo.setBalancePendienteAntes(totalPendiente);
        recibo.setBalancePendienteDespues(totalPendiente.subtract(monto));

        // Se salda primero la factura más vieja
        List<DetalleReciboDeIngreso> detalles = new ArrayList<>();
        BigDecimal restante = monto;
        for (FacturaDeVenta f : pendientes) {
            if (restante.signum() <= 0) {
                break;
            }
            BigDecimal pendiente = pendienteFactura(f);
            if (pendiente.signum() <= 0) {
                continue;
            }
            BigDecimal aplicar = restante.min(pendiente);

            DetalleReciboDeIngreso d = new DetalleReciboDeIngreso();
            d.setReciboIngreso(recibo);
            d.setFactura(f);
            d.setTotal(aplicar);
            d.setBalancePendienteAntes(pendiente);
            d.setBalancePendienteDespues(pendiente.subtract(aplicar));
            detalles.add(d);

            restante = restante.subtract(aplicar);
        }

        return registrarCobroCliente(recibo, detalles, List.of(Pago.efectivo(monto)), usuario);
    }

    @Transactional(readOnly = true)
    @Override
    public BigDecimal pendienteLibreta(Integer clienteId) {

        BigDecimal total = BigDecimal.ZERO;
        for (FacturaDeVenta f : facturasLibretaPendientes(clienteId)) {
            total = total.add(pendienteFactura(f));
        }
        return total;
    }

    /** Facturas a crédito con balance pendiente del cliente, de la más vieja a la más nueva. */
    private List<FacturaDeVenta> facturasLibretaPendientes(Integer clienteId) {

        return this.facturaDeVentaService.getListaFactPendiente(clienteId).stream()
                .filter(f -> f.getTipoVenta() != null
                && f.getTipoVenta().getCodigo() == CuentaPorCobrarService.TIPO_VENTA_CREDITO)
                .filter(f -> !Boolean.TRUE.equals(f.getAnulada()))
                .sorted(Comparator.comparing(FacturaDeVenta::getFecha, Comparator.nullsFirst(Comparator.naturalOrder()))
                        .thenComparing(FacturaDeVenta::getCodigo))
                .toList();
    }

    /** Total de la factura menos lo devuelto (lo que realmente se le cobra al cliente). */
    private static BigDecimal netoFactura(FacturaDeVenta f) {
        BigDecimal total = f.getTotal() != null ? f.getTotal() : BigDecimal.ZERO;
        return total.subtract(f.getTotalDevuelto()).max(BigDecimal.ZERO);
    }

    /** Lo pendiente de una factura con el mismo cálculo que valida el recibo. */
    private BigDecimal pendienteFactura(FacturaDeVenta f) {

        Double pagado = this.repo.getPagoFacturaVenta(f.getCodigo());
        BigDecimal total = netoFactura(f);
        return total.subtract(pagado != null ? BigDecimal.valueOf(pagado) : BigDecimal.ZERO).max(BigDecimal.ZERO);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void procesarReciboDeIngresoLiquidacionDelivery(List<DetalleLiquidacionDelivery> listLiquidacion) {

       
        for (DetalleLiquidacionDelivery liquidacion : listLiquidacion) {

            // Solo lo cobrado en efectivo por el motorista genera recibo.
            // Las facturas FIADO quedan pendientes en CxC a nombre del cliente.
            if (!PedidoDeliveryDTO.CONTADO.equals(liquidacion.getTipoPago())) {
                continue;
            }
            if (liquidacion.getMonto() == null || liquidacion.getMonto().signum() <= 0) {
                continue;
            }

            ReciboDeIngreso recibo = new ReciboDeIngreso();
            recibo.setAnulado(false);
            recibo.setFecha(new Date());
            recibo.setFechaCreacion(new Date());

            recibo.setConcepto("Pago con liquidacion de factura");

            recibo.setTotalPagado(liquidacion.getMonto());

            List<DetalleReciboDeIngreso> detalles = new ArrayList<>();

            DetalleReciboDeIngreso d = new DetalleReciboDeIngreso(); 
            
            d.setReciboIngreso(recibo);
            FacturaDeVenta factura = this.facturaDeVentaService.getFactura(liquidacion.getFactura().getCodigo());
            recibo.setCliente(liquidacion.getCliente() != null ? liquidacion.getCliente() : factura.getCliente());
            d.setFactura(factura);
            d.setBalancePendienteAntes(netoFactura(factura));
            d.setTotal(liquidacion.getMonto());
            d.setBalancePendienteDespues(BigDecimal.ZERO);
            detalles.add(d);
            
            recibo.setDetalleReciboDeIngresoCollection(detalles);
            
            procesarReciboDeIngreso(recibo, detalles);
            
        }

    }

}
