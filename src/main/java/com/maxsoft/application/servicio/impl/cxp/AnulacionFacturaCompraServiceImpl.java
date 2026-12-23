package com.maxsoft.application.servicio.impl.cxp;

import static com.maxsoft.application.util.CodigosCompra.ESTADO_ANULADO;

import com.maxsoft.application.enums.Permiso;
import com.maxsoft.application.modelo.AplicacionCreditoProveedor;
import com.maxsoft.application.modelo.DetalleRecepcionMercancia;
import com.maxsoft.application.modelo.DevolucionProveedor;
import com.maxsoft.application.modelo.FacturaDeCompra;
import com.maxsoft.application.modelo.RecepcionMercancia;
import com.maxsoft.application.modelo.ReciboDeEgreso;
import com.maxsoft.application.repo.AplicacionCreditoProveedorRepo;
import com.maxsoft.application.repo.DevolucionProveedorRepo;
import com.maxsoft.application.repo.FacturaDeCompraRepo;
import com.maxsoft.application.repo.LoteAlmacenRepo;
import com.maxsoft.application.repo.RecepcionMercanciaRepo;
import com.maxsoft.application.seguridad.Permisos;
import com.maxsoft.application.seguridad.UsuarioActual;
import com.maxsoft.application.servicio.interfaces.compra.RecepcionMercanciaService;
import com.maxsoft.application.servicio.interfaces.cxp.AnulacionFacturaCompraService;
import com.maxsoft.application.servicio.interfaces.cxp.FacturaDeCompraService;
import com.maxsoft.application.servicio.interfaces.cxp.ReciboDeEgresoService;
import com.maxsoft.application.servicio.interfaces.inventario.ArticuloAlmacenService;
import com.maxsoft.application.servicio.interfaces.venta.CajaService;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnulacionFacturaCompraServiceImpl implements AnulacionFacturaCompraService {

    private final Permisos permisos;
    private final UsuarioActual usuarioActual;
    private final FacturaDeCompraRepo facturaRepo;
    private final FacturaDeCompraService facturaService;
    private final ReciboDeEgresoService reciboService;
    private final AplicacionCreditoProveedorRepo aplicacionRepo;
    private final DevolucionProveedorRepo devolucionRepo;
    private final RecepcionMercanciaService recepcionService;
    private final RecepcionMercanciaRepo recepcionRepo;
    private final ArticuloAlmacenService articuloAlmacenService;
    private final LoteAlmacenRepo loteAlmacenRepo;
    private final CajaService cajaService;

    public AnulacionFacturaCompraServiceImpl(Permisos permisos, UsuarioActual usuarioActual,
            FacturaDeCompraRepo facturaRepo, FacturaDeCompraService facturaService,
            ReciboDeEgresoService reciboService, AplicacionCreditoProveedorRepo aplicacionRepo,
            DevolucionProveedorRepo devolucionRepo, RecepcionMercanciaService recepcionService,
            RecepcionMercanciaRepo recepcionRepo, ArticuloAlmacenService articuloAlmacenService,
            LoteAlmacenRepo loteAlmacenRepo, CajaService cajaService) {
        this.permisos = permisos;
        this.usuarioActual = usuarioActual;
        this.facturaRepo = facturaRepo;
        this.facturaService = facturaService;
        this.reciboService = reciboService;
        this.aplicacionRepo = aplicacionRepo;
        this.devolucionRepo = devolucionRepo;
        this.recepcionService = recepcionService;
        this.recepcionRepo = recepcionRepo;
        this.articuloAlmacenService = articuloAlmacenService;
        this.loteAlmacenRepo = loteAlmacenRepo;
        this.cajaService = cajaService;
    }

    // ============================================================
    // VISTA PREVIA
    // ============================================================
    @Override
    @Transactional(readOnly = true)
    public Previa previa(Integer codigo) {
        FacturaDeCompra f = facturaRepo.findById(codigo)
                .orElseThrow(() -> new IllegalArgumentException("La factura de compra #" + codigo + " no existe."));
        if (Boolean.TRUE.equals(f.getAnulada())) {
            return armar(f, null, List.of(), List.of(), List.of(), List.of(), true);
        }

        RecepcionMercancia rec = f.getRecepcionMercancia();
        boolean recepcionVigente = rec != null && !recepcionAnulada(rec);

        // Facturas que se anulan: esta y, si se anula la recepción, las demás de esa recepción
        List<FacturaDeCompra> facturas = new ArrayList<>(List.of(f));
        List<Integer> otras = new ArrayList<>();
        if (recepcionVigente) {
            for (FacturaDeCompra o : facturaService.getFacturasDeRecepcion(rec.getCodigo())) {
                if (!Objects.equals(o.getCodigo(), f.getCodigo()) && !Boolean.TRUE.equals(o.getAnulada())) {
                    facturas.add(o);
                    otras.add(o.getCodigo());
                }
            }
        }

        List<Pago> pagos = new ArrayList<>();
        List<String> devoluciones = new ArrayList<>();
        for (FacturaDeCompra fac : facturas) {
            for (ReciboDeEgreso r : reciboService.getRecibosVigentesDeFactura(fac.getCodigo())) {
                if (pagos.stream().anyMatch(p -> Objects.equals(p.recibo(), r.getCodigo()))) {
                    continue;
                }
                String nota = aplicacionRepo.findPorRecibo(r.getCodigo()).stream()
                        .filter(a -> !a.isAnulada())
                        .map(AplicacionCreditoProveedor::getDevolucion)
                        .filter(Objects::nonNull)
                        .map(DevolucionProveedor::getNumero)
                        .findFirst().orElse(null);
                // Misma regla que la anulación de la recepción
                boolean pagaOtras = reciboService.pagaOtrasFacturas(r.getCodigo(), fac.getCodigo());
                pagos.add(new Pago(r.getCodigo(), r.getFecha(), r.getTotalPagado(), r.getCajaChica() != null, nota,
                        pagaOtras));
            }
            for (DevolucionProveedor d : devolucionRepo.findVigentesPorFactura(fac.getCodigo())) {
                devoluciones.add(d.getNumero() != null ? d.getNumero() : "#" + d.getCodigo());
            }
        }

        List<Mercancia> mercancia = recepcionVigente ? mercancia(rec) : List.of();
        boolean hayCaja = pagos.stream().noneMatch(Pago::deCaja) || cajaService.obtenerCajaAbierta().isPresent();

        return armar(f, rec != null ? new Recepcion(rec.getCodigo(), recepcionVigente,
                rec.getOrdenCompra() != null ? rec.getOrdenCompra().getCodigo() : null) : null,
                otras, pagos, mercancia, devoluciones, hayCaja);
    }

    /** Lo que sale del inventario al anular la recepción, contra lo que hay hoy (unidad base). */
    private List<Mercancia> mercancia(RecepcionMercancia rec) {
        Map<String, Mercancia> porClave = new LinkedHashMap<>();
        for (DetalleRecepcionMercancia d : recepcionRepo.getDetalle(rec.getCodigo())) {
            if (d.getArticulo() == null || d.getCantidadRecibida() == null || d.getCantidadRecibida().signum() <= 0) {
                continue;
            }
            BigDecimal factor = d.getFactorConversion() != null && d.getFactorConversion().signum() > 0
                    ? d.getFactorConversion() : BigDecimal.ONE;
            BigDecimal sale = d.getCantidadRecibida().multiply(factor);
            Integer almacen = d.getAlmacen() != null ? d.getAlmacen().getCodigo()
                    : rec.getAlmacen() != null ? rec.getAlmacen().getCodigo() : null;
            String clave = (d.getLote() != null ? "L" + d.getLote().getCodigo() : "A" + d.getArticulo().getCodigo())
                    + "@" + almacen;
            Mercancia previa = porClave.get(clave);
            if (previa != null) {
                porClave.put(clave, new Mercancia(previa.articulo(), previa.sale().add(sale), previa.hay()));
                continue;
            }
            BigDecimal hay = almacen == null ? BigDecimal.ZERO
                    : d.getLote() != null
                    ? loteAlmacenRepo.findByLoteCodigoAndAlmacenCodigo(d.getLote().getCodigo(), almacen)
                            .map(la -> la.getExistencia()).orElse(BigDecimal.ZERO)
                    : articuloAlmacenService.buscarPorArticuloYAlmacen(d.getArticulo().getCodigo(), almacen)
                            .map(aa -> aa.getExistencia()).orElse(BigDecimal.ZERO);
            String nombre = d.getArticulo().getDescripcion() != null ? d.getArticulo().getDescripcion()
                    : d.getDescripcionArticulo();
            if (d.getLote() != null && d.getLote().getNumeroLote() != null) {
                nombre += " (lote " + d.getLote().getNumeroLote() + ")";
            }
            porClave.put(clave, new Mercancia(nombre, sale, hay != null ? hay : BigDecimal.ZERO));
        }
        return new ArrayList<>(porClave.values());
    }

    static boolean recepcionAnulada(RecepcionMercancia rec) {
        return rec.getEstadoDocumento() != null
                && (Integer.valueOf(ESTADO_ANULADO).equals(rec.getEstadoDocumento().getCodigo())
                || (rec.getEstadoDocumento().getNombre() != null
                && rec.getEstadoDocumento().getNombre().toLowerCase().contains("anul")));
    }

    // ============================================================
    // ANULAR
    // ============================================================
    @Override
    @Transactional(rollbackFor = Exception.class)
    public FacturaDeCompra anular(Integer codigo, String motivo, String usuario) {
        permisos.exigir(Permiso.CXP_ANULAR);
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("Indique el motivo de la anulación.");
        }
        String nombreUsuario = usuarioActual.nombre(usuario);
        String motivoLimpio = motivo.trim();

        Previa p = previa(codigo);
        if (!p.puedeAnular()) {
            throw new IllegalStateException(String.join(" ", p.bloqueos()));
        }

        FacturaDeCompra f = facturaRepo.findById(codigo).orElseThrow();
        RecepcionMercancia rec = f.getRecepcionMercancia();
        if (rec != null && !recepcionAnulada(rec)) {
            // La recepción reversa todo: pagos, facturas, costo, inventario, orden y vacíos
            recepcionService.anularRecepcion(rec.getCodigo(),
                    "Desde la factura de compra #" + codigo + ": " + motivoLimpio, nombreUsuario);
        } else {
            String nota = "Anulación de la factura de compra #" + codigo + ": " + motivoLimpio;
            for (ReciboDeEgreso r : reciboService.getRecibosVigentesDeFactura(codigo)) {
                reciboService.anularReciboDeEgreso(r.getCodigo(), nota, nombreUsuario);
            }
            facturaService.anularFactura(codigo, motivoLimpio + " (" + nombreUsuario + ")");
        }
        return facturaRepo.findById(codigo).orElseThrow();
    }

    // ============================================================
    // ARMADO DE LA VISTA PREVIA (sin base de datos, para probarlo)
    // ============================================================
    record Pago(Integer recibo, Date fecha, BigDecimal monto, boolean deCaja, String notaCredito,
            boolean pagaOtras) {
    }

    record Mercancia(String articulo, BigDecimal sale, BigDecimal hay) {
    }

    record Recepcion(Integer codigo, boolean vigente, Integer ordenCompra) {
    }

    static Previa armar(FacturaDeCompra f, Recepcion rec, List<Integer> otrasFacturas, List<Pago> pagos, List<Mercancia> mercancia, List<String> devoluciones, boolean hayCaja) {

        String titulo = "Factura de compra #" + f.getCodigo()
                + (f.getNumeroFactura() != null ? " (N° " + f.getNumeroFactura() + ")" : "")
                + (f.getNombreProveedor() != null ? " de " + f.getNombreProveedor() : "");
        List<String> efectos = new ArrayList<>();
        List<String> bloqueos = new ArrayList<>();

        if (Boolean.TRUE.equals(f.getAnulada())) {
            bloqueos.add("La factura de compra #" + f.getCodigo() + " ya está anulada.");
            return new Previa(f.getCodigo(), titulo, efectos, bloqueos, BigDecimal.ZERO);
        }

        SimpleDateFormat fecha = new SimpleDateFormat("dd/MM/yyyy");
        BigDecimal efectivo = BigDecimal.ZERO;

        // Pagos
        for (Pago p : pagos) {
            BigDecimal monto = p.monto() != null ? p.monto() : BigDecimal.ZERO;
            String linea = "Se anula el recibo de egreso #" + p.recibo()
                    + (p.fecha() != null ? " del " + fecha.format(p.fecha()) : "") + " por " + dinero(monto);
            if (p.deCaja()) {
                linea += ": el efectivo vuelve a la caja.";
                efectivo = efectivo.add(monto);
            } else if (p.notaCredito() != null) {
                linea += ": el crédito vuelve a la nota de crédito " + p.notaCredito() + ".";
            } else {
                linea += ".";
            }
            efectos.add(linea);
            if (p.pagaOtras()) {
                bloqueos.add("El recibo de egreso #" + p.recibo()
                        + " también paga otras facturas: anúlelo primero desde los pagos a suplidores.");
            }
        }
        if (efectivo.signum() > 0 && !hayCaja) {
            bloqueos.add("Abra una caja: vuelven " + dinero(efectivo) + " en efectivo a la gaveta.");
        }

        for (String d : devoluciones) {
            bloqueos.add("Tiene la devolución al suplidor " + d + " vigente: anúlela primero.");
        }

        // Recepción e inventario
        if (rec != null && rec.vigente()) {
            efectos.add("Se anula la recepción de mercancía #" + rec.codigo()
                    + ": la mercancía sale del inventario y el costo de los artículos vuelve al anterior.");
            for (Integer o : otrasFacturas) {
                efectos.add("También se anula la factura de compra #" + o + " de esa misma recepción.");
            }
            for (Mercancia m : mercancia) {
                if (m.sale().compareTo(m.hay()) > 0) {
                    bloqueos.add("Ya salió parte de " + m.articulo() + ": entraron " + cantidad(m.sale())
                            + " y quedan " + cantidad(m.hay()) + " (unidad base).");
                } else {
                    efectos.add("Sale " + cantidad(m.sale()) + " de " + m.articulo() + " (hay " + cantidad(m.hay())
                            + ", quedan " + cantidad(m.hay().subtract(m.sale())) + ").");
                }
            }
            if (rec.ordenCompra() != null) {
                efectos.add("La orden de compra #" + rec.ordenCompra()
                        + " vuelve a tener pendiente lo que entró en esta recepción.");
            }
        } else if (rec != null) {
            efectos.add("La recepción #" + rec.codigo() + " ya estaba anulada: el inventario no se toca.");
        } else {
            efectos.add("Es una factura registrada a mano: no movió inventario.");
        }

        BigDecimal pendiente = f.getTotalPendiente() != null ? f.getTotalPendiente() : BigDecimal.ZERO;
        if (pendiente.signum() > 0) {
            efectos.add("La deuda con " + (f.getNombreProveedor() != null ? f.getNombreProveedor() : "el suplidor")
                    + " baja " + dinero(pendiente) + ".");
        }
        efectos.add("La factura queda ANULADA con el motivo, la fecha y el usuario.");

        return new Previa(f.getCodigo(), titulo, efectos, bloqueos, efectivo);
    }

    private static String dinero(BigDecimal v) {
        return "RD$ " + String.format("%,.2f", v);
    }

    private static String cantidad(BigDecimal v) {
        return v.stripTrailingZeros().toPlainString();
    }
}
