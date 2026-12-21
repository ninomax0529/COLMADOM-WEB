package com.maxsoft.application.servicio.impl.compra;

import static com.maxsoft.application.util.CodigosCompra.ESTADO_ANULADO;
import static com.maxsoft.application.util.CodigosCompra.ESTADO_RECEPCION_PARCIAL;
import static com.maxsoft.application.util.CodigosCompra.ESTADO_RECEPCION_PROCESADA;

import com.maxsoft.application.enums.Permiso;
import com.maxsoft.application.modelo.Articulo;
import com.maxsoft.application.modelo.ArticuloEmpaque;
import com.maxsoft.application.modelo.DetalleOrdendeDeCompra;
import com.maxsoft.application.modelo.DetalleRecepcionMercancia;
import com.maxsoft.application.modelo.EstadoDocumento;
import com.maxsoft.application.modelo.FacturaDeCompra;
import com.maxsoft.application.modelo.OrdenDeCompra;
import com.maxsoft.application.modelo.Proveedor;
import com.maxsoft.application.modelo.RecepcionMercancia;
import com.maxsoft.application.modelo.ReciboDeEgreso;
import com.maxsoft.application.repo.ArticuloEmpaqueRepo;
import com.maxsoft.application.repo.ArticuloRepo;
import com.maxsoft.application.repo.OrdenDeCompraRepo;
import com.maxsoft.application.repo.RecepcionMercanciaRepo;
import com.maxsoft.application.seguridad.Permisos;
import com.maxsoft.application.seguridad.UsuarioActual;
import com.maxsoft.application.servicio.interfaces.EstadoDocumentoService;
import com.maxsoft.application.servicio.interfaces.compra.RecepcionMercanciaService;
import com.maxsoft.application.servicio.interfaces.cxp.FacturaDeCompraService;
import com.maxsoft.application.servicio.interfaces.cxp.ReciboDeEgresoService;
import com.maxsoft.application.servicio.interfaces.inventario.EntradaDeInventarioService;
import com.maxsoft.application.servicio.interfaces.inventario.EnvaseService;
import com.maxsoft.application.servicio.interfaces.inventario.SalidaInventarioService;
import com.maxsoft.application.util.CodigosCompra;
import com.maxsoft.application.util.MensajeDetallado;
import com.maxsoft.application.util.RangoFechas;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RecepcionMercanciaServiceImpl implements RecepcionMercanciaService {

    private final RecepcionMercanciaRepo recepcionRepo;
    private final ArticuloRepo articuloRepo;
    private final ArticuloEmpaqueRepo articuloEmpaqueRepo;
    /**
     * La orden se actualiza directo en el repositorio: recibir o anular una
     * recepción no debe exigir además el permiso de crear/anular órdenes.
     */
    private final OrdenDeCompraRepo ordenRepo;
    private final EntradaDeInventarioService entradaInventarioService;
    private final SalidaInventarioService salidaInventarioService;
    private final FacturaDeCompraService facturaDeCompraService;
    private final ReciboDeEgresoService reciboDeEgresoService;
    private final EnvaseService envaseService;
    private final EstadoDocumentoService estadoDocumentoService;
    /** Revisa en el servicio que el rol pueda hacer la operación (no solo en la pantalla). */
    private final Permisos permisos;
    /** Quien está conectado (o SISTEMA). */
    private final UsuarioActual usuarioActual;

    public RecepcionMercanciaServiceImpl(RecepcionMercanciaRepo recepcionRepo, ArticuloRepo articuloRepo,
            ArticuloEmpaqueRepo articuloEmpaqueRepo, OrdenDeCompraRepo ordenRepo,
            EntradaDeInventarioService entradaInventarioService, SalidaInventarioService salidaInventarioService,
            FacturaDeCompraService facturaDeCompraService, ReciboDeEgresoService reciboDeEgresoService,
            EnvaseService envaseService, EstadoDocumentoService estadoDocumentoService, Permisos permisos,
            UsuarioActual usuarioActual) {
        this.recepcionRepo = recepcionRepo;
        this.articuloRepo = articuloRepo;
        this.articuloEmpaqueRepo = articuloEmpaqueRepo;
        this.ordenRepo = ordenRepo;
        this.entradaInventarioService = entradaInventarioService;
        this.salidaInventarioService = salidaInventarioService;
        this.facturaDeCompraService = facturaDeCompraService;
        this.reciboDeEgresoService = reciboDeEgresoService;
        this.envaseService = envaseService;
        this.estadoDocumentoService = estadoDocumentoService;
        this.permisos = permisos;
        this.usuarioActual = usuarioActual;
    }

    // =====================================================================
    // ANULACIÓN
    // =====================================================================
    /**
     * Reversa todo lo que hizo procesarRecepcion, en orden inverso:
     * 1) anula los recibos de egreso de su factura (si era de contado, el
     *    efectivo vuelve a la caja), 2) anula la factura de compra, 3) revierte
     *    el costo promedio, 4) saca la mercancía del inventario, 5) devuelve
     *    lo recibido a la orden de compra y 6) marca la recepción como anulada.
     * Si algo falla (p. ej. ya se vendió parte de la mercancía), no se cambia nada.
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public RecepcionMercancia anularRecepcion(Integer codigo, String motivo, String usuario) {
        permisos.exigir(Permiso.COMPRA_ANULAR_RECEPCION);

        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("Indique el motivo de la anulación.");
        }
        String nombreUsuario = usuarioActual.nombre(usuario);

        RecepcionMercancia rec = recepcionRepo.findById(codigo)
                .orElseThrow(() -> new IllegalArgumentException("La recepción #" + codigo + " no existe."));
        if (rec.getEstadoDocumento() != null
                && (Integer.valueOf(ESTADO_ANULADO).equals(rec.getEstadoDocumento().getCodigo())
                || (rec.getEstadoDocumento().getNombre() != null
                && rec.getEstadoDocumento().getNombre().toLowerCase().contains("anul")))) {
            throw new IllegalStateException("La recepción #" + codigo + " ya está anulada.");
        }

        List<DetalleRecepcionMercancia> detalle = recepcionRepo.getDetalle(codigo);

        // 1 y 2. Pagos y factura de compra
        for (FacturaDeCompra fact : facturaDeCompraService.getFacturasDeRecepcion(codigo)) {
            if (Boolean.TRUE.equals(fact.getAnulada())) {
                continue;
            }
            for (ReciboDeEgreso recibo : reciboDeEgresoService.getRecibosVigentesDeFactura(fact.getCodigo())) {
                if (reciboDeEgresoService.pagaOtrasFacturas(recibo.getCodigo(), fact.getCodigo())) {
                    throw new IllegalStateException("El recibo de egreso #" + recibo.getCodigo()
                            + " también paga otras facturas. Anúlelo manualmente antes de anular la recepción.");
                }
                reciboDeEgresoService.anularReciboDeEgreso(recibo.getCodigo(),
                        "Anulación de recepción #" + codigo + ": " + motivo, nombreUsuario);
            }
            facturaDeCompraService.anularFactura(fact.getCodigo(), "Anulación de recepción #" + codigo + ": " + motivo);
        }

        // 3. Costo promedio (antes de sacar el stock: la fórmula usa la existencia actual)
        revertirCostoPromedio(detalle);

        // 4. Inventario
        salidaInventarioService.crearSalidaPorAnulacionRecepcion(rec, detalle, nombreUsuario, motivo);

        // 5. Orden de compra
        revertirOrdenDeCompra(rec, detalle);

        // Vacíos que se llevó el camión: vuelven a la existencia de envases
        envaseService.revertirVaciosDeRecepcion(codigo, nombreUsuario);

        // 6. Recepción
        rec.setEstadoDocumento(new EstadoDocumento(ESTADO_ANULADO));
        rec.setNombreEstado("Anulada");
        String nota = "ANULADA por " + nombreUsuario + ": " + motivo.trim();
        String comentario = rec.getComentario() != null ? rec.getComentario() + " | " + nota : nota;
        rec.setComentario(comentario.length() > 250 ? comentario.substring(0, 250) : comentario);
        return recepcionRepo.save(rec);
    }

    /**
     * Inverso del costo promedio de la compra:
     * costo anterior = (existencia × costo actual − costo de la compra) / (existencia − cantidad comprada).
     * Si sin esta compra no queda existencia, el costo se deja como está.
     */
    private void revertirCostoPromedio(List<DetalleRecepcionMercancia> detalles) {

        Map<Integer, BigDecimal[]> compraPorArticulo = new LinkedHashMap<>();
        for (DetalleRecepcionMercancia det : detalles) {
            if (det.getArticulo() == null || det.getPrecioUnitario() == null
                    || det.getCantidadRecibida() == null || det.getCantidadRecibida().signum() <= 0) {
                continue;
            }
            BigDecimal factor = det.getFactorConversion() != null && det.getFactorConversion().signum() > 0
                    ? det.getFactorConversion() : BigDecimal.ONE;
            compraPorArticulo.merge(det.getArticulo().getCodigo(),
                    new BigDecimal[]{det.getCantidadRecibida().multiply(factor),
                        det.getCantidadRecibida().multiply(det.getPrecioUnitario())},
                    (a, b) -> new BigDecimal[]{a[0].add(b[0]), a[1].add(b[1])});
        }

        for (Map.Entry<Integer, BigDecimal[]> e : compraPorArticulo.entrySet()) {
            Articulo articulo = articuloRepo.findById(e.getKey()).orElse(null);
            if (articulo == null || articulo.getPrecioCompra() == null || articulo.getExistencia() == null) {
                continue;
            }
            BigDecimal cantidad = e.getValue()[0];
            BigDecimal costoCompra = e.getValue()[1];
            BigDecimal existenciaSinCompra = articulo.getExistencia().subtract(cantidad);
            if (existenciaSinCompra.signum() <= 0) {
                continue;
            }
            BigDecimal costoAnterior = articulo.getExistencia().multiply(articulo.getPrecioCompra())
                    .subtract(costoCompra)
                    .divide(existenciaSinCompra, 4, RoundingMode.HALF_UP);
            if (costoAnterior.signum() <= 0) {
                continue;
            }
            articulo.setPrecioCompra(costoAnterior.setScale(2, RoundingMode.HALF_UP));
            articuloRepo.save(articulo);

            for (ArticuloEmpaque emp : articuloEmpaqueRepo.findByArticuloCodigo(articulo.getCodigo())) {
                BigDecimal factor = emp.getFactorConversion() != null && emp.getFactorConversion().signum() > 0
                        ? emp.getFactorConversion() : BigDecimal.ONE;
                emp.setPrecioCompra(costoAnterior.multiply(factor).setScale(2, RoundingMode.HALF_UP));
                articuloEmpaqueRepo.save(emp);
            }
        }
    }

    /** Devuelve a la orden de compra lo que esta recepción había recibido. */
    private void revertirOrdenDeCompra(RecepcionMercancia rec, List<DetalleRecepcionMercancia> detalles) {

        if (rec.getOrdenCompra() == null) {
            return;
        }
        OrdenDeCompra orden = ordenRepo.bloquear(rec.getOrdenCompra().getCodigo()).orElse(null);
        if (orden == null || orden.getDetalleOrdendeDeCompraCollection() == null) {
            return;
        }

        for (DetalleRecepcionMercancia det : detalles) {
            DetalleOrdendeDeCompra linea = buscarLineaOrden(orden, det);
            BigDecimal recibida = det.getCantidadRecibida() != null ? det.getCantidadRecibida() : BigDecimal.ZERO;
            BigDecimal recibidaAntes = linea.getCantidadRecibida() != null ? linea.getCantidadRecibida() : BigDecimal.ZERO;
            BigDecimal pendiente = linea.getPendiente() != null ? linea.getPendiente() : BigDecimal.ZERO;

            linea.setCantidadRecibida(recibidaAntes.subtract(recibida).max(BigDecimal.ZERO));
            BigDecimal nuevoPendiente = pendiente.add(recibida);
            if (linea.getCantidad() != null) {
                nuevoPendiente = nuevoPendiente.min(linea.getCantidad());
            }
            linea.setPendiente(nuevoPendiente);
        }

        if (!"ANULADA".equalsIgnoreCase(orden.getEstado())) {
            boolean nadaRecibido = orden.getDetalleOrdendeDeCompraCollection().stream()
                    .allMatch(l -> l.getCantidadRecibida() == null || l.getCantidadRecibida().signum() <= 0);
            orden.setEstado(nadaRecibido ? "PENDIENTE" : "PARCIAL");
            orden.setCompletada("NO");
        }
        ordenRepo.save(orden);
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> empaquesVendiendoConPerdida(Collection<Integer> articulos) {

        List<String> alertas = new ArrayList<>();
        if (articulos == null) {
            return alertas;
        }
        Set<Integer> codigos = new LinkedHashSet<>(articulos);
        codigos.remove(null);
        if (codigos.isEmpty()) {
            return alertas;
        }
        // Todos los empaques en una consulta; el aviso sale en el orden de la recepción
        Map<Integer, List<ArticuloEmpaque>> porArticulo = articuloEmpaqueRepo.findByArticuloCodigoIn(codigos)
                .stream().collect(Collectors.groupingBy(e -> e.getArticulo().getCodigo()));
        for (Integer codigo : codigos) {
            for (ArticuloEmpaque emp : porArticulo.getOrDefault(codigo, List.of())) {
                boolean aLaVenta = !Boolean.FALSE.equals(emp.getSeVendeEn()) && !Boolean.FALSE.equals(emp.getEstado());
                BigDecimal costo = emp.getPrecioCompra();
                BigDecimal precio = emp.getPrecioVenta();
                if (!aLaVenta || costo == null || precio == null || precio.signum() <= 0) {
                    continue;
                }
                if (costo.compareTo(precio) >= 0) {
                    String articulo = emp.getArticulo() != null ? emp.getArticulo().getDescripcion() : emp.getNombreArticulo();
                    String empaque = emp.getDescripcionEmpaque() != null ? emp.getDescripcionEmpaque() : "";
                    alertas.add(articulo + (empaque.isBlank() ? "" : " (" + empaque + ")")
                            + ": costo RD$ " + String.format("%,.2f", costo)
                            + " ≥ precio de venta RD$ " + String.format("%,.2f", precio));
                }
            }
        }
        return alertas;
    }

    // =====================================================================
    // PROCESAR
    // =====================================================================
    /**
     * Guarda la recepción y, en la misma transacción, genera la factura de
     * compra (y el recibo de egreso si es de contado), la entrada de
     * inventario con sus lotes, lo recibido en la orden de compra y los vacíos
     * que se lleva el proveedor.
     */
    @Override
    @Transactional
    public RecepcionMercancia procesarRecepcion(RecepcionMercancia recepcion) {
        permisos.exigir(Permiso.COMPRA_RECEPCION);

        // Sin número de documento la recepción no se puede buscar ni cuadrar con el proveedor
        if (recepcion.getNumeroDocumento() == null || recepcion.getNumeroDocumento().isBlank()) {
            throw new IllegalArgumentException("Digite el número del conduce o NCF del proveedor.");
        }
        recepcion.setNumeroDocumento(recepcion.getNumeroDocumento().trim());
        validarDocumentoNoRecibido(recepcion);
        validarCondicionPago(recepcion);
        // La orden se bloquea aquí: si otro la anuló o la recibió mientras tanto, se avisa
        OrdenDeCompra orden = recepcion.getOrdenCompra() != null
                ? ordenVigente(recepcion.getOrdenCompra().getCodigo(), recepcion.getProveedor()) : null;

        if (recepcion.getDetalleRecepcionMercanciaCollection() != null) {
            recepcion.getDetalleRecepcionMercanciaCollection().forEach(d -> {
                d.setCodigo(null); // siempre una línea nueva
                d.setRecepcionMercancia(recepcion);
                // El lote lo decide este proceso (número/vencimiento digitados o automático); un
                // lote que traiga la línea puede venir de un intento anterior revertido.
                d.setLote(null);
            });
        }

        asignarEstado(recepcion, ESTADO_RECEPCION_PROCESADA);
        RecepcionMercancia recepcionDB = recepcionRepo.save(recepcion);

        // Las mismas líneas recién guardadas (ya con su código): no hace falta volver a leerlas
        List<DetalleRecepcionMercancia> detalle = recepcionDB.getDetalleRecepcionMercanciaCollection() != null
                ? new ArrayList<>(recepcionDB.getDetalleRecepcionMercanciaCollection())
                : recepcionRepo.getDetalle(recepcionDB.getCodigo());

        FacturaDeCompra factura = CodigosCompra.esInformal(recepcionDB.getProveedor())
                ? facturaDeCompraService.procesarFacturaInformal(recepcion, detalle)
                : facturaDeCompraService.procesarFactura(recepcion, detalle);
        if (factura.getCondicionPago() != null && CodigosCompra.esContado(factura.getCondicionPago().getCodigo())) {
            reciboDeEgresoService.procesarReciboDeEgreso(factura);
        }

        entradaInventarioService.crearEntradaPorRecepcion(recepcionDB, detalle);

        // Si la orden queda con mercancía pendiente, la recepción fue parcial
        // (la entidad está en la transacción: el cambio se guarda al terminar)
        if (orden != null && !actualizarOrdenDeCompra(orden, recepcionDB)) {
            asignarEstado(recepcionDB, ESTADO_RECEPCION_PARCIAL);
        }

        // Vacíos (cascos, garrafones) que se lleva el camión del proveedor
        envaseService.entregarVaciosAProveedor(recepcionDB.getCodigo(), recepcion.getVaciosEntregados(),
                recepcionDB.getNombreProveedor(), recepcionDB.getNombreUsuario());

        return recepcionDB;
    }

    private void asignarEstado(RecepcionMercancia rec, int codigo) {
        EstadoDocumento estado = estadoDocumentoService.getEstado(codigo);
        rec.setEstadoDocumento(estado);
        rec.setNombreEstado(estado.getNombre());
    }

    /** El mismo conduce/NCF del mismo proveedor no se recibe dos veces (inventario y deuda dobles). */
    private void validarDocumentoNoRecibido(RecepcionMercancia recepcion) {
        if (recepcion.getProveedor() == null || recepcion.getProveedor().getCodigo() == null) {
            return;
        }
        String previa = recepcionConDocumento(recepcion.getProveedor().getCodigo(), recepcion.getNumeroDocumento());
        if (previa != null) {
            throw new IllegalStateException(MensajeDetallado.de(MensajeDetallado.DOCUMENTO_YA_RECIBIDO,
                    "Proveedor", recepcion.getProveedor().getNombre(),
                    "N° conduce / NCF", recepcion.getNumeroDocumento(),
                    "Recibido en", previa));
        }
    }

    @Override
    @Transactional(readOnly = true)
    public String recepcionConDocumento(Integer proveedor, String numeroDocumento) {
        if (proveedor == null || numeroDocumento == null || numeroDocumento.isBlank()) {
            return null;
        }
        List<RecepcionMercancia> previas = recepcionRepo.vigentesConDocumento(proveedor, numeroDocumento.trim(),
                ESTADO_ANULADO);
        if (previas.isEmpty()) {
            return null;
        }
        RecepcionMercancia p = previas.get(0);
        String fecha = p.getFecha() != null ? new SimpleDateFormat("dd/MM/yyyy").format(p.getFecha()) : "";
        return "Recepción #" + p.getCodigo() + (fecha.isEmpty() ? "" : " del " + fecha);
    }

    /**
     * El proveedor informal no da factura con crédito: se le paga de contado al
     * recibir. Antes el crédito se cambiaba a contado sin avisar y el dinero salía de la caja.
     */
    static void validarCondicionPago(RecepcionMercancia rec) {
        if (rec.getCondicionPago() == null) {
            throw new IllegalArgumentException("Seleccione la condición de pago.");
        }
        if (CodigosCompra.esInformal(rec.getProveedor())
                && !CodigosCompra.esContado(rec.getCondicionPago().getCodigo())) {
            throw new IllegalArgumentException("A " + rec.getProveedor().getNombre()
                    + " (proveedor informal) se le paga de contado: cambie la condición de pago.");
        }
    }

    /** La orden de compra, bloqueada, si todavía se puede recibir y es del mismo proveedor. */
    private OrdenDeCompra ordenVigente(Integer codigo, Proveedor proveedor) {
        OrdenDeCompra orden = ordenRepo.bloquear(codigo)
                .orElseThrow(() -> new IllegalStateException("La orden de compra ya no existe."));
        String num = orden.getNumero() != null ? orden.getNumero() : "#" + codigo;
        if (Boolean.TRUE.equals(orden.getAnulada()) || "ANULADA".equalsIgnoreCase(orden.getEstado())) {
            throw new IllegalStateException("La orden " + num + " fue anulada; ya no se puede recibir.");
        }
        if ("COMPLETADA".equalsIgnoreCase(orden.getEstado()) || "SI".equalsIgnoreCase(orden.getCompletada())) {
            throw new IllegalStateException("La orden " + num + " ya se recibió completa.");
        }
        if (orden.getDetalleOrdendeDeCompraCollection() == null || orden.getDetalleOrdendeDeCompraCollection().isEmpty()) {
            throw new IllegalStateException("La orden " + num + " no tiene detalle.");
        }
        if (proveedor != null && orden.getProveedor() != null
                && !mismoId(orden.getProveedor().getCodigo(), proveedor.getCodigo())) {
            throw new IllegalStateException("La orden " + num + " es de " + orden.getProveedor().getNombre()
                    + ", no de " + proveedor.getNombre() + ".");
        }
        return orden;
    }

    /**
     * Suma lo recibido a cada línea de la orden y la deja PARCIAL o COMPLETADA.
     * Devuelve si quedó completa.
     */
    private boolean actualizarOrdenDeCompra(OrdenDeCompra orden, RecepcionMercancia rec) {

        for (DetalleRecepcionMercancia det : rec.getDetalleRecepcionMercanciaCollection()) {

            DetalleOrdendeDeCompra linea = buscarLineaOrden(orden, det);

            BigDecimal recibida = det.getCantidadRecibida() != null ? det.getCantidadRecibida() : BigDecimal.ZERO;
            BigDecimal pendiente = linea.getPendiente() != null ? linea.getPendiente()
                    : linea.getCantidad() != null ? linea.getCantidad() : BigDecimal.ZERO;

            if (recibida.compareTo(pendiente) > 0) {
                throw new IllegalStateException("Se intenta recibir " + recibida.stripTrailingZeros().toPlainString()
                        + " de " + det.getDescripcionArticulo() + " y solo quedan "
                        + pendiente.stripTrailingZeros().toPlainString() + " pendientes en la orden.");
            }

            BigDecimal recibidaAntes = linea.getCantidadRecibida() != null ? linea.getCantidadRecibida() : BigDecimal.ZERO;
            linea.setCantidadRecibida(recibidaAntes.add(recibida));
            linea.setPendiente(pendiente.subtract(recibida));
        }

        // COMPLETADA si no queda nada pendiente en ninguna línea; si no, PARCIAL
        boolean completa = orden.getDetalleOrdendeDeCompraCollection().stream()
                .allMatch(l -> {
                    BigDecimal p = l.getPendiente() != null ? l.getPendiente() : l.getCantidad();
                    return p == null || p.compareTo(BigDecimal.ZERO) <= 0;
                });

        orden.setEstado(completa ? "COMPLETADA" : "PARCIAL");
        orden.setCompletada(completa ? "SI" : "NO");

        ordenRepo.save(orden);
        return completa;
    }

    private DetalleOrdendeDeCompra buscarLineaOrden(OrdenDeCompra orden, DetalleRecepcionMercancia det) {

        List<DetalleOrdendeDeCompra> delArticulo = orden.getDetalleOrdendeDeCompraCollection().stream()
                .filter(l -> l.getArticulo() != null && det.getArticulo() != null
                && mismoId(l.getArticulo().getCodigo(), det.getArticulo().getCodigo()))
                .toList();

        // 1) Mismo artículo + mismo empaque
        for (DetalleOrdendeDeCompra l : delArticulo) {
            if (l.getArticuloEmpaque() != null && det.getArticuloEmpaque() != null
                    && mismoId(l.getArticuloEmpaque().getCodigo(), det.getArticuloEmpaque().getCodigo())) {
                return l;
            }
        }

        // 2) Orden antigua: la línea no tiene empaque y es la única de ese artículo
        if (delArticulo.size() == 1 && delArticulo.get(0).getArticuloEmpaque() == null) {
            return delArticulo.get(0);
        }

        throw new IllegalStateException("No se encontró en la orden " + orden.getNumero()
                + " la línea del artículo " + det.getDescripcionArticulo()
                + (det.getArticuloEmpaque() != null ? " (empaque " + det.getArticuloEmpaque().getCodigo() + ")" : "") + ".");
    }

    private static boolean mismoId(Object a, Object b) {
        return a != null && b != null && String.valueOf(a).equals(String.valueOf(b));
    }

    // =====================================================================
    // CONSULTAS
    // =====================================================================
    @Override
    public List<RecepcionMercancia> getLista() {
        return recepcionRepo.findAll();
    }

    @Override
    public List<RecepcionMercancia> getEntre(LocalDate desde, LocalDate hasta) {
        return recepcionRepo.entre(RangoFechas.inicio(desde), RangoFechas.finExclusivo(hasta));
    }

    @Override
    public List<DetalleRecepcionMercancia> getDetalle(int op) {
        return recepcionRepo.getDetalle(op);
    }

    @Override
    public List<RecepcionMercancia> recepcionesDesde(LocalDate desde) {
        Date inicio = Date.from(desde.atStartOfDay(ZoneId.systemDefault()).toInstant());
        return recepcionRepo.recepcionesDesde(inicio, ESTADO_ANULADO);
    }

    @Override
    public List<DetalleRecepcionMercancia> detalleConEmpaque(Integer recepcion) {
        return recepcionRepo.detalleConEmpaque(recepcion);
    }
}
